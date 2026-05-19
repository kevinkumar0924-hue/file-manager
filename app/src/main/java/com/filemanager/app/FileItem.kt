package com.filemanager.app

data class FileItem(
    val id: Long,
    val name: String,
    val path: String,
    val size: Long,
    val dateModified: Long,
    val mimeType: String = "",
    var isSelected: Boolean = false
) {
    fun getFormattedSize(): String {
        return when {
            size < 1024 -> "$size B"
            size < 1024 * 1024 -> "${size / 1024} KB"
            size < 1024 * 1024 * 1024 -> "${size / (1024 * 1024)} MB"
            else -> "${size / (1024 * 1024 * 1024)} GB"
        }
    }
}

enum class FileCategory(val title: String, val icon: Int) {
    IMAGES("Images", R.drawable.ic_image),
    VIDEOS("Videos", R.drawable.ic_video),
    PDF("PDFs", R.drawable.ic_pdf),
    DOCUMENTS("Docs", R.drawable.ic_document),
    APK("APKs", R.drawable.ic_apk)
}
