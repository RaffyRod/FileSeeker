package com.fileseeker.app

data class BrowseQuery(
    val text: String = "",
    val type: String = "",
    val date: String = "",
    val size: String = "",
    val sort: String = "fecha",
) {
    val searching: Boolean
        get() = text.isNotBlank() || type.isNotBlank() || date.isNotBlank() || size.isNotBlank()
}
