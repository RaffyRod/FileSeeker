package com.fileseeker.app

import java.io.File
import java.util.Locale

object FileTypes {
    fun kind(file: File): String {
        val ext = file.extension.lowercase(Locale.US)
        return when (ext) {
            "jpg",
            "jpeg",
            "png",
            "gif",
            "webp",
            "bmp",
            "heic" -> "imagen"
            "mp4",
            "mkv",
            "avi",
            "mov",
            "webm",
            "3gp",
            "wmv",
            "flv",
            "m4v",
            "ts" -> "video"
            "mp3",
            "wav",
            "ogg",
            "opus",
            "m4a",
            "aac",
            "flac",
            "wma",
            "amr" -> "audio"
            "pdf",
            "txt",
            "doc",
            "docx",
            "xls",
            "xlsx",
            "ppt",
            "pptx",
            "csv" -> "documento"
            else -> "otro"
        }
    }

    fun mime(file: File): String {
        return when (kind(file)) {
            "imagen" -> "image/*"
            "video" -> "video/*"
            "audio" -> "audio/*"
            else -> "*/*"
        }
    }

    fun isPlayable(file: File): Boolean {
        val kind = kind(file)
        return kind == "video" || kind == "audio"
    }
}
