package com.example.engine

import com.example.domain.model.GeoPhoto
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

object GeoFormatters {

    private val IST_ZONE: ZoneId = ZoneId.of("Asia/Kolkata")
    private val DATE_FORMATTER: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd-MM-yyyy", Locale.ENGLISH).withZone(IST_ZONE)
    private val TIME_FORMATTER: DateTimeFormatter =
        DateTimeFormatter.ofPattern("hh:mm:ss a", Locale.ENGLISH).withZone(IST_ZONE)
    private val FULL_DATE_TIME_FORMATTER: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd-MM-yyyy hh:mm:ss a", Locale.ENGLISH).withZone(IST_ZONE)

    fun formatIstDate(epochMillis: Long): String =
        DATE_FORMATTER.format(Instant.ofEpochMilli(epochMillis))

    fun formatIstTime(epochMillis: Long): String =
        "${TIME_FORMATTER.format(Instant.ofEpochMilli(epochMillis)).uppercase(Locale.ENGLISH)} IST"

    fun formatIstDateTime(epochMillis: Long): String =
        "${FULL_DATE_TIME_FORMATTER.format(Instant.ofEpochMilli(epochMillis)).uppercase(Locale.ENGLISH)} IST"

    fun formatCoordinates(latitude: Double, longitude: Double): String {
        val latDir = if (latitude >= 0) "N" else "S"
        val lngDir = if (longitude >= 0) "E" else "W"
        return String.format(
            Locale.ENGLISH,
            "%.6f° %s, %.6f° %s",
            abs(latitude),
            latDir,
            abs(longitude),
            lngDir
        )
    }

    fun formatCoordinatesDecimal(latitude: Double, longitude: Double): String =
        String.format(Locale.ENGLISH, "%.6f, %.6f", latitude, longitude)

    fun formatAccuracy(accuracyMeters: Float): String =
        "±${accuracyMeters.roundToInt().coerceAtLeast(1)}m"

    fun buildGoogleMapsUrl(latitude: Double, longitude: Double): String =
        String.format(Locale.ENGLISH, "https://maps.google.com/?q=%.6f,%.6f", latitude, longitude)

    fun buildShortMapsDisplayUrl(latitude: Double, longitude: Double): String =
        String.format(Locale.ENGLISH, "maps.google.com/?q=%.6f,%.6f", latitude, longitude)

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "0 KB"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return if (mb >= 1.0) {
            String.format(Locale.ENGLISH, "%.2f MB", mb)
        } else {
            String.format(Locale.ENGLISH, "%.0f KB", kb)
        }
    }

    fun formatResolution(widthPx: Int, heightPx: Int): String {
        if (widthPx <= 0 || heightPx <= 0) return "--"
        val mp = (widthPx.toLong() * heightPx.toLong()) / 1_000_000.0
        return String.format(Locale.ENGLISH, "%d × %d (%.1f MP)", widthPx, heightPx, mp)
    }

    fun buildWhatsAppCaption(photo: GeoPhoto): String {
        val sb = StringBuilder()
        sb.appendLine("📍 GeoCam Pro Verified Capture")
        sb.appendLine("🕒 ${formatIstDateTime(photo.captureTimeMillis)}")
        val addressDisplay = if (photo.isAddressPending || photo.address.isBlank()) {
            "Coordinates Only – Offline Capture"
        } else {
            photo.address
        }
        sb.appendLine("📌 $addressDisplay")
        sb.appendLine("🌐 ${formatCoordinates(photo.latitude, photo.longitude)}")
        sb.appendLine("🎯 Accuracy: ${formatAccuracy(photo.accuracyMeters)}")
        if (photo.customNote.isNotBlank()) {
            sb.appendLine("📝 Note: ${photo.customNote}")
        }
        if (photo.isMockLocation || photo.isClockMismatch) {
            val warnings = buildList {
                if (photo.isMockLocation) add("Possible Mock Location")
                if (photo.isClockMismatch) add("Clock Mismatch")
            }.joinToString(" • ")
            sb.appendLine("⚠️ Notice: $warnings")
        }
        sb.append("🗺️ Map: ${buildGoogleMapsUrl(photo.latitude, photo.longitude)}")
        return sb.toString()
    }
}
