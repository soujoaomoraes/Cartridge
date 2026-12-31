/*
 *     Copyright (C) 2026  Cartridge (soujoaomoraes)
 *     Baseado no SaveSyncManagerImpl do Lemuroid (lemuroid-app-ext-play), de Filippo Scognamiglio.
 *
 *     This program is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     This program is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.swordfish.lemuroid.ext.feature.savesync

import android.app.Activity
import android.content.Context
import com.google.api.client.http.FileContent
import com.google.api.client.util.DateTime
import com.google.api.services.drive.Drive
import com.swordfish.lemuroid.common.kotlin.SharedPreferencesDelegates
import com.swordfish.lemuroid.common.kotlin.calculateMd5
import com.swordfish.lemuroid.ext.R
import com.swordfish.lemuroid.lib.library.CoreID
import com.swordfish.lemuroid.lib.preferences.SharedPreferencesHelper
import com.swordfish.lemuroid.lib.savesync.SaveSyncManager
import com.swordfish.lemuroid.lib.storage.DirectoriesManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.text.SimpleDateFormat
import com.google.api.services.drive.model.File as RemoteFile

/**
 * Cartridge (spec 0015): saves no Google Drive da pessoa, numa pasta "Cartridge" visível no Meu Drive
 * (`Cartridge/saves`, `Cartridge/states`, `Cartridge/state-previews`, com as mesmas subpastas do
 * celular), para a pessoa poder baixar e levar os saves para outro emulador. Com a permissão
 * `drive.file` o app só enxerga o que ele mesmo criou. Os arquivos são achados por marcas
 * (`appProperties`), não pelo lugar: mover a pasta não atrapalha, e o que for apagado no Drive volta
 * no próximo envio, a partir do celular.
 *
 * Mesmo jeito do Lemuroid: compara cada arquivo do celular com o do Drive e fica o mais recente
 * (pela data de mudança). Diferenças do Cartridge:
 * - conexão pelo [CartridgeDrive] (sem o `GoogleSignIn` descontinuado);
 * - [syncGame], para trazer só os arquivos de um jogo antes de abri-lo;
 * - na primeira sincronização do celular (ou ao ligar outra conta), o Drive vence: quem
 *   reinstala o app e joga antes de conectar não manda um save novo por cima do progresso guardado;
 * - antes de trocar um arquivo do celular pelo do Drive, guarda uma cópia do antigo em
 *   `Android/data/<app>/files/cartridge-drive-copias/`, que a pessoa abre pelo cabo USB no
 *   computador ou pelo app Arquivos do Google (nada se perde de vez; some ao desinstalar o app).
 */
