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

private fun ConnectivityManager.hasValidatedInternet(network: Network? = activeNetwork): Boolean {
    val capabilities =
        try {
            getNetworkCapabilities(network)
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
                    trySend(
                        connectivityManager.hasValidatedInternet(network) ||
                            connectivityManager.hasValidatedInternet(),
                    )
                }

                override fun onLost(network: Network) {
                    val current = connectivityManager.activeNetwork
                    if (current == null || current == network) {
                        trySend(false)
                    } else {
                        trySend(connectivityManager.hasValidatedInternet(current))
                    }
                }

                override fun onUnavailable() {
                    trySend(false)
                }

                override fun onCapabilitiesChanged(
                    network: Network,
                    networkCapabilities: NetworkCapabilities,
                ) {
                    val validated =
                        networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                            networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                    if (network == connectivityManager.activeNetwork) {
                        trySend(validated)
                    } else {
                        trySend(validated || connectivityManager.hasValidatedInternet())
                    }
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
