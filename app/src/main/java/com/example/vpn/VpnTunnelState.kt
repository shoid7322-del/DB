package com.example.vpn

import com.example.data.VpnConnectionState
import com.example.data.VpnProtocol
import com.example.data.VpnServer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicLong

data class TunnelCounters(
    val dnsQueriesProtected: Long = 0L,
    val ipv6QueriesShielded: Long = 0L,
    val tunnelBytesRx: Long = 0L,
    val tunnelBytesTx: Long = 0L,
)

object VpnTunnelState {
    private val _connectionState = MutableStateFlow<VpnConnectionState>(VpnConnectionState.Disconnected)
    val connectionState: StateFlow<VpnConnectionState> = _connectionState.asStateFlow()

    private val _counters = MutableStateFlow(TunnelCounters())
    val counters: StateFlow<TunnelCounters> = _counters.asStateFlow()

    private val dnsQueriesAtomic = AtomicLong(0L)
    private val ipv6QueriesAtomic = AtomicLong(0L)
    private val rxBytesAtomic = AtomicLong(0L)
    private val txBytesAtomic = AtomicLong(0L)

    fun setConnecting(server: VpnServer) {
        _connectionState.value = VpnConnectionState.Connecting(server)
    }

    fun setConnected(
        server: VpnServer,
        protocol: VpnProtocol,
        dnsLeakProtection: Boolean,
        gamingMode: Boolean,
        connectedSinceEpochMs: Long = System.currentTimeMillis(),
    ) {
        _connectionState.value = VpnConnectionState.Connected(
            server = server,
            connectedSinceEpochMs = connectedSinceEpochMs,
            protocol = protocol,
            dnsLeakProtection = dnsLeakProtection,
            gamingMode = gamingMode,
        )
    }

    fun setReconnecting(server: VpnServer, attempt: Int) {
        _connectionState.value = VpnConnectionState.Reconnecting(server, attempt)
    }

    fun setDisconnected() {
        _connectionState.value = VpnConnectionState.Disconnected
        dnsQueriesAtomic.set(0L)
        ipv6QueriesAtomic.set(0L)
        rxBytesAtomic.set(0L)
        txBytesAtomic.set(0L)
        _counters.value = TunnelCounters()
    }

    fun setError(message: String) {
        _connectionState.value = VpnConnectionState.Error(message)
    }

    fun recordDnsPacket(isIpv6: Boolean, bytesIn: Int, bytesOut: Int) {
        val queries = dnsQueriesAtomic.incrementAndGet()
        val ipv6 = if (isIpv6) ipv6QueriesAtomic.incrementAndGet() else ipv6QueriesAtomic.get()
        val tx = txBytesAtomic.addAndGet(bytesIn.toLong())
        val rx = rxBytesAtomic.addAndGet(bytesOut.toLong())
        _counters.update {
            TunnelCounters(
                dnsQueriesProtected = queries,
                ipv6QueriesShielded = ipv6,
                tunnelBytesRx = rx,
                tunnelBytesTx = tx,
            )
        }
    }
}
