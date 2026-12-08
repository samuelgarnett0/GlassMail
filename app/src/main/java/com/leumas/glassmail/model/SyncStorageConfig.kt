package com.leumas.glassmail.model

enum class FetchFrequencyOption(val label: String, val intervalMinutes: Int) {
    MANUAL("Manual only", 0),
    EVERY_5_MIN("Every 5 minutes", 5),
    EVERY_15_MIN("Every 15 minutes", 15),
    EVERY_30_MIN("Every 30 minutes", 30),
    HOURLY("Every hour", 60)
}

enum class ImageAutoDownloadThreshold(val label: String, val maxAgeDays: Int) {
    ALWAYS("Always download all images", Int.MAX_VALUE),
    ONE_MONTH("Emails under 1 month old", 30),
    THREE_MONTHS("Emails under 3 months old", 90),
    SIX_MONTHS("Emails under 6 months old", 180),
    ONE_YEAR("Emails under 1 year old", 365),
    NEVER("Only on tap (save data)", 0)
}

data class SyncStorageConfig(
    val fetchFrequency: FetchFrequencyOption = FetchFrequencyOption.EVERY_15_MIN,
    val storageLimitMb: Int = 250,
    val imageAgeThreshold: ImageAutoDownloadThreshold = ImageAutoDownloadThreshold.THREE_MONTHS,
    val downloadOlderImagesOnTap: Boolean = true,
    val initialHistoricSyncComplete: Boolean = false
)
