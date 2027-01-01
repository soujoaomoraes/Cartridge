// Cartridge (GPLv3): cabo link com jogos diferentes (spec 0017, passo 4).
package com.swordfish.lemuroid.app.shared.game.netplay

import android.content.Context
import android.net.Uri
import com.swordfish.lemuroid.lib.library.SystemID
import com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase
import com.swordfish.lemuroid.lib.library.db.entity.Game
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.InputStream
import java.util.zip.ZipInputStream

/**
 * As ROMs de GBA da biblioteca deste celular, lidas pelo app (o motor não abre os `content://`).
 * Para achar a ROM do amigo, lê só o cabeçalho de cada jogo de GBA e o arquivo inteiro só das
 * candidatas com o mesmo código e título, conferindo o CRC ([RomFingerprint]).
 */
class CaboRoms(
    private val context: Context,
    private val db: RetrogradeDatabase,
) {
    /** A ROM inteira do jogo (solta ou dentro de um .zip), ou nulo se não deu para ler. */
    suspend fun read(game: Game): ByteArray? =
        withContext(Dispatchers.IO) {
            runCatching { open(game)?.use { it.readBytes() } }
                .onFailure { Timber.w(it, "cabo: não consegui ler %s", game.fileName) }
                .getOrNull()
        }

    /** Procura na biblioteca a ROM com a identidade [id]; devolve os bytes dela ou nulo. */
    suspend fun find(id: RomFingerprint.Id): ByteArray? =
        withContext(Dispatchers.IO) {
            val games = db.gameDao().selectAllBySystem(SystemID.GBA.dbname)
            for (game in games) {
                val header = runCatching { open(game)?.use { readStart(it) } }.getOrNull() ?: continue
                if (RomFingerprint.header(header) != (id.code to id.title)) continue
                val rom = read(game) ?: continue
                if (RomFingerprint.of(rom) == id) {
                    Timber.i("cabo: ROM %s achada em %s", id.text, game.fileName)
                    return@withContext rom
                }
            }
            Timber.i("cabo: ROM %s não está na biblioteca", id.text)
            null
        }

    // O jogo pode estar dentro de um .zip (o Lemuroid guarda o .zip em fileUri e a ROM em fileName).
    private fun open(game: Game): InputStream? {
        val stream = context.contentResolver.openInputStream(Uri.parse(game.fileUri)) ?: return null
        val buffered = stream.buffered()
        buffered.mark(4)
        val magic = ByteArray(4)
        val read = buffered.read(magic)
        buffered.reset()
        val zipped = read == 4 && magic[0] == 'P'.code.toByte() && magic[1] == 'K'.code.toByte() && magic[2].toInt() == 3
        if (!zipped) return buffered
        // O arquivo que o Lemuroid carrega (fileName); só sem ele, o primeiro .gba do zip.
        val names = ZipInputStream(buffered).use { zip -> generateSequence { zip.nextEntry }.filter { !it.isDirectory }.map { it.name }.toList() }
        val wanted = names.firstOrNull { it == game.fileName } ?: names.firstOrNull { it.endsWith(".gba", ignoreCase = true) } ?: return null
        val zip = ZipInputStream(context.contentResolver.openInputStream(Uri.parse(game.fileUri)) ?: return null)
        while (true) {
            val entry = zip.nextEntry ?: break
            if (entry.name == wanted) return zip
        }
        zip.close()
        return null
    }

    private fun readStart(stream: InputStream): ByteArray {
        val start = ByteArray(RomFingerprint.HEADER_SIZE)
        var total = 0
        while (total < start.size) {
            val count = stream.read(start, total, start.size - total)
            if (count < 0) break
            total += count
        }
        return start.copyOf(total)
    }
}
