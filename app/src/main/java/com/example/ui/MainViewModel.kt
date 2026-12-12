package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.VpnService
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ServerProbeResult
import com.example.data.TrafficTelemetry
import com.example.data.UserSettings
import com.example.data.VpnCatalog
import com.example.data.VpnConnectionState
import com.example.data.VpnPreferencesRepository
import com.example.data.VpnProtocol
import com.example.data.VpnServer
import com.example.network.NetworkProber
import com.example.network.StabilityReport
import com.example.network.TrafficMonitor
import com.example.vpn.One1111VpnService
import com.example.vpn.VpnTunnelState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class VpnUiState(
    val settings: UserSettings = UserSettings(),
    val connectionState: VpnConnectionState = VpnConnectionState.Disconnected,
    val resolvedServer: VpnServer = VpnCatalog.servers.first(),
    val serverProbes: Map<String, ServerProbeResult> = emptyMap(),
    val telemetry: TrafficTelemetry = TrafficTelemetry(),
    val sessionDurationSeconds: Long = 0L,
    val isScanningServers: Boolean = false,
    val isRunningBenchmark: Boolean = false,
    val stabilityReport: StabilityReport? = null,
    val isDeviceOnline: Boolean = true,
)

sealed interface VpnUiEvent {
    data class RequestVpnPermission(val intent: Intent) : VpnUiEvent
    data class ShowMessage(val message: String) : VpnUiEvent
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = VpnPreferencesRepository(application.applicationContext)
    private val prober = NetworkProber(application.applicationContext)
    private val trafficMonitor = TrafficMonitor()

    private val _probes = MutableStateFlow<Map<String, ServerProbeResult>>(emptyMap())
    private val _telemetry = MutableStateFlow(TrafficTelemetry())
    private val _durationSec = MutableStateFlow(0L)
    private val _isScanning = MutableStateFlow(false)
    private val _isBenchmarking = MutableStateFlow(false)
    private val _stabilityReport = MutableStateFlow<StabilityReport?>(null)
    private val _isOnline = MutableStateFlow(true)
    private val _settings = MutableStateFlow(UserSettings())

    private val _uiState = MutableStateFlow(VpnUiState())
    val uiState: StateFlow<VpnUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<VpnUiEvent>()
    val events: SharedFlow<VpnUiEvent> = _events.asSharedFlow()

    private var lastConnectedState = false

    init {
        viewModelScope.launch {
            prefsRepo.settingsFlow.collect { loaded ->
                _settings.value = loaded
            }
        }

        viewModelScope.launch {
            combine(
                _settings,
                VpnTunnelState.connectionState,
                _probes,
                _telemetry,
                _durationSec,
            ) { settings, connState, probes, telemetry, duration ->
                val resolved = VpnCatalog.selectBestServer(
                    selectedServerId = settings.selectedServerId,
                    gamingMode = settings.gamingModeEnabled,
                    probes = probes,
                )
                VpnUiState(
                    settings = settings,
                    connectionState = connState,
                    resolvedServer = resolved,
                    serverProbes = probes,
                    telemetry = telemetry,
                    sessionDurationSeconds = duration,
                    isScanningServers = _isScanning.value,
                    isRunningBenchmark = _isBenchmarking.value,
                    stabilityReport = _stabilityReport.value,
                    isDeviceOnline = _isOnline.value,
                )
            }.collect { state ->
                _uiState.value = state
            }
        }

        startTelemetryLoop()
        refreshServerLatencies()
    }

    private fun startTelemetryLoop() {
        viewModelScope.launch {
            while (isActive) {
                val conn = VpnTunnelState.connectionState.value
                val counters = VpnTunnelState.counters.value
                val isConnected = conn is VpnConnectionState.Connected

                if (isConnected && !lastConnectedState) {
                    trafficMonitor.resetSession()
                }
                lastConnectedState = isConnected

                _isOnline.value = prober.isNetworkOnline()
                _telemetry.value = trafficMonitor.sample(isConnected, counters)

                _durationSec.value = if (conn is VpnConnectionState.Connected) {
                    ((System.currentTimeMillis() - conn.connectedSinceEpochMs) / 1000L).coerceAtLeast(0L)
                } else {
                    0L
                }

                val intervalMs = if (_settings.value.batteryEfficientMode && !isConnected) 2000L else 1000L
                delay(intervalMs)
            }
        }
    }

    fun onToggleConnection() {
        val current = VpnTunnelState.connectionState.value
        when (current) {
            is VpnConnectionState.Connected,
            is VpnConnectionState.Connecting,
            is VpnConnectionState.Reconnecting -> disconnectVpn()
            is VpnConnectionState.Disconnected,
            is VpnConnectionState.Error -> requestConnect()
        }
    }

