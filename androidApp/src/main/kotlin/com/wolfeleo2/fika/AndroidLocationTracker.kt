package com.wolfeleo2.fika

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.wolfeleo2.fika.tracking.LocationTracker
import com.wolfeleo2.fika.tracking.Ping
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Starts and stops [LocationService]. The service flips [running] as it comes up and goes down. */
class AndroidLocationTracker(private val context: Context) : LocationTracker {
    internal val running = MutableStateFlow(false)
    override val isTracking: StateFlow<Boolean> = running.asStateFlow()

    override fun hasPermission(): Boolean =
        context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    override fun start(orderId: String, customerFirstName: String): Boolean {
        if (!hasPermission()) return false
        return try {
            context.startForegroundService(
                Intent(context, LocationService::class.java)
                    .setAction(LocationService.ACTION_START)
                    .putExtra(LocationService.EXTRA_ORDER_ID, orderId)
                    .putExtra(LocationService.EXTRA_NAME, customerFirstName),
            )
            running.value = true
            true
        } catch (e: Exception) {
            // e.g. started while the app is not allowed to run a foreground service.
            false
        }
    }

    override fun stop() {
        context.stopService(Intent(context, LocationService::class.java))
        running.value = false
    }

    @SuppressLint("MissingPermission") // hasPermission is checked first
    override suspend fun currentPosition(): Ping? {
        if (!hasPermission()) return null
        // While tracking, a recent fix is usually there already, so this rarely waits.
        val request = CurrentLocationRequest.Builder()
            .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
            .setMaxUpdateAgeMillis(MAX_FIX_AGE_MS)
            .setDurationMillis(FIX_TIMEOUT_MS)
            .build()
        val cancel = CancellationTokenSource()
        val location = withTimeoutOrNull(FIX_TIMEOUT_MS) {
            suspendCancellableCoroutine<Location?> { cont ->
                cont.invokeOnCancellation { cancel.cancel() }
                LocationServices.getFusedLocationProviderClient(context)
                    .getCurrentLocation(request, cancel.token)
                    .addOnCompleteListener { if (cont.isActive) cont.resume(if (it.isSuccessful) it.result else null) }
            }
        }
        return location?.toPing()
    }

    private companion object {
        const val MAX_FIX_AGE_MS = 15_000L
        const val FIX_TIMEOUT_MS = 5_000L
    }
}

internal fun Location.toPing() = Ping(
    lat = latitude,
    lng = longitude,
    heading = if (hasBearing()) bearing else null,
    speed = if (hasSpeed()) speed else null,
    accuracy = if (hasAccuracy()) accuracy else null,
    atMillis = time,
)
