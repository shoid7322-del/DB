package com.example.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.VpnCatalog
import com.example.data.VpnConnectionState
import com.example.data.VpnPreferencesRepository
import com.example.data.VpnProtocol
import com.example.data.VpnServer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.Dns
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

class One1111VpnService : VpnService() {

    companion object {
        private const val TAG = "One1111VpnService"
        private const val NOTIFICATION_CHANNEL_ID = "one1111_vpn_channel"
        private const val NOTIFICATION_ID = 1111

        const val ACTION_CONNECT = "com.one1111.vpn.ACTION_CONNECT"
        const val ACTION_DISCONNECT = "com.one1111.vpn.ACTION_DISCONNECT"
        const val ACTION_UPDATE_FLAGS = "com.one1111.vpn.ACTION_UPDATE_FLAGS"

        const val EXTRA_SERVER_ID = "extra_server_id"
        const val EXTRA_PROTOCOL = "extra_protocol"
        const val EXTRA_DNS_LEAK_PROTECTION = "extra_dns_leak_protection"
        const val EXTRA_AUTO_RECONNECT = "extra_auto_reconnect"
        const val EXTRA_GAMING_MODE = "extra_gaming_mode"

        private const val TUN_IPV4_CLIENT = "10.11.11.2"
        private const val TUN_IPV4_DNS = "10.11.11.1"
        private const val TUN_IPV6_CLIENT = "fd11:1111::2"
        private const val TUN_IPV6_DNS = "fd11:1111::1"

        private val DOH_MEDIA_TYPE = "application/dns-message".toMediaType()
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var tunnelJob: Job? = null
    private var reconnectJob: Job? = null

    @Volatile
    private var tunInterface: ParcelFileDescriptor? = null

    private val writeLock = Any()
    private val userRequestedStop = AtomicBoolean(false)
    private val querySemaphore = Semaphore(64)

    @Volatile
    private var currentServer: VpnServer = VpnCatalog.servers.first()

    @Volatile
    private var currentProtocol: VpnProtocol = VpnProtocol.DOH_ENCRYPTED_TUNNEL

    @Volatile
    private var dnsLeakProtectionEnabled: Boolean = true

    @Volatile
    private var autoReconnectEnabled: Boolean = true

    @Volatile
    private var gamingModeEnabled: Boolean = false

    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        registerNetworkMonitor()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_DISCONNECT -> {
                userRequestedStop.set(true)
                teardownTunnel(updateStateToDisconnected = true)
                stopForegroundCompat()
                stopSelf()
                return START_NOT_STICKY
            }

            ACTION_UPDATE_FLAGS -> {
                autoReconnectEnabled = intent.getBooleanExtra(EXTRA_AUTO_RECONNECT, autoReconnectEnabled)
                gamingModeEnabled = intent.getBooleanExtra(EXTRA_GAMING_MODE, gamingModeEnabled)
                return START_STICKY
            }

            ACTION_CONNECT -> {
                userRequestedStop.set(false)
                val serverId = intent.getStringExtra(EXTRA_SERVER_ID) ?: VpnCatalog.servers.first().id
                val protocolName = intent.getStringExtra(EXTRA_PROTOCOL)
                val protocol = protocolName?.let {
                    runCatching { VpnProtocol.valueOf(it) }.getOrNull()
                } ?: VpnProtocol.DOH_ENCRYPTED_TUNNEL

                currentServer = VpnCatalog.findById(serverId) ?: VpnCatalog.servers.first()
                currentProtocol = protocol
                dnsLeakProtectionEnabled = intent.getBooleanExtra(EXTRA_DNS_LEAK_PROTECTION, true)
                autoReconnectEnabled = intent.getBooleanExtra(EXTRA_AUTO_RECONNECT, true)
                gamingModeEnabled = intent.getBooleanExtra(EXTRA_GAMING_MODE, false)

                startForegroundCompat(buildStatusNotification("Connecting to ${currentServer.name}…"))
                startTunnel()
                return START_STICKY
            }

            null -> {
                userRequestedStop.set(false)
                startForegroundCompat(buildStatusNotification("Restoring 1111 VPN tunnel…"))
                serviceScope.launch {
                    val saved = runCatching {
                        VpnPreferencesRepository(applicationContext).settingsFlow.first()
                    }.getOrNull()
                    if (saved != null) {
                        currentServer = VpnCatalog.selectBestServer(
                            selectedServerId = saved.selectedServerId,
                            gamingMode = saved.gamingModeEnabled,
                            probes = emptyMap(),
                        )
                        currentProtocol = saved.protocol
                        dnsLeakProtectionEnabled = saved.dnsLeakProtection
                        autoReconnectEnabled = saved.autoReconnect
                        gamingModeEnabled = saved.gamingModeEnabled
                    }
                    if (!userRequestedStop.get()) {
                        startTunnel()
                    }
                }
                return START_STICKY
            }

            else -> return START_STICKY
        }
    }

    override fun onRevoke() {
        userRequestedStop.set(true)
        teardownTunnel(updateStateToDisconnected = true)
        stopForegroundCompat()
        stopSelf()
        super.onRevoke()
    }

    override fun onDestroy() {
        unregisterNetworkMonitor()
        teardownTunnel(updateStateToDisconnected = false)
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startTunnel() {
        reconnectJob?.cancel()
        tunnelJob?.cancel()
        closeTunInterface()

        val server = currentServer
        val protocol = currentProtocol
        val leakProtection = dnsLeakProtectionEnabled
        val gamingMode = gamingModeEnabled

        VpnTunnelState.setConnecting(server)

        tunnelJob = serviceScope.launch {
            try {
                if (prepare(this@One1111VpnService) != null) {
                    VpnTunnelState.setError("VPN permission required. Tap Connect to grant system access.")
                    stopForegroundCompat()
                    stopSelf()
                    return@launch
                }

                val builder = Builder()
                    .setSession("1111 VPN · ${server.name}")
                    .setMtu(1500)
                    .addAddress(TUN_IPV4_CLIENT, 32)
                    .addDnsServer(TUN_IPV4_DNS)
                    .addRoute(TUN_IPV4_DNS, 32)
                    .setBlocking(true)

                if (leakProtection) {
                    builder
                        .addAddress(TUN_IPV6_CLIENT, 128)
                        .addDnsServer(TUN_IPV6_DNS)
                        .addRoute(TUN_IPV6_DNS, 128)
                }

                try {
                    builder.addDisallowedApplication(packageName)
                } catch (_: PackageManager.NameNotFoundException) {
                    // Fallback: individual sockets are also protected with VpnService.protect()
                }

                val configureIntent = PendingIntent.getActivity(
                    this@One1111VpnService,
                    0,
                    Intent(this@One1111VpnService, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                builder.setConfigureIntent(configureIntent)

                val pfd = builder.establish()
                if (pfd == null) {
                    VpnTunnelState.setError("Android system could not establish the VPN tunnel interface.")
                    stopForegroundCompat()
                    stopSelf()
                    return@launch
                }

                tunInterface = pfd
                VpnTunnelState.setConnected(
                    server = server,
                    protocol = protocol,
                    dnsLeakProtection = leakProtection,
                    gamingMode = gamingMode,
                )
                updateNotification(
                    "Protected · ${server.name} (${protocol.shortTag})"
                )

                val dohClient = createDohClient(server)
                runPacketLoop(pfd, server, protocol, dohClient)
            } catch (e: IOException) {
                if (!userRequestedStop.get() && isActive) {
                    Log.w(TAG, "Tunnel IO error: ${e.message}")
                    if (autoReconnectEnabled) {
                        scheduleReconnect()
                    } else {
                        VpnTunnelState.setError("Tunnel disconnected: ${e.localizedMessage ?: "Network lost"}")
                        stopForegroundCompat()
                        stopSelf()
                    }
                }
            } catch (e: SecurityException) {
                VpnTunnelState.setError("VPN permission denied by system.")
                stopForegroundCompat()
                stopSelf()
            }
        }
    }

    private fun runPacketLoop(
        pfd: ParcelFileDescriptor,
        server: VpnServer,
        protocol: VpnProtocol,
        dohClient: OkHttpClient,
    ) {
        val inputStream = FileInputStream(pfd.fileDescriptor)
        val outputStream = FileOutputStream(pfd.fileDescriptor)
        val buffer = ByteArray(32767)

        try {
            while (!userRequestedStop.get() && serviceScope.isActive) {
                val readLen = inputStream.read(buffer)
                if (readLen < 0) break
                if (readLen == 0) continue

                val parsed = DnsPacketCodec.parse(buffer, readLen) ?: continue
                serviceScope.launch {
                    querySemaphore.withPermit {
                        val responseBytes = when (protocol) {
                            VpnProtocol.DOH_ENCRYPTED_TUNNEL ->
                                resolveViaDoh(dohClient, server, parsed.dnsPayload)
                            VpnProtocol.UDP_PROTECTED_TUNNEL ->
                                resolveViaProtectedUdp(server, parsed.dnsPayload)
                        }
                        if (responseBytes != null && !userRequestedStop.get()) {
                            val responsePacket = DnsPacketCodec.buildResponse(parsed, responseBytes)
                            synchronized(writeLock) {
                                try {
                                    outputStream.write(responsePacket)
                                    outputStream.flush()
                                } catch (writeErr: IOException) {
                                    Log.d(TAG, "TUN write skipped: ${writeErr.message}")
                                }
                            }
                            VpnTunnelState.recordDnsPacket(
                                isIpv6 = parsed.isIpv6,
                                bytesIn = readLen,
                                bytesOut = responsePacket.size,
                            )
                        }
                    }
                }
            }
        } finally {
            runCatching { inputStream.close() }
            runCatching { outputStream.close() }
        }
    }

    private fun createDohClient(server: VpnServer): OkHttpClient {
        val bootstrapDns = object : Dns {
            override fun lookup(hostname: String): List<InetAddress> {
                return if (hostname.equals(server.dohHost, ignoreCase = true)) {
                    try {
                        val rawIp = InetAddress.getByName(server.dnsIp).address
                        listOf(InetAddress.getByAddress(hostname, rawIp))
                    } catch (_: Exception) {
                        Dns.SYSTEM.lookup(hostname)
                    }
                } else {
                    Dns.SYSTEM.lookup(hostname)
                }
            }
        }
        return OkHttpClient.Builder()
            .dns(bootstrapDns)
            .connectTimeout(3, TimeUnit.SECONDS)
            .readTimeout(3, TimeUnit.SECONDS)
            .writeTimeout(3, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    private fun resolveViaDoh(
        client: OkHttpClient,
        server: VpnServer,
        dnsQuery: ByteArray,
    ): ByteArray? {
        return try {
            val request = Request.Builder()
                .url(server.dohUrl)
                .header("Accept", "application/dns-message")
                .post(dnsQuery.toRequestBody(DOH_MEDIA_TYPE))
                .build()
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    response.body?.bytes()
                } else {
                    resolveViaProtectedUdp(server, dnsQuery)
                }
            }
        } catch (_: Exception) {
            resolveViaProtectedUdp(server, dnsQuery)
        }
    }

    private fun resolveViaProtectedUdp(server: VpnServer, dnsQuery: ByteArray): ByteArray? {
        var socket: DatagramSocket? = null
        return try {
            socket = DatagramSocket()
            if (!protect(socket)) {
                Log.w(TAG, "Failed to protect UDP socket")
            }
            socket.soTimeout = 2500
            val address = InetAddress.getByName(server.dnsIp)
            val requestPacket = DatagramPacket(dnsQuery, dnsQuery.size, address, 53)
            socket.send(requestPacket)

            val responseBuffer = ByteArray(4096)
            val responsePacket = DatagramPacket(responseBuffer, responseBuffer.size)
            socket.receive(responsePacket)
            responseBuffer.copyOf(responsePacket.length)
        } catch (_: Exception) {
            null
        } finally {
            try {
                socket?.close()
            } catch (_: Exception) {
            }
        }
    }

    private fun scheduleReconnect() {
        if (reconnectJob?.isActive == true || userRequestedStop.get()) return
        reconnectJob = serviceScope.launch {
            for (attempt in 1..4) {
                if (userRequestedStop.get() || !isActive) return@launch
                VpnTunnelState.setReconnecting(currentServer, attempt)
                updateNotification("Reconnecting to ${currentServer.name} (attempt $attempt)…")
                delay(1500L * attempt)
                if (hasActivePhysicalNetwork()) {
                    startTunnel()
                    return@launch
                }
            }
            VpnTunnelState.setError("Network unavailable. Auto-reconnect paused until connectivity returns.")
        }
    }

    private fun registerNetworkMonitor() {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
            .build()
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                if (!userRequestedStop.get() && autoReconnectEnabled) {
                    val state = VpnTunnelState.connectionState.value
                    if (state is VpnConnectionState.Reconnecting || state is VpnConnectionState.Error) {
                        serviceScope.launch {
                            delay(500)
                            if (!userRequestedStop.get()) {
                                startTunnel()
                            }
                        }
                    }
                }
            }

            override fun onLost(network: Network) {
                if (!userRequestedStop.get() && autoReconnectEnabled) {
                    val state = VpnTunnelState.connectionState.value
                    if (state is VpnConnectionState.Connected && !hasActivePhysicalNetwork()) {
                        VpnTunnelState.setReconnecting(currentServer, 1)
                        updateNotification("Network change detected · Reconnecting…")
                    }
                }
            }
        }
        networkCallback = callback
        try {
            cm.registerNetworkCallback(request, callback)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to register NetworkCallback: ${e.message}")
        }
    }

    private fun unregisterNetworkMonitor() {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        networkCallback?.let {
            try {
                cm.unregisterNetworkCallback(it)
            } catch (_: Exception) {
            }
        }
        networkCallback = null
    }

    private fun hasActivePhysicalNetwork(): Boolean {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun teardownTunnel(updateStateToDisconnected: Boolean) {
        reconnectJob?.cancel()
        tunnelJob?.cancel()
        closeTunInterface()
        if (updateStateToDisconnected) {
            VpnTunnelState.setDisconnected()
        }
    }

    private fun closeTunInterface() {
        try {
            tunInterface?.close()
        } catch (_: IOException) {
        }
        tunInterface = null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.notification_channel_desc)
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildStatusNotification(contentText: String): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            1,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val disconnectIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, One1111VpnService::class.java).apply { action = ACTION_DISCONNECT },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(contentText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent)
            .addAction(0, getString(R.string.notification_action_disconnect), disconnectIntent)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun updateNotification(contentText: String) {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        manager.notify(NOTIFICATION_ID, buildStatusNotification(contentText))
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun stopForegroundCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
    }
}
