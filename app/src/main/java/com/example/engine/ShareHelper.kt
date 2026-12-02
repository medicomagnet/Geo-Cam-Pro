package com.example.engine

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import com.example.R
import com.example.domain.model.GeoPhoto

object ShareHelper {

    private const val WHATSAPP_PACKAGE = "com.whatsapp"
    private const val WHATSAPP_BUSINESS_PACKAGE = "com.whatsapp.w4b"

    fun shareToWhatsApp(context: Context, photo: GeoPhoto) {
        val imageUri = Uri.parse(photo.mediaStoreUri)
        val caption = GeoFormatters.buildWhatsAppCaption(photo)
        val targetPackage = resolveInstalledWhatsAppPackage(context)

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, imageUri)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (targetPackage != null) {
                setPackage(targetPackage)
            }
        }

        try {
            if (targetPackage != null) {
                context.startActivity(intent)
            } else {
                val chooser = Intent.createChooser(intent, context.getString(R.string.share_photo_chooser))
                context.startActivity(chooser)
            }
        } catch (_: Exception) {
            shareMore(context, photo)
        }
    }

    fun shareMore(context: Context, photo: GeoPhoto) {
        val imageUri = Uri.parse(photo.mediaStoreUri)
        val caption = GeoFormatters.buildWhatsAppCaption(photo)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, imageUri)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, context.getString(R.string.share_photo_chooser))
        runCatching { context.startActivity(chooser) }
    }

    fun shareMultiple(context: Context, photos: List<GeoPhoto>) {
        if (photos.isEmpty()) return
        if (photos.size == 1) {
            shareMore(context, photos.first())
            return
        }
        val uris = ArrayList<Uri>(photos.map { Uri.parse(it.mediaStoreUri) })
        val summary = photos.joinToString("\n\n") { GeoFormatters.buildWhatsAppCaption(it) }
        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "image/jpeg"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            putExtra(Intent.EXTRA_TEXT, summary)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, context.getString(R.string.share_multiple_chooser))
        runCatching { context.startActivity(chooser) }
    }

    fun openInMaps(context: Context, latitude: Double, longitude: Double) {
        val geoUri = Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude")
        val mapIntent = Intent(Intent.ACTION_VIEW, geoUri)
        try {
            context.startActivity(mapIntent)
        } catch (_: Exception) {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse(GeoFormatters.buildGoogleMapsUrl(latitude, longitude))
            )
            runCatching { context.startActivity(webIntent) }
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String, toastMessage: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
    }

    private fun resolveInstalledWhatsAppPackage(context: Context): String? {
        val pm = context.packageManager
        return listOf(WHATSAPP_PACKAGE, WHATSAPP_BUSINESS_PACKAGE).firstOrNull { pkg ->
            runCatching {
                pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
                true
            }.getOrElse {
                @Suppress("DEPRECATION")
                runCatching { pm.getPackageInfo(pkg, 0); true }.getOrDefault(false)
            }
        }
    }
}
