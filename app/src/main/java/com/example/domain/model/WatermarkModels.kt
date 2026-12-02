package com.example.domain.model

enum class WatermarkTemplate(val storageKey: String) {
    MINIMAL_PROFESSIONAL("minimal_professional"),
    CLASSIC_LOCATION_CARD("classic_location_card"),
    COMPACT_CORNER("compact_corner"),
    MODERN_GLASS_BANNER("modern_glass_banner"),
    CLEAN_TEXT_OVERLAY("clean_text_overlay");

    companion object {
        fun fromKey(key: String?): WatermarkTemplate =
            entries.firstOrNull { it.storageKey == key } ?: MINIMAL_PROFESSIONAL
    }
}

enum class WatermarkPosition(val storageKey: String) {
    BOTTOM("bottom"),
    TOP("top");

    companion object {
        fun fromKey(key: String?): WatermarkPosition =
            entries.firstOrNull { it.storageKey == key } ?: BOTTOM
    }
}

enum class WatermarkCardStyle(val storageKey: String) {
    DARK("dark"),
    LIGHT("light"),
    TRANSPARENT("transparent");

    companion object {
        fun fromKey(key: String?): WatermarkCardStyle =
            entries.firstOrNull { it.storageKey == key } ?: DARK
    }
}

enum class WatermarkFontSize(val storageKey: String, val multiplier: Float) {
    SMALL("small", 0.85f),
    MEDIUM("medium", 1.0f),
    LARGE("large", 1.2f);

    companion object {
        fun fromKey(key: String?): WatermarkFontSize =
            entries.firstOrNull { it.storageKey == key } ?: MEDIUM
    }
}

enum class AppThemeMode(val storageKey: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String?): AppThemeMode =
            entries.firstOrNull { it.storageKey == key } ?: SYSTEM
    }
}

enum class AppLanguage(val code: String) {
    ENGLISH("en"),
    HINDI("hi");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

data class WatermarkConfig(
    val template: WatermarkTemplate = WatermarkTemplate.MINIMAL_PROFESSIONAL,
    val position: WatermarkPosition = WatermarkPosition.BOTTOM,
    val cardStyle: WatermarkCardStyle = WatermarkCardStyle.DARK,
    val fontSize: WatermarkFontSize = WatermarkFontSize.MEDIUM,
    val opacity: Float = 0.78f,
    val showDateTime: Boolean = true,
    val showAddress: Boolean = true,
    val showCoordinates: Boolean = true,
    val showAccuracy: Boolean = true,
    val showMapsUrl: Boolean = true,
    val showCustomNote: Boolean = true
)

data class UserPreferences(
    val watermarkConfig: WatermarkConfig = WatermarkConfig(),
    val shutterSoundEnabled: Boolean = true,
    val gridLinesEnabled: Boolean = false,
    val gpsWarningThresholdMeters: Int = 40, // 25, 40, 60, or 0 (Off)
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.ENGLISH
)
