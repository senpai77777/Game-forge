package com.example.app

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class NetworkStatus(
    val isConnected: Boolean,
    val transportLabel: String,
)

class NetworkMonitor(context: Context) {
    private val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val _status = MutableStateFlow(readCurrentStatus())
    val status: StateFlow<NetworkStatus> = _status.asStateFlow()

    init {
        runCatching {
            val req = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm?.registerNetworkCallback(req, object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    _status.value = readCurrentStatus()
                }
                override fun onLost(network: Network) {
                    _status.value = readCurrentStatus()
                }
                override fun onCapabilitiesChanged(network: Network, nc: NetworkCapabilities) {
                    _status.value = readCurrentStatus()
                }
            })
        }
    }

    fun refresh() {
        _status.value = readCurrentStatus()
    }

    private fun readCurrentStatus(): NetworkStatus {
        val network = cm?.activeNetwork ?: return NetworkStatus(false, "Offline")
        val caps = cm.getNetworkCapabilities(network) ?: return NetworkStatus(false, "Offline")
        val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        if (!hasInternet) return NetworkStatus(false, "Offline")
        val label = when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Online (Wi-Fi)"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Online (Cellular)"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Online (Ethernet)"
            else -> "Online"
        }
        return NetworkStatus(true, label)
    }
}
