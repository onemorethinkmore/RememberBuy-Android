package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.example.data.model.SupermarketStore
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

data class DeviceLocation(
    val latitude: Double,
    val longitude: Double
)

fun hasAnyLocationPermission(context: Context): Boolean {
    val fine = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    return fine || coarse
}

@SuppressLint("MissingPermission")
suspend fun fetchCurrentDeviceLocation(context: Context): DeviceLocation? {
    if (!hasAnyLocationPermission(context)) return null

    val fusedClient = LocationServices.getFusedLocationProviderClient(context)

    // 1. Prefer fresh current location via FusedLocationProviderClient
    val fresh = withTimeoutOrNull(7000L) {
        suspendCancellableCoroutine<Location?> { cont ->
            val cts = CancellationTokenSource()
            cont.invokeOnCancellation { cts.cancel() }
            val hasFine = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            val priority = if (hasFine) {
                Priority.PRIORITY_HIGH_ACCURACY
            } else {
                Priority.PRIORITY_BALANCED_POWER_ACCURACY
            }
            runCatching {
                fusedClient.getCurrentLocation(priority, cts.token)
                    .addOnSuccessListener { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
            }.onFailure {
                if (cont.isActive) cont.resume(null)
            }
        }
    }
    if (fresh != null) {
        return DeviceLocation(fresh.latitude, fresh.longitude)
    }

    // 2. Fallback to FusedLocationProviderClient.lastLocation
    val lastFused = withTimeoutOrNull(2500L) {
        suspendCancellableCoroutine<Location?> { cont ->
            runCatching {
                fusedClient.lastLocation
                    .addOnSuccessListener { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
            }.onFailure {
                if (cont.isActive) cont.resume(null)
            }
        }
    }
    if (lastFused != null) {
        return DeviceLocation(lastFused.latitude, lastFused.longitude)
    }

    // 3. Fallback to Android LocationManager (useful on devices without active GMS)
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val providers = listOf(
        LocationManager.GPS_PROVIDER,
        LocationManager.NETWORK_PROVIDER,
        LocationManager.PASSIVE_PROVIDER
    )
    var bestLoc: Location? = null
    for (provider in providers) {
        val loc = runCatching { lm.getLastKnownLocation(provider) }.getOrNull() ?: continue
        if (bestLoc == null || loc.time > bestLoc.time) {
            bestLoc = loc
        }
    }
    return bestLoc?.let { DeviceLocation(it.latitude, it.longitude) }
}

fun copyStoreAddressToClipboard(
    context: Context,
    store: SupermarketStore,
    lang: AppLanguage
): String {
    val textToCopy = buildStoreDestinationQuery(store, lang)
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(store.displayName(lang), textToCopy))
    return textToCopy
}

fun buildStoreDestinationQuery(store: SupermarketStore, lang: AppLanguage): String {
    val name = store.displayName(lang)
    return if (store.hasDetailedAddress) {
        if (store.address.contains(name, ignoreCase = true)) {
            store.address
        } else {
            "${store.address} ($name)"
        }
    } else {
        "$name ${store.district} ${store.latitude},${store.longitude}".trim()
    }
}

/**
 * Copies the branch address to clipboard so it's ready, and launches the Google Maps app
 * with the branch address pre-filled as the navigation destination.
 */
fun openGoogleMapsNavigation(
    context: Context,
    store: SupermarketStore,
    lang: AppLanguage
) {
    val destination = copyStoreAddressToClipboard(context, store, lang)
    val encodedDest = Uri.encode(destination)

    // Directions URL with destination pre-filled in Google Maps
    val mapsDirectionsUri = Uri.parse(
        "https://www.google.com/maps/dir/?api=1&destination=$encodedDest&travelmode=walking"
    )
    val googleMapsIntent = Intent(Intent.ACTION_VIEW, mapsDirectionsUri).apply {
        setPackage("com.google.android.apps.maps")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    val launched = runCatching {
        if (googleMapsIntent.resolveActivity(context.packageManager) != null) {
            context.startActivity(googleMapsIntent)
            true
        } else {
            false
        }
    }.getOrDefault(false)

    if (!launched) {
        // Fallback: geo URI or browser Google Maps
        val geoUri = Uri.parse("geo:${store.latitude},${store.longitude}?q=$encodedDest")
        val geoIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val geoLaunched = runCatching {
            if (geoIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(geoIntent)
                true
            } else {
                false
            }
        }.getOrDefault(false)

        if (!geoLaunched) {
            runCatching {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, mapsDirectionsUri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }

    val msg = if (lang == AppLanguage.EN) {
        "Copied branch address & opening Google Maps"
    } else {
        "已複製分店地址並開啟 Google 地圖導航"
    }
    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
}
