package com.maxrave.simpmusic.expect

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import org.koin.mp.KoinPlatform.getKoin

private fun ConnectivityManager.hasValidatedInternet(): Boolean {
    val capabilities =
        try {
            getNetworkCapabilities(activeNetwork)
        } catch (_: SecurityException) {
            null
        } ?: return false
    return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
        capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
}

actual fun isNetworkOnline(): Boolean {
    val context: Context = getKoin().get()
    val connectivityManager = context.getSystemService(ConnectivityManager::class.java) ?: return false
    return connectivityManager.hasValidatedInternet()
}

actual fun observeNetworkOnline(): Flow<Boolean> =
    callbackFlow {
        val context: Context = getKoin().get()
        val connectivityManager = context.getSystemService(ConnectivityManager::class.java)
        if (connectivityManager == null) {
            trySend(true)
            close()
            return@callbackFlow
        }

        trySend(connectivityManager.hasValidatedInternet())

        val callback =
            object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    trySend(connectivityManager.hasValidatedInternet())
                }

                override fun onLost(network: Network) {
                    trySend(connectivityManager.hasValidatedInternet())
                }

                override fun onCapabilitiesChanged(
                    network: Network,
                    networkCapabilities: NetworkCapabilities,
                ) {
                    trySend(connectivityManager.hasValidatedInternet())
                }
            }

        val registered =
            try {
                connectivityManager.registerDefaultNetworkCallback(callback)
                true
            } catch (_: Exception) {
                try {
                    val request =
                        NetworkRequest
                            .Builder()
                            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                            .build()
                    connectivityManager.registerNetworkCallback(request, callback)
                    true
                } catch (_: Exception) {
                    false
                }
            }

        awaitClose {
            if (registered) {
                runCatching { connectivityManager.unregisterNetworkCallback(callback) }
            }
        }
    }.distinctUntilChanged()
