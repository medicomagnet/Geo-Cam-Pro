package com.example.data.location

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

data class GeocodingResult(
    val addressLine: String,
    val locality: String,
    val isPending: Boolean
)

@Singleton
class GeocodingRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val geocoder: Geocoder
) {
    fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    suspend fun reverseGeocode(latitude: Double, longitude: Double): GeocodingResult {
        if (!Geocoder.isPresent() || !isNetworkAvailable()) {
            return GeocodingResult(
                addressLine = "",
                locality = "",
                isPending = true
            )
        }

        return try {
            val addresses = fetchAddresses(latitude, longitude)
            val best = addresses.firstOrNull()
            if (best == null) {
                GeocodingResult(addressLine = "", locality = "", isPending = true)
            } else {
                val formatted = formatAddress(best)
                val locality = best.locality
                    ?: best.subLocality
                    ?: best.subAdminArea
                    ?: best.adminArea
                    ?: ""
                GeocodingResult(
                    addressLine = formatted,
                    locality = locality,
                    isPending = formatted.isBlank()
                )
            }
        } catch (_: IOException) {
            GeocodingResult(addressLine = "", locality = "", isPending = true)
        } catch (_: IllegalArgumentException) {
            GeocodingResult(addressLine = "", locality = "", isPending = true)
        } catch (_: Exception) {
            GeocodingResult(addressLine = "", locality = "", isPending = true)
        }
    }

    private suspend fun fetchAddresses(latitude: Double, longitude: Double): List<Address> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                geocoder.getFromLocation(
                    latitude,
                    longitude,
                    1,
                    object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<Address>) {
                            if (cont.isActive) cont.resume(addresses)
                        }

                        override fun onError(errorMessage: String?) {
                            if (cont.isActive) cont.resume(emptyList())
                        }
                    }
                )
            }
        } else {
            withContext(Dispatchers.IO) {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(latitude, longitude, 1).orEmpty()
            }
        }
    }

    private fun formatAddress(address: Address): String {
        val fullLine = (0..address.maxAddressLineIndex)
            .mapNotNull { address.getAddressLine(it)?.trim() }
            .filter { it.isNotBlank() }
            .joinToString(", ")
        if (fullLine.isNotBlank()) return fullLine

        val parts = linkedSetOf<String>()
        listOfNotNull(
            address.featureName,
            address.thoroughfare,
            address.subLocality,
            address.locality,
            address.subAdminArea,
            address.adminArea,
            address.postalCode,
            address.countryName
        ).forEach { part ->
            val trimmed = part.trim()
            if (trimmed.isNotBlank() && !trimmed.equals("unnamed road", ignoreCase = true)) {
                parts.add(trimmed)
            }
        }
        return parts.joinToString(", ")
    }
}
