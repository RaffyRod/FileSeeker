package com.fileseeker.app

import java.io.File

class TrashStore(
    private val trashDir: File,
    private val rootDir: File,
) {
    fun items(): List<File> =
        trashDir.listFiles()?.sortedByDescending { it.lastModified() }.orEmpty()

    fun move(file: File): Boolean {
        val target = File(trashDir, "${System.currentTimeMillis()}_${file.name}")
        if (!file.renameTo(target)) return false
        File(trashDir, "${target.name}.origen").writeText(file.absolutePath)
        return true
    }

    fun restore(file: File): Boolean {
        if (file.name.endsWith(".origen")) return false
        val origin = File(trashDir, "${file.name}.origen")
        val fallback = File(rootDir, file.name.substringAfter("_"))
        val destination = File(if (origin.exists()) origin.readText() else fallback.absolutePath)
        destination.parentFile?.mkdirs()
        if (!file.renameTo(destination)) return false
        origin.delete()
        return true
    }

    fun deleteForever(file: File) {
        file.delete()
    }
}
