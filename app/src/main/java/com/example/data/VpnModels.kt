package com.example.data

enum class ServerRegion(val label: String) {
    ALL("All"),
    GAMING("Gaming"),
    AMERICAS("Americas"),
    EUROPE("Europe"),
    ASIA_PACIFIC("Asia-Pacific"),
    SECURITY("Security"),
}

enum class VpnProtocol(
    val title: String,
    val shortTag: String,
    val description: String,
) {
    DOH_ENCRYPTED_TUNNEL(
        title = "1111 Encrypted DoH Tunnel",
        shortTag = "DoH · TLS 1.3",
        description = "Routes all device DNS queries through an encrypted RFC 8484 HTTPS tunnel via Android VpnService with zero-overhead split-routing for gaming traffic.",
    ),
    UDP_PROTECTED_TUNNEL(
        title = "1111 Low-Latency UDP Tunnel",
        shortTag = "UDP · Protected",
        description = "Uses Android VpnService protected UDP sockets for minimal DNS lookup overhead on latency-sensitive networks.",
    ),
}

data class VpnServer(
    val id: String,
    val name: String,
    val city: String,
    val region: ServerRegion,
    val countryCode: String,
    val flagEmoji: String,
    val dnsIp: String,
    val dohUrl: String,
    val dohHost: String,
    val probePort: Int = 443,
    val isGamingOptimized: Boolean = false,
    val securityNote: String = "No-logs Anycast resolver",
)

data class ServerProbeResult(
    val serverId: String,
    val pingMs: Int? = null,
    val jitterMs: Int? = null,
    val packetLossPercent: Int = 0,
    val isReachable: Boolean = false,
    val isProbing: Boolean = false,
    val lastCheckedMs: Long = 0L,
)

sealed interface VpnConnectionState {
    data object Disconnected : VpnConnectionState
    data class Connecting(val server: VpnServer) : VpnConnectionState
    data class Connected(
        val server: VpnServer,
        val connectedSinceEpochMs: Long,
        val protocol: VpnProtocol,
        val dnsLeakProtection: Boolean,
        val gamingMode: Boolean,
    ) : VpnConnectionState

    data class Reconnecting(val server: VpnServer, val attempt: Int) : VpnConnectionState
    data class Error(val message: String) : VpnConnectionState
}

data class TrafficTelemetry(
    val downloadBytesPerSec: Long = 0L,
    val uploadBytesPerSec: Long = 0L,
    val totalDownloadBytes: Long = 0L,
    val totalUploadBytes: Long = 0L,
    val peakDownloadBytesPerSec: Long = 0L,
    val dnsQueriesProtected: Long = 0L,
    val ipv6QueriesShielded: Long = 0L,
    val downloadHistoryKbps: List<Float> = emptyList(),
    val uploadHistoryKbps: List<Float> = emptyList(),
)

data class UserSettings(
    val selectedServerId: String = VpnCatalog.AUTO_SERVER_ID,
    val protocol: VpnProtocol = VpnProtocol.DOH_ENCRYPTED_TUNNEL,
    val autoReconnect: Boolean = true,
    val dnsLeakProtection: Boolean = true,
    val gamingModeEnabled: Boolean = false,
    val batteryEfficientMode: Boolean = true,
)
