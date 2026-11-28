package com.nanerbs25.vimusicrevamped.utils

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

enum class NetworkStatus {
    Connected,
    Slow,
    Disconnected
}

@Composable
fun rememberNetworkStatus(): State<NetworkStatus> {
    val context = LocalContext.current
    val status = remember { mutableStateOf(NetworkStatus.Connected) }

    androidx.compose.runtime.DisposableEffect(context) {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

        fun updateStatus() {
            val activeNetwork = connectivityManager?.activeNetwork
            if (activeNetwork == null) {
                status.value = NetworkStatus.Disconnected
                return
            }
            val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork)
            if (capabilities == null || !capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
                status.value = NetworkStatus.Disconnected
                return
            }

            val isMetered = !capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
            val hasCellular = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
            val downlinkKbps = capabilities.linkDownstreamBandwidthKbps

            status.value = if (isMetered || hasCellular || (downlinkKbps in 1..1500)) {
                NetworkStatus.Slow
            } else {
                NetworkStatus.Connected
            }
        }

        updateStatus()

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { updateStatus() }
            override fun onLost(network: Network) { status.value = NetworkStatus.Disconnected }
            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                updateStatus()
            }
        }

        try {
            connectivityManager?.registerDefaultNetworkCallback(callback)
        } catch (_: Exception) {}

        onDispose {
            try {
                connectivityManager?.unregisterNetworkCallback(callback)
            } catch (_: Exception) {}
        }
    }

    return status
}
