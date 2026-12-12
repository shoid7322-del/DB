package com.example

import com.example.data.ServerProbeResult
import com.example.data.VpnCatalog
import com.example.vpn.DnsPacketCodec
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DnsPacketCodecTest {

    @Test
    fun parseAndBuildIpv4DnsPacket_roundTripSucceeds() {
        val dnsQuery = byteArrayOf(
            0x12, 0x34, 0x01, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
            0x03, 'w'.code.toByte(), 'w'.code.toByte(), 'w'.code.toByte(), 0x00,
            0x00, 0x01, 0x00, 0x01,
        )
        val udpLen = 8 + dnsQuery.size
        val totalLen = 20 + udpLen
        val packet = ByteArray(totalLen)

        // IPv4 header
        packet[0] = 0x45.toByte()
        packet[2] = ((totalLen ushr 8) and 0xFF).toByte()
        packet[3] = (totalLen and 0xFF).toByte()
        packet[8] = 64
        packet[9] = 17 // UDP
        // Src: 10.11.11.2, Dst: 10.11.11.1
        packet[12] = 10; packet[13] = 11; packet[14] = 11; packet[15] = 2
        packet[16] = 10; packet[17] = 11; packet[18] = 11; packet[19] = 1

        // UDP header: srcPort=42000, dstPort=53
        packet[20] = ((42000 ushr 8) and 0xFF).toByte()
        packet[21] = (42000 and 0xFF).toByte()
        packet[22] = 0
        packet[23] = 53
        packet[24] = ((udpLen ushr 8) and 0xFF).toByte()
        packet[25] = (udpLen and 0xFF).toByte()

        System.arraycopy(dnsQuery, 0, packet, 28, dnsQuery.size)

        val parsed = DnsPacketCodec.parse(packet, totalLen)
        assertNotNull(parsed)
        parsed!!
        assertFalse(parsed.isIpv6)
        assertEquals(42000, parsed.srcPort)
        assertEquals(53, parsed.dstPort)
        assertArrayEquals(dnsQuery, parsed.dnsPayload)

        val fakeResponse = dnsQuery.copyOf().apply {
            this[2] = 0x81.toByte()
            this[3] = 0x80.toByte()
        }
        val responsePacket = DnsPacketCodec.buildResponse(parsed, fakeResponse)
        assertEquals(20 + 8 + fakeResponse.size, responsePacket.size)
        // Verify src and dst IP swapped back (src=10.11.11.1, dst=10.11.11.2)
        assertEquals(10.toByte(), responsePacket[12])
        assertEquals(1.toByte(), responsePacket[15])
        assertEquals(10.toByte(), responsePacket[16])
        assertEquals(2.toByte(), responsePacket[19])
        // Verify srcPort=53 and dstPort=42000
        assertEquals(53, ((responsePacket[20].toInt() and 0xFF) shl 8) or (responsePacket[21].toInt() and 0xFF))
        assertEquals(42000, ((responsePacket[22].toInt() and 0xFF) shl 8) or (responsePacket[23].toInt() and 0xFF))
    }

    @Test
    fun parseNonDnsUdpPort_returnsNull() {
        val packet = ByteArray(40)
        packet[0] = 0x45.toByte()
        packet[2] = 0
        packet[3] = 40
        packet[9] = 17 // UDP
        packet[22] = 0x01
        packet[23] = 0xBB.toByte() // Port 443, not 53
        assertNull(DnsPacketCodec.parse(packet, 40))
    }

    @Test
    fun selectBestServer_prefersLowestPingGamingNodeWhenGamingModeOn() {
        val probes = mapOf(
            "cf-core" to ServerProbeResult("cf-core", pingMs = 45, jitterMs = 5, isReachable = true),
            "cf-turbo" to ServerProbeResult("cf-turbo", pingMs = 19, jitterMs = 2, isReachable = true),
            "ch-zurich" to ServerProbeResult("ch-zurich", pingMs = 10, jitterMs = 1, isReachable = true),
        )
        val chosen = VpnCatalog.selectBestServer(
            selectedServerId = VpnCatalog.AUTO_SERVER_ID,
            gamingMode = true,
            probes = probes,
        )
        assertEquals("cf-turbo", chosen.id)
        assertTrue(chosen.isGamingOptimized)
    }
}
