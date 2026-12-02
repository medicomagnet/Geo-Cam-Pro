package com.example

import com.example.domain.model.GeoPhoto
import com.example.domain.model.WatermarkTemplate
import com.example.engine.GeoFormatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun coordinates_format_six_decimals_with_hemispheres() {
        val formatted = GeoFormatters.formatCoordinates(24.5214823, 83.0284194)
        assertEquals("24.521482° N, 83.028419° E", formatted)
    }

    @Test
    fun maps_url_and_whatsapp_caption_contain_required_fields() {
        val photo = GeoPhoto(
            id = 1L,
            mediaStoreUri = "content://media/external/images/media/1",
            displayName = "GEOCAM_20261130_093000.jpg",
            latitude = 24.521482,
            longitude = 83.028419,
            accuracyMeters = 8.4f,
            address = "Robertsganj, Sonbhadra, UP",
            locality = "Robertsganj",
            customNote = "PHC Inspection",
            captureTimeMillis = 1796011200000L,
            gpsTimeMillis = 1796011200000L,
            isAddressPending = false,
            isMockLocation = false,
            isClockMismatch = false,
            widthPx = 4000,
            heightPx = 3000,
            fileSizeBytes = 3_145_728L,
            templateUsed = WatermarkTemplate.MINIMAL_PROFESSIONAL
        )

        val caption = GeoFormatters.buildWhatsAppCaption(photo)
        assertTrue(caption.contains("Robertsganj, Sonbhadra, UP"))
        assertTrue(caption.contains("24.521482° N, 83.028419° E"))
        assertTrue(caption.contains("±8m"))
        assertTrue(caption.contains("PHC Inspection"))
        assertTrue(caption.contains("https://maps.google.com/?q=24.521482,83.028419"))
        assertTrue(caption.contains("IST"))
    }
}