class CartridgeSaveSyncManager(
    private val appContext: Context,
    private val directoriesManager: DirectoriesManager,
) : SaveSyncManager() {
    private var lastSyncTimestamp: Long by SharedPreferencesDelegates.LongDelegate(
        SharedPreferencesHelper.getSharedPreferences(appContext),
        appContext.getString(com.swordfish.lemuroid.lib.R.string.pref_key_last_save_sync),
        0L,
    )

    override fun getProvider(): String = "Google Drive"

    override fun getSettingsActivity(): Class<out Activity> = CartridgeDriveActivity::class.java

    override fun isSupported(): Boolean = true

    override fun isConfigured(): Boolean = CartridgeDrive.isConnected(appContext)

    override fun getLastSyncInfo(): String {
        val date = if (lastSyncTimestamp > 0 && isConfigured()) SimpleDateFormat.getDateTimeInstance().format(lastSyncTimestamp) else "-"
        return appContext.getString(R.string.cartridge_drive_last_sync, date)
    }

    override fun getConfigInfo(): String {
        if (!isConfigured()) return appContext.getString(R.string.cartridge_drive_not_configured)
        val email = CartridgeDrive.email(appContext)
        return if (email != null) {
            appContext.getString(R.string.cartridge_drive_connected, email)
        } else {
            appContext.getString(R.string.cartridge_drive_connected_no_email)
        }
    }

    override fun sync(cores: Set<CoreID>): Flow<Int> =
        flow {
            syncLock.withLock {
                runCatching {
                    val drive = CartridgeDrive.create(appContext) ?: return@runCatching
                    var transferred = 0
                    val firstSync = isFirstSync(lastSyncTimestamp, installedAt())
                    val failures = syncAll(drive, cores, null, firstSync) { emit(++transferred) }
                    currentCoroutineContext().ensureActive()
                    // Com falha, a próxima vez ainda conta como primeira: o Drive continua vencendo.
                    if (failures == 0) lastSyncTimestamp = System.currentTimeMillis()
                }.onFailure {
                    if (it is kotlinx.coroutines.CancellationException) throw it
                    Timber.e(it, "Cartridge: erro ao sincronizar com o Google Drive")
                }
            }
        }.conflate()
            .flowOn(Dispatchers.IO)

    override suspend fun syncGame(
        fileStem: String,
        core: CoreID,
        includeStates: Boolean,
    ): Int =
        withContext(Dispatchers.IO) {
            syncLock.withLock {
                val drive = CartridgeDrive.create(appContext) ?: return@withLock 0
                var transferred = 0
                val onlyThisGame = { relativePath: String -> isFileOfGame(relativePath, fileStem) }
                runCatching {
                    val firstSync = isFirstSync(lastSyncTimestamp, installedAt())
                    // Conta só o que veio do Drive: é isso que o aviso "save mais novo trazido do Drive" diz.
                    syncAll(drive, if (includeStates) setOf(core) else emptySet(), onlyThisGame, firstSync) { downloaded ->
                        if (downloaded) transferred++
                    }
                }.onFailure {
                    if (it is kotlinx.coroutines.CancellationException) throw it
                    Timber.e(it, "Cartridge: erro ao trazer o save de $fileStem do Google Drive")
                }
                transferred
            }
        }

    private suspend fun syncAll(
        drive: Drive,
        cores: Set<CoreID>,
        fileFilter: ((String) -> Boolean)?,
        firstSync: Boolean,
        onTransfer: suspend (downloaded: Boolean) -> Unit,
    ): Int {
        val folders = Folders(drive)
        var failures =
            syncFolder(drive, folders, AREA_SAVES, directoriesManager.getSavesDirectory(), null, fileFilter, firstSync, onTransfer)
        if (cores.isEmpty()) return failures
        val coreNames = cores.map { it.coreName }.toSet()
        failures +=
            syncFolder(drive, folders, AREA_STATES, directoriesManager.getStatesDirectory(), coreNames, fileFilter, firstSync, onTransfer)
        failures += syncFolder(
            drive,
            folders,
            AREA_STATE_PREVIEWS,
            directoriesManager.getStatesPreviewDirectory(),
            coreNames,
            fileFilter,
            firstSync,
            onTransfer,
        )
        return failures
    }

    /** Quando o app foi instalado neste aparelho (atualizar o app não muda). */
    private fun installedAt(): Long =
        runCatching { appContext.packageManager.getPackageInfo(appContext.packageName, 0).firstInstallTime }.getOrDefault(0L)

    override fun computeSavesSpace() = getSizeHumanReadable(directoriesManager.getSavesDirectory())

    override fun computeStatesSpace(core: CoreID) = getSizeHumanReadable(File(directoriesManager.getStatesDirectory(), core.coreName))

    private fun getSizeHumanReadable(directory: File): String {
        val size = directory.walkBottomUp().fold(0L) { acc, file -> acc + file.length() }
        return android.text.format.Formatter.formatShortFileSize(appContext, size)
    }

    private suspend fun syncFolder(
        drive: Drive,
        folders: Folders,
        area: String,
        localFolder: File,
        prefixes: Set<String>?,
        fileFilter: ((String) -> Boolean)?,
        firstSync: Boolean,
        onTransfer: suspend (downloaded: Boolean) -> Unit,
    ): Int {
        currentCoroutineContext().ensureActive()
        val remoteFiles = buildRemoteFileMap(getRemoteFiles(drive, area))
        val localFiles = buildLocalFileMap(localFolder)

        var failures = 0
        (remoteFiles.keys + localFiles.keys)
            .filter { key -> prefixes == null || prefixes.any { key.startsWith(it) } }
            .filter { key -> fileFilter == null || fileFilter(key) }
            .forEach { key ->
                currentCoroutineContext().ensureActive()
                val ok = syncFile(drive, folders, area, localFolder, key, remoteFiles[key], localFiles[key], firstSync, onTransfer)
                if (!ok) failures++
            }
        return failures
    }

    private suspend fun syncFile(
        drive: Drive,
        folders: Folders,
        area: String,
        localFolder: File,
        relativePath: String,
        remoteFile: RemoteFile?,
        localFile: File?,
        firstSync: Boolean,
        onTransfer: suspend (downloaded: Boolean) -> Unit,
    ): Boolean =
        runCatching {
            when {
                remoteFile != null && localFile == null -> {
                    download(drive, remoteFile, File(localFolder, relativePath).apply { parentFile?.mkdirs() })
                    onTransfer(true)
                }
                remoteFile == null && localFile != null -> {
                    uploadNew(drive, folders.path(folderChain(area, relativePath)), area, localFile, relativePath)
                    onTransfer(false)
                }
                remoteFile != null && localFile != null && areDifferent(remoteFile, localFile) ->
                    when (direction(remoteFile.modifiedTime.value, localFile.lastModified(), firstSync)) {
                        Direction.UPLOAD -> {
                            uploadUpdate(drive, remoteFile, localFile)
                            onTransfer(false)
                        }
                        Direction.DOWNLOAD -> {
                            keepCopy(localFolder, localFile, relativePath)
                            download(drive, remoteFile, localFile)
                            onTransfer(true)
                        }
                        Direction.NONE -> Unit
                    }
            }
        }.onFailure {
            if (it is kotlinx.coroutines.CancellationException) throw it
            Timber.e(it, "Cartridge: não sincronizou $relativePath")
        }.isSuccess

    private fun areDifferent(
        remoteFile: RemoteFile,
        localFile: File,
    ): Boolean {
        if (remoteFile.modifiedTime.value == localFile.lastModified()) return false
        if (remoteFile.getSize() != localFile.length()) return true
        return remoteFile.md5Checksum != localFile.calculateMd5()
    }

    /** O arquivo do celular que vai ser trocado pelo do Drive (o mais recente) fica guardado aqui. */
    private fun keepCopy(
        localFolder: File,
        localFile: File,
        relativePath: String,
    ) {
        runCatching {
            val root = backupRoot(appContext.getExternalFilesDir(null), appContext.filesDir)
            val copy = File(root, "${localFolder.name}/$relativePath")
            copy.parentFile?.mkdirs()
            localFile.copyTo(copy, overwrite = true)
            copy.setLastModified(localFile.lastModified())
        }.onFailure { Timber.e(it, "Cartridge: não guardou a cópia de $relativePath") }
    }

    private fun uploadUpdate(
        drive: Drive,
        remoteFile: RemoteFile,
        localFile: File,
    ) {
        val metadata = RemoteFile().setModifiedTime(DateTime(localFile.lastModified()))
        drive.files().update(remoteFile.id, metadata, FileContent(MIME, localFile)).execute()
    }

    private fun uploadNew(
        drive: Drive,
        remoteFolderId: String,
        area: String,
        localFile: File,
        relativePath: String,
    ) {
        val metadata =
            RemoteFile()
                .setParents(listOf(remoteFolderId))
                .setName(localFile.name)
                .setAppProperties(mapOf(PROPERTY_LOCAL_PATH to relativePath, PROPERTY_AREA to area))
                .setModifiedTime(DateTime(localFile.lastModified()))
        drive.files().create(metadata, FileContent(MIME, localFile)).setFields("id").execute()
    }

    private suspend fun download(
        drive: Drive,
        remoteFile: RemoteFile,
        localFile: File,
    ) {
        if (remoteFile.getSize() == 0L) return
        // Baixa num arquivo ao lado e troca no fim: se a rede cair no meio, o save do celular fica inteiro.
        val partial = File(localFile.parentFile, localFile.name + ".baixando")
        partial.outputStream().use { drive.files().get(remoteFile.id).executeMediaAndDownloadTo(it) }
        // Se a busca de antes de abrir o jogo passou do tempo, o jogo já abriu: não troca mais nada.
        if (!currentCoroutineContext().isActive) {
            partial.delete()
            currentCoroutineContext().ensureActive()
        }
        if (!partial.renameTo(localFile)) {
            partial.copyTo(localFile, overwrite = true)
            partial.delete()
        }
        localFile.setLastModified(remoteFile.modifiedTime.value)
    }

    // Se houver dois arquivos do mesmo save no Drive (dois celulares enviando juntos), vale o mais novo.
    private fun buildRemoteFileMap(remoteFiles: Sequence<RemoteFile>): Map<String, RemoteFile> =
        remoteFiles
            .mapNotNull { file -> file.appProperties?.get(PROPERTY_LOCAL_PATH)?.let { it to file } }
            .groupBy({ it.first }, { it.second })
            .mapValues { (_, files) -> files.maxBy { it.modifiedTime?.value ?: 0L } }

    private fun buildLocalFileMap(folder: File): Map<String, File> =
        folder
            .walkBottomUp()
            .filter { it.exists() && !it.isDirectory && it.length() > 0 && !isTemporaryFile(it.name) }
            .map { it.toRelativeString(folder) to it }
            .toMap()

    /** As pastas do Drive, criadas quando faltam e lembradas durante uma sincronização. */
    private class Folders(private val drive: Drive) {
        private val known = HashMap<String, String>()

        /** A pasta "Cartridge" do Meu Drive (achada pela marca, mesmo que a pessoa a tenha movido). */
        private fun root(): String =
            known.getOrPut("") {
                drive.files().list()
                    .setSpaces("drive")
                    .setQ("appProperties has { key='$PROPERTY_ROOT' and value='1' } and mimeType = '$FOLDER_MIME' and trashed = false")
                    .setFields("files(id)")
                    .execute()
                    .files
                    .firstOrNull()
                    ?.id
                    ?: create(ROOT_FOLDER_NAME, "root", mapOf(PROPERTY_ROOT to "1"))
            }

        /** A pasta do caminho [chain] dentro de "Cartridge" (ex.: states/mgba). */
        fun path(chain: List<String>): String {
            var parent = root()
            chain.forEachIndexed { index, name ->
                val key = chain.subList(0, index + 1).joinToString("/")
                val current = parent
                parent = known.getOrPut(key) { child(current, name) ?: create(name, current, emptyMap()) }
            }
            return parent
        }

        private fun child(
            parent: String,
            name: String,
        ): String? =
            drive.files().list()
                .setSpaces("drive")
                .setQ("name = '${escape(name)}' and '$parent' in parents and mimeType = '$FOLDER_MIME' and trashed = false")
                .setFields("files(id)")
                .execute()
                .files
                .firstOrNull()
                ?.id

        private fun create(
            name: String,
            parent: String,
            properties: Map<String, String>,
        ): String {
            val metadata =
                RemoteFile()
                    .setParents(listOf(parent))
                    .setName(name)
                    .setMimeType(FOLDER_MIME)
                    .setAppProperties(properties.ifEmpty { null })
            return drive.files().create(metadata).setFields("id").execute().id
        }
    }

    /** Os arquivos de uma área (saves, states...), estejam na pasta que estiverem. */
    private fun getRemoteFiles(
        drive: Drive,
        area: String,
    ): Sequence<RemoteFile> =
        sequence {
            var pageToken: String? = null
            do {
                val result =
                    drive.files().list()
                        .setPageSize(500)
                        .setSpaces("drive")
                        .setQ("appProperties has { key='$PROPERTY_AREA' and value='$area' } and trashed = false and mimeType = '$MIME'")
                        .setFields("nextPageToken, files(id, name, size, appProperties, modifiedTime, parents, md5Checksum)")
                        .setPageToken(pageToken)
                        .execute()
                yieldAll(result.files)
                pageToken = result.nextPageToken
            } while (pageToken != null)
        }

    companion object {
        enum class Direction { NONE, UPLOAD, DOWNLOAD }

        /**
         * Para onde vai um arquivo que está diferente nos dois lados. Depois da primeira vez, o mais
         * recente vence. Na primeira sincronização do celular, o Drive vence (a cópia do celular fica
         * guardada): um celular reinstalado não manda o save novo de quem jogou antes de conectar.
         */
        fun direction(
            remoteModified: Long,
            localModified: Long,
            firstSync: Boolean,
        ): Direction =
            when {
                firstSync -> Direction.DOWNLOAD
                remoteModified < localModified -> Direction.UPLOAD
                remoteModified > localModified -> Direction.DOWNLOAD
                else -> Direction.NONE
            }

        /**
         * Primeira sincronização neste aparelho: nunca sincronizou, ou a data guardada é de antes da
         * instalação (o backup do Android trouxe as configurações de outro celular).
         */
        fun isFirstSync(
            lastSync: Long,
            installedAt: Long,
        ): Boolean = lastSync == 0L || lastSync < installedAt

        /** Se o arquivo (caminho dentro de saves/ ou states/) é do jogo de nome [fileStem]. */
        fun isFileOfGame(
            relativePath: String,
            fileStem: String,
        ): Boolean {
            // "<nome>." e não só "<nome>": "Mega Man X" não pode levar junto o "Mega Man X2".
            return relativePath.substringAfterLast('/').startsWith("$fileStem.")
        }

        /**
         * Arquivos de passagem que não vão para o Drive: o download em andamento e os do `AtomicFile`
         * (o `.new` enquanto grava e o `.bak` do Android antigo, que restauraria um save velho).
         */
        fun isTemporaryFile(name: String): Boolean = TEMPORARY_SUFFIXES.any { name.endsWith(it) }

        private val TEMPORARY_SUFFIXES = listOf(".baixando", ".new", ".bak", ".tmp")

        /** As pastas no Drive onde fica um arquivo da [area]: a área e as subpastas do celular. */
        fun folderChain(
            area: String,
            relativePath: String,
        ): List<String> = listOf(area) + relativePath.split('/').dropLast(1).filter { it.isNotEmpty() }

        /**
         * Pasta das cópias de segurança: na pasta do app em `Android/data` (a pessoa abre pelo
         * gerenciador de arquivos ou pelo cabo) ou, se o aparelho não tiver, dentro do app.
         */
        fun backupRoot(
            externalFilesDir: File?,
            filesDir: File,
        ): File = File(externalFilesDir ?: filesDir, BACKUP_FOLDER)

        /** Aspas e barras invertidas escapadas para uma busca do Drive. */
        fun escape(name: String): String = name.replace("\\", "\\\\").replace("'", "\\'")

        private const val PROPERTY_LOCAL_PATH = "localPath"
        private const val PROPERTY_AREA = "cartridgeArea"
        private const val PROPERTY_ROOT = "cartridgeRoot"
        private const val ROOT_FOLDER_NAME = "Cartridge"
        private const val AREA_SAVES = "saves"
        private const val AREA_STATES = "states"
        private const val AREA_STATE_PREVIEWS = "state-previews"
        private const val FOLDER_MIME = "application/vnd.google-apps.folder"
        private const val MIME = "application/x-binary"
        private const val BACKUP_FOLDER = "cartridge-drive-copias"
        private val syncLock = Mutex()
    }
}
