package com.example.data

object VpnCatalog {
    const val AUTO_SERVER_ID = "auto"

    val servers: List<VpnServer> = listOf(
        VpnServer(
            id = "cf-core",
            name = "1111 Edge Core",
            city = "Global Anycast",
            region = ServerRegion.GAMING,
            countryCode = "ANY",
            flagEmoji = "⚡",
            dnsIp = "1.1.1.1",
            dohUrl = "https://cloudflare-dns.com/dns-query",
            dohHost = "cloudflare-dns.com",
            probePort = 443,
            isGamingOptimized = true,
            securityNote = "Ultra-low latency 1.1.1.1 Anycast backbone",
        ),
        VpnServer(
            id = "cf-turbo",
            name = "1001 Turbo Route",
            city = "Secondary Anycast",
            region = ServerRegion.GAMING,
            countryCode = "ANY",
            flagEmoji = "🎮",
            dnsIp = "1.0.0.1",
            dohUrl = "https://1.0.0.1/dns-query",
            dohHost = "1.0.0.1",
            probePort = 443,
            isGamingOptimized = true,
            securityNote = "Redundant low-jitter gaming edge PoP",
        ),
        VpnServer(
            id = "sg-hub",
            name = "Singapore Gaming Hub",
            city = "Singapore",
            region = ServerRegion.ASIA_PACIFIC,
            countryCode = "SG",
            flagEmoji = "🇸🇬",
            dnsIp = "8.8.4.4",
            dohUrl = "https://dns.google/dns-query",
            dohHost = "dns.google",
            probePort = 443,
            isGamingOptimized = true,
            securityNote = "Low-latency APAC edge route",
        ),
        VpnServer(
            id = "us-west",
            name = "US West Edge",
            city = "San Jose, US",
            region = ServerRegion.AMERICAS,
            countryCode = "US",
            flagEmoji = "🇺🇸",
            dnsIp = "8.8.8.8",
            dohUrl = "https://dns.google/dns-query",
            dohHost = "dns.google",
            probePort = 443,
            isGamingOptimized = true,
            securityNote = "High-throughput North America Anycast",
        ),
        VpnServer(
            id = "de-frankfurt",
            name = "Frankfurt Gaming PoP",
            city = "Frankfurt, DE",
            region = ServerRegion.EUROPE,
            countryCode = "DE",
            flagEmoji = "🇩🇪",
            dnsIp = "9.9.9.11",
            dohUrl = "https://dns11.quad9.net/dns-query",
            dohHost = "dns11.quad9.net",
            probePort = 443,
            isGamingOptimized = true,
            securityNote = "European IXP-peered ECS-enabled edge",
        ),
        VpnServer(
            id = "ch-zurich",
            name = "Zurich Privacy Vault",
            city = "Zurich, CH",
            region = ServerRegion.EUROPE,
            countryCode = "CH",
            flagEmoji = "🇨🇭",
            dnsIp = "9.9.9.9",
            dohUrl = "https://dns.quad9.net/dns-query",
            dohHost = "dns.quad9.net",
            probePort = 443,
            isGamingOptimized = false,
            securityNote = "Swiss privacy jurisdiction + threat blocking",
        ),
        VpnServer(
            id = "cf-shield",
            name = "1111 Malware Shield",
            city = "Security Anycast",
            region = ServerRegion.SECURITY,
            countryCode = "SEC",
            flagEmoji = "🛡️",
            dnsIp = "1.1.1.2",
            dohUrl = "https://security.cloudflare-dns.com/dns-query",
            dohHost = "security.cloudflare-dns.com",
            probePort = 443,
            isGamingOptimized = false,
            securityNote = "Blocks phishing & malicious hostnames",
        ),
        VpnServer(
            id = "nl-amsterdam",
            name = "Amsterdam AdGuard",
            city = "Amsterdam, NL",
            region = ServerRegion.SECURITY,
            countryCode = "NL",
            flagEmoji = "🇳🇱",
            dnsIp = "94.140.14.14",
            dohUrl = "https://dns.adguard-dns.com/dns-query",
            dohHost = "dns.adguard-dns.com",
            probePort = 443,
            isGamingOptimized = false,
            securityNote = "Tracker & telemetry domain filtering",
        ),
        VpnServer(
            id = "us-ashburn",
            name = "Ashburn Backbone",
            city = "Virginia, US",
            region = ServerRegion.AMERICAS,
            countryCode = "US",
            flagEmoji = "🇺🇸",
            dnsIp = "208.67.222.222",
            dohUrl = "https://doh.opendns.com/dns-query",
            dohHost = "doh.opendns.com",
            probePort = 443,
            isGamingOptimized = false,
            securityNote = "US East tier-1 transit resolver",
        ),
    )

    fun findById(id: String): VpnServer? = servers.firstOrNull { it.id == id }

    fun selectBestServer(
        selectedServerId: String,
        gamingMode: Boolean,
        probes: Map<String, ServerProbeResult>,
    ): VpnServer {
        if (selectedServerId != AUTO_SERVER_ID) {
            val explicit = findById(selectedServerId)
            if (explicit != null) return explicit
        }
        val candidates = if (gamingMode) {
            servers.filter { it.isGamingOptimized }.ifEmpty { servers }
        } else {
            servers
        }
        val bestReachable = candidates
            .mapNotNull { server ->
                val probe = probes[server.id]
                if (probe != null && probe.isReachable && probe.pingMs != null) {
                    server to (probe.pingMs + (probe.jitterMs ?: 0))
                } else {
                    null
                }
            }
            .minByOrNull { it.second }
            ?.first

        return bestReachable ?: candidates.first()
    }
}
