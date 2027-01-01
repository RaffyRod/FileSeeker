package com.fileseeker.app

import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FileCatalog {
    fun visible(directory: File, query: BrowseQuery): List<File> {
        val source =
            if (query.searching) {
                directory.walkTopDown().maxDepth(6).filter { it != directory }.toList()
            } else {
                directory.listFiles()?.toList().orEmpty()
            }
        return source
            .filter { file ->
                if (query.text.isNotBlank() && !file.name.contains(query.text, ignoreCase = true)) {
                    return@filter false
                }
                if (file.isDirectory) {
                    return@filter !query.searching ||
                        query.text.isNotBlank() &&
                            query.type.isBlank() &&
                            query.date.isBlank() &&
                            query.size.isBlank()
                }
                matchesType(file, query.type) &&
                    matchesDate(file, query.date) &&
                    matchesSize(file, query.size)
            }
            .sortedWith(compare(query.sort))
    }

    private fun matchesType(file: File, type: String): Boolean {
        if (type.isBlank()) return true
        return FileTypes.kind(file) == type
    }

    private fun matchesDate(file: File, date: String): Boolean {
        if (date.isBlank()) return true
        val days = ((System.currentTimeMillis() - file.lastModified()) / 86_400_000L).toInt()
        return when (date) {
            "hoy" -> days == 0
            "7d" -> days <= 7
            "30d" -> days <= 30
            else ->
                SimpleDateFormat("yyyy", Locale.US).format(Date(file.lastModified())) ==
                    SimpleDateFormat("yyyy", Locale.US).format(Date())
        }
    }

    private fun matchesSize(file: File, size: String): Boolean {
        if (size.isBlank()) return true
        val mb = file.length() / (1024.0 * 1024.0)
        return when (size) {
            "s" -> mb < 1
            "m" -> mb >= 1 && mb < 10
            "l" -> mb >= 10 && mb < 100
            else -> mb >= 100
        }
    }

    private fun compare(sort: String): Comparator<File> {
        return when (sort) {
            "nombre" ->
                compareBy<File> { !it.isDirectory }
                    .thenBy { it.name.lowercase(Locale.getDefault()) }
            "tamano" -> compareBy<File> { !it.isDirectory }.thenByDescending { it.length() }
            else -> compareBy<File> { !it.isDirectory }.thenByDescending { it.lastModified() }
        }
    }
}
