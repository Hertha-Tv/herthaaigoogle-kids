package com.example.system

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.provider.Settings
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

data class AdGuardVpnStatus(
    val isVpnActive: Boolean = false,
    val isAdGuardInstalled: Boolean = false,
    val detectedPackage: String? = null,
    val activeTransportLabel: String = "Kein VPN-Tunnel"
)

class AdGuardManager(private val context: Context) {

    private val knownPackages = listOf(
        "com.adguard.android",
        "com.adguard.vpn",
        "com.adguard.android.contentblocker"
    )

    fun observeStatus(preferredPackage: String): Flow<AdGuardVpnStatus> = callbackFlow {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val sendCurrent = {
            trySend(readCurrentStatus(preferredPackage))
        }
        sendCurrent()

        if (cm == null) {
            awaitClose { }
            return@callbackFlow
        }

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                sendCurrent()
            }

            override fun onLost(network: Network) {
                sendCurrent()
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities
            ) {
                sendCurrent()
            }
        }

        val request = NetworkRequest.Builder()
            .removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
            .build()

        runCatching { cm.registerNetworkCallback(request, callback) }

        awaitClose {
            runCatching { cm.unregisterNetworkCallback(callback) }
        }
    }

    fun readCurrentStatus(preferredPackage: String): AdGuardVpnStatus {
        val installedPkg = findInstalledPackage(preferredPackage)
        val vpnActive = isAnyVpnActive()
        val label = when {
            vpnActive && installedPkg != null -> "AdGuard VPN geschützt"
            vpnActive -> "VPN-Tunnel aktiv"
            installedPkg != null -> "AdGuard bereit (VPN aus)"
            else -> "AdGuard nicht installiert"
        }
        return AdGuardVpnStatus(
            isVpnActive = vpnActive,
            isAdGuardInstalled = installedPkg != null,
            detectedPackage = installedPkg,
            activeTransportLabel = label
        )
    }

    private fun isAnyVpnActive(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        @Suppress("DEPRECATION")
        return cm.allNetworks.any { network ->
            val caps = cm.getNetworkCapabilities(network)
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
        }
    }

    private fun findInstalledPackage(preferredPackage: String): String? {
        val pm = context.packageManager
        val candidates = (listOf(preferredPackage) + knownPackages).distinct()
        for (pkg in candidates) {
            if (pkg.isBlank()) continue
            val exists = runCatching {
                pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
                true
            }.getOrElse {
                @Suppress("DEPRECATION")
                runCatching {
                    pm.getPackageInfo(pkg, 0)
                    true
                }.getOrDefault(false)
            }
            if (exists) return pkg
        }
        return null
    }

    fun launchAdGuardOrVpnSettings(preferredPackage: String): Boolean {
        val pkg = findInstalledPackage(preferredPackage)
        if (pkg != null) {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(pkg)
                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (launchIntent != null) {
                runCatching {
                    context.startActivity(launchIntent)
                    return true
                }
            }
        }
        return openVpnSettings()
    }

    fun openVpnSettings(): Boolean {
        val actions = listOf(
            Settings.ACTION_VPN_SETTINGS,
            Settings.ACTION_WIRELESS_SETTINGS,
            Settings.ACTION_SETTINGS
        )
        for (action in actions) {
            val started = runCatching {
                val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (started) return true
        }
        return false
    }
}
