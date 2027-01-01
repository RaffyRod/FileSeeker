package com.fileseeker.app

import java.io.File

class TrashStore(
    private val trashDir: File,
    private val rootDir: File,
) {
    fun items(): List<File> =
        trashDir
            .listFiles()
            ?.filter { !it.name.endsWith(".origen") }
            ?.sortedByDescending { it.lastModified() }
            .orEmpty()

    fun originalName(file: File): String {
        val split = file.name.indexOf('_')
        if (split <= 0) return file.name
        val prefix = file.name.substring(0, split)
        if (prefix.all { it.isDigit() }) return file.name.substring(split + 1)
        return file.name
    }

    fun move(file: File): Boolean {
        val target = File(trashDir, "${System.currentTimeMillis()}_${file.name}")
        if (target.exists()) return false
        if (!relocate(file, target)) return false
        val sidecar = File(trashDir, "${target.name}.origen")
        val wrote =
            try {
                sidecar.writeText(file.absolutePath)
                sidecar.exists()
            } catch (_: Exception) {
                false
            }
        if (wrote) return true
        relocate(target, file)
        deletePath(sidecar)
        return false
    }

    fun restore(file: File): Boolean {
        if (file.name.endsWith(".origen")) return false
        val origin = File(trashDir, "${file.name}.origen")
        val fallback = File(rootDir, originalName(file))
        val destination =
            File(if (origin.exists()) origin.readText().trim() else fallback.absolutePath)
        if (destination.exists()) return false
        destination.parentFile?.mkdirs()
        if (!relocate(file, destination)) return false
        origin.delete()
        return true
    }

    fun deleteForever(file: File): Boolean {
        val deleted = deletePath(file)
        val sidecarDeleted = deletePath(File(trashDir, "${file.name}.origen"))
        return deleted && sidecarDeleted
    }

    fun empty(): Boolean {
        val files = trashDir.listFiles() ?: return true
        var emptied = true
        for (file in files) {
            if (!deletePath(file)) emptied = false
        }
        return emptied
    }

    private fun relocate(
        source: File,
        target: File,
    ): Boolean {
        if (source.renameTo(target)) return true
        val copied =
            try {
                source.copyRecursively(target, overwrite = false)
            } catch (_: Exception) {
                false
            }
        if (!copied) {
            deletePath(target)
            return false
        }
        val removed =
            try {
                if (source.isDirectory) source.deleteRecursively() else source.delete()
            } catch (_: Exception) {
                false
            }
        if (removed) return true
        deletePath(target)
        return false
    }

    private fun deletePath(file: File): Boolean {
        if (!file.exists()) return true
        return try {
            if (file.isDirectory) file.deleteRecursively() else file.delete()
        } catch (_: Exception) {
            false
        }
    }
}
