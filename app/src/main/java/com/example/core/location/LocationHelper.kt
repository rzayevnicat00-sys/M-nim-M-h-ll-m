package com.example.core.location

import android.annotation.SuppressLint
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.tasks.await

data class GpsCoordinates(
  val latitude: Double,
  val longitude: Double,
)

class LocationHelper(context: Context) {
  private val appContext = context.applicationContext
  private val fusedClient = LocationServices.getFusedLocationProviderClient(appContext)

  @SuppressLint("MissingPermission")
  suspend fun fetchCurrentLocation(): Result<GpsCoordinates> =
    try {
      val tokenSource = CancellationTokenSource()
      val current =
        fusedClient
          .getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, tokenSource.token)
          .await()
      if (current != null) {
        Result.success(GpsCoordinates(current.latitude, current.longitude))
      } else {
        val last = fusedClient.lastLocation.await()
        if (last != null) {
          Result.success(GpsCoordinates(last.latitude, last.longitude))
        } else {
          Result.failure(IllegalStateException("GPS coordinates unavailable"))
        }
      }
    } catch (e: Exception) {
      Result.failure(e)
    }
}

class ConnectivityObserver(context: Context) {
  private val cm =
    context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

  fun isCurrentlyOnline(): Boolean {
    val active = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(active) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
  }

  fun observeOnline(): Flow<Boolean> =
    callbackFlow {
        trySend(isCurrentlyOnline())
        val callback =
          object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
              trySend(true)
            }

            override fun onLost(network: Network) {
              trySend(isCurrentlyOnline())
            }

            override fun onCapabilitiesChanged(
              network: Network,
              networkCapabilities: NetworkCapabilities,
            ) {
              trySend(
                networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
              )
            }
          }
        val request =
          NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        cm.registerNetworkCallback(request, callback)
        awaitClose { cm.unregisterNetworkCallback(callback) }
      }
      .distinctUntilChanged()
}