    fun onVpnPermissionResult(granted: Boolean) {
        if (granted) {
            startVpnServiceInternal()
        } else {
            viewModelScope.launch {
                _events.emit(VpnUiEvent.ShowMessage("VPN permission is required to start the encrypted tunnel."))
            }
        }
    }

    private fun requestConnect() {
        val context = getApplication<Application>()
        val prepareIntent = VpnService.prepare(context)
        if (prepareIntent != null) {
            viewModelScope.launch {
                _events.emit(VpnUiEvent.RequestVpnPermission(prepareIntent))
            }
        } else {
            startVpnServiceInternal()
        }
    }

    private fun startVpnServiceInternal() {
        val context = getApplication<Application>()
        val settings = _settings.value
        val targetServer = VpnCatalog.selectBestServer(
            selectedServerId = settings.selectedServerId,
            gamingMode = settings.gamingModeEnabled,
            probes = _probes.value,
        )

        val intent = Intent(context, One1111VpnService::class.java).apply {
            action = One1111VpnService.ACTION_CONNECT
            putExtra(One1111VpnService.EXTRA_SERVER_ID, targetServer.id)
            putExtra(One1111VpnService.EXTRA_PROTOCOL, settings.protocol.name)
            putExtra(One1111VpnService.EXTRA_DNS_LEAK_PROTECTION, settings.dnsLeakProtection)
            putExtra(One1111VpnService.EXTRA_AUTO_RECONNECT, settings.autoReconnect)
            putExtra(One1111VpnService.EXTRA_GAMING_MODE, settings.gamingModeEnabled)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }
    }

    fun disconnectVpn() {
        val context = getApplication<Application>()
        val intent = Intent(context, One1111VpnService::class.java).apply {
            action = One1111VpnService.ACTION_DISCONNECT
        }
        context.startService(intent)
    }

    fun selectServer(serverId: String, connectNow: Boolean = false) {
        viewModelScope.launch {
            prefsRepo.setSelectedServer(serverId)
            val isActiveOrRequested = connectNow ||
                VpnTunnelState.connectionState.value is VpnConnectionState.Connected
            if (isActiveOrRequested) {
                delay(80)
                requestConnect()
            }
        }
    }

    fun refreshServerLatencies() {
        if (_isScanning.value) return
        viewModelScope.launch {
            _isScanning.value = true
            _uiState.update { it.copy(isScanningServers = true) }
            val results = prober.probeAllServers()
            _probes.value = results
            _isScanning.value = false
            _uiState.update { it.copy(isScanningServers = false, serverProbes = results) }
        }
    }

    fun setGamingMode(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setGamingMode(enabled)
            if (enabled) {
                if (_probes.value.isEmpty()) {
                    val results = prober.probeAllServers()
                    _probes.value = results
                }
                if (_settings.value.selectedServerId == VpnCatalog.AUTO_SERVER_ID &&
                    VpnTunnelState.connectionState.value is VpnConnectionState.Connected
                ) {
                    delay(80)
                    requestConnect()
                }
            }
        }
    }

    fun runGamingStabilityTest() {
        if (_isBenchmarking.value) return
        viewModelScope.launch {
            _isBenchmarking.value = true
            _uiState.update { it.copy(isRunningBenchmark = true) }
            val target = VpnCatalog.selectBestServer(
                selectedServerId = _settings.value.selectedServerId,
                gamingMode = _settings.value.gamingModeEnabled,
                probes = _probes.value,
            )
            val report = prober.runStabilityBenchmark(target)
            _stabilityReport.value = report
            _isBenchmarking.value = false
            _uiState.update {
                it.copy(
                    isRunningBenchmark = false,
                    stabilityReport = report,
                )
            }
        }
    }

    fun setProtocol(protocol: VpnProtocol) {
        viewModelScope.launch {
            prefsRepo.setProtocol(protocol)
            if (VpnTunnelState.connectionState.value is VpnConnectionState.Connected) {
                delay(80)
                requestConnect()
            }
        }
    }

    fun setAutoReconnect(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setAutoReconnect(enabled)
            if (VpnTunnelState.connectionState.value is VpnConnectionState.Connected) {
                val context = getApplication<Application>()
                val intent = Intent(context, One1111VpnService::class.java).apply {
                    action = One1111VpnService.ACTION_UPDATE_FLAGS
                    putExtra(One1111VpnService.EXTRA_AUTO_RECONNECT, enabled)
                }
                context.startService(intent)
            }
        }
    }

    fun setDnsLeakProtection(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setDnsLeakProtection(enabled)
            if (VpnTunnelState.connectionState.value is VpnConnectionState.Connected) {
                delay(80)
                requestConnect()
            }
        }
    }

    fun setBatteryEfficientMode(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setBatteryEfficientMode(enabled)
        }
    }
}
