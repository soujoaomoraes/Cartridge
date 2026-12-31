package com.swordfish.lemuroid.lib.library

import com.swordfish.lemuroid.common.files.readLines
import com.swordfish.lemuroid.lib.storage.BaseStorageFile
import com.swordfish.lemuroid.lib.storage.GroupedStorageFiles
import com.swordfish.lemuroid.lib.storage.StorageProvider

object StorageFilesMerger {
    /** Merge files which belong to the same game. This includes bin/cue files and m3u playlists.*/
    fun mergeDataFiles(
        storageProvider: StorageProvider,
        files: List<BaseStorageFile>,
    ): List<GroupedStorageFiles> {
        val allFiles =
            files
                .associateWith { listOf<BaseStorageFile>() }
                .toMutableMap()

        mergeBinCueFiles(allFiles, storageProvider)
        removeInvalidBinCuePairs(allFiles, storageProvider)
        mergeM3UPlaylists(allFiles, storageProvider)
        removeInvalidM3UPlaylists(allFiles, storageProvider)
        addPico8Siblings(allFiles, files)

        return allFiles.map { GroupedStorageFiles(it.key, it.value) }
    }

    // Cartridge: o PICO-8 de vários cartuchos precisa dos irmãos e dos .lua na mesma pasta (Pico8Multicart).
    // Os irmãos continuam sendo jogos; só entram também como arquivos extras.
    private fun addPico8Siblings(
        allFiles: MutableMap<BaseStorageFile, List<BaseStorageFile>>,
        folderFiles: List<BaseStorageFile>,
    ) {
        val byName = folderFiles.associateBy { it.name }
        val names = folderFiles.map { it.name }
        allFiles.keys
            .filter { Pico8Multicart.isCart(it.name) }
            .forEach { cart ->
                val siblings = Pico8Multicart.siblingsOf(cart.name, names).mapNotNull { byName[it] }
                if (siblings.isNotEmpty()) allFiles[cart] = allFiles.getValue(cart) + siblings
            }
    }

    private fun removeInvalidM3UPlaylists(
        allFiles: MutableMap<BaseStorageFile, List<BaseStorageFile>>,
        storageProvider: StorageProvider,
    ) {
        val toBeRemoved = mutableListOf<BaseStorageFile>()

        allFiles.keys
            .asSequence()
            .filter { it.extension == "m3u" }
            .forEach { m3uFile ->
                val m3uFiles: List<String> =
                    runCatching {
                        storageProvider.getInputStream(m3uFile.uri)?.readLines()
                    }.getOrNull() ?: listOf()

                val filesNames = allFiles[m3uFile]?.map { it.name } ?: listOf()

                if (!filesNames.containsAll(m3uFiles)) {
                    toBeRemoved.add(m3uFile)
                }
            }

        toBeRemoved.forEach { allFiles.remove(it) }
    }

    private fun mergeM3UPlaylists(
        allFiles: MutableMap<BaseStorageFile, List<BaseStorageFile>>,
        storageProvider: StorageProvider,
    ) {
        val toBeRemoved = mutableListOf<BaseStorageFile>()

        allFiles.keys
            .asSequence()
            .filter { it.extension == "m3u" }
            .forEach { m3uFile ->
                val m3uFiles =
                    runCatching {
                        storageProvider.getInputStream(m3uFile.uri)?.readLines()
                    }.getOrNull() ?: listOf()

                val dataFiles = allFiles.filter { it.key.name in m3uFiles }

                allFiles[m3uFile] = allFiles[m3uFile]!! +
                    dataFiles.flatMap {
                        listOf(it.key) + it.value
                    }
                toBeRemoved.addAll(dataFiles.keys)
            }

        toBeRemoved.forEach { allFiles.remove(it) }
    }

    private fun removeInvalidBinCuePairs(
        allFiles: MutableMap<BaseStorageFile, List<BaseStorageFile>>,
        storageProvider: StorageProvider,
    ) {
        val toBeRemoved = mutableListOf<BaseStorageFile>()

        allFiles.keys
            .asSequence()
            .filter { it.extension in TRACK_LISTS }
            .forEach {
                val requestedFileNames = extractBinFiles(storageProvider, it).toSet()
                val givenFileNames = allFiles[it]?.map { it.name }?.toSet() ?: setOf()

                if (requestedFileNames != givenFileNames) toBeRemoved.add(it)
            }

        toBeRemoved.forEach { allFiles.remove(it) }
    }

    private fun mergeBinCueFiles(
        allFiles: MutableMap<BaseStorageFile, List<BaseStorageFile>>,
        storageProvider: StorageProvider,
    ) {
        val toBeRemoved = mutableListOf<BaseStorageFile>()

        allFiles.keys
            .asSequence()
            .filter { it.extension in TRACK_LISTS }
            .forEach { cueFile ->
                val requestedBinFiles = extractBinFiles(storageProvider, cueFile)

                val binFiles =
                    allFiles
                        .filter { it.key.name in requestedBinFiles }

                allFiles[cueFile] = (allFiles[cueFile] ?: listOf()) +
                    binFiles.flatMap {
                        listOf(it.key) + it.value
                    }
                toBeRemoved.addAll(binFiles.keys)
            }

        toBeRemoved.forEach { allFiles.remove(it) }
    }

    // Cartridge (spec 0013): o .gdi do Dreamcast também lista faixas, como o .cue.
    private val TRACK_LISTS = setOf("cue", "gdi")

    private fun extractBinFiles(
        storageProvider: StorageProvider,
        file: BaseStorageFile,
    ): List<String> =
        runCatching {
            val lines = storageProvider.getInputStream(file.uri)?.readLines() ?: listOf()
            if (file.extension == "gdi") {
                GdiTracks.parse(lines)
            } else {
                lines.mapNotNull { Regex("FILE \"(.*)\"").find(it)?.groupValues?.get(1) }
            }
        }.getOrDefault(listOf())
}
