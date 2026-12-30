package hu.mostoha.mobile.kmp.huki.model.domain

data class RasterDownloadProgress(
    val total: Int,
    val stored: Int,
    val failed: Int,
    val downloadedBytes: Long,
) {
    val isFinished: Boolean
        get() = stored + failed >= total
}
