package com.example.vpn

/**
 * Pure-Kotlin IPv4/IPv6 + UDP packet codec for parsing DNS queries off the Android TUN
 * interface and building checksum-valid DNS response packets back to the OS network stack.
 */
object DnsPacketCodec {

    private const val PROTOCOL_UDP = 17
    private const val DNS_PORT = 53
    private const val IPV4_MIN_HEADER = 20
    private const val IPV6_HEADER = 40
    private const val UDP_HEADER = 8

    data class ParsedDnsPacket(
        val isIpv6: Boolean,
        val srcAddress: ByteArray,
        val dstAddress: ByteArray,
        val srcPort: Int,
        val dstPort: Int,
        val identification: Int,
        val dnsPayload: ByteArray,
    ) {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is ParsedDnsPacket) return false
            return isIpv6 == other.isIpv6 &&
                srcAddress.contentEquals(other.srcAddress) &&
                dstAddress.contentEquals(other.dstAddress) &&
                srcPort == other.srcPort &&
                dstPort == other.dstPort &&
                identification == other.identification &&
                dnsPayload.contentEquals(other.dnsPayload)
        }

        override fun hashCode(): Int {
            var result = isIpv6.hashCode()
            result = 31 * result + srcAddress.contentHashCode()
            result = 31 * result + dstAddress.contentHashCode()
            result = 31 * result + srcPort
            result = 31 * result + dstPort
            result = 31 * result + identification
            result = 31 * result + dnsPayload.contentHashCode()
            return result
        }
    }

    fun parse(packet: ByteArray, length: Int): ParsedDnsPacket? {
        if (length < 1 || length > packet.size) return null
        val version = (packet[0].toInt() ushr 4) and 0x0F
        return when (version) {
            4 -> parseIpv4Udp(packet, length)
            6 -> parseIpv6Udp(packet, length)
            else -> null
        }
    }

    private fun parseIpv4Udp(packet: ByteArray, length: Int): ParsedDnsPacket? {
        if (length < IPV4_MIN_HEADER + UDP_HEADER) return null
        val ihl = (packet[0].toInt() and 0x0F) * 4
        if (ihl < IPV4_MIN_HEADER || length < ihl + UDP_HEADER) return null
        val totalLen = readUint16(packet, 2).coerceAtMost(length)
        if (totalLen < ihl + UDP_HEADER) return null
        val protocol = packet[9].toInt() and 0xFF
        if (protocol != PROTOCOL_UDP) return null

        val dstPort = readUint16(packet, ihl + 2)
        if (dstPort != DNS_PORT) return null

        val srcPort = readUint16(packet, ihl)
        val udpLen = readUint16(packet, ihl + 4)
        val payloadStart = ihl + UDP_HEADER
        val payloadEnd = (ihl + udpLen).coerceAtMost(totalLen)
        if (payloadEnd <= payloadStart) return null

        val srcAddr = packet.copyOfRange(12, 16)
        val dstAddr = packet.copyOfRange(16, 20)
        val identification = readUint16(packet, 4)
        val dnsPayload = packet.copyOfRange(payloadStart, payloadEnd)

        return ParsedDnsPacket(
            isIpv6 = false,
            srcAddress = srcAddr,
            dstAddress = dstAddr,
            srcPort = srcPort,
            dstPort = dstPort,
            identification = identification,
            dnsPayload = dnsPayload,
        )
    }

    private fun parseIpv6Udp(packet: ByteArray, length: Int): ParsedDnsPacket? {
        if (length < IPV6_HEADER + UDP_HEADER) return null
        val nextHeader = packet[6].toInt() and 0xFF
        if (nextHeader != PROTOCOL_UDP) return null

        val payloadLen = readUint16(packet, 4)
        val totalLen = (IPV6_HEADER + payloadLen).coerceAtMost(length)
        if (totalLen < IPV6_HEADER + UDP_HEADER) return null

        val dstPort = readUint16(packet, IPV6_HEADER + 2)
        if (dstPort != DNS_PORT) return null

        val srcPort = readUint16(packet, IPV6_HEADER)
        val udpLen = readUint16(packet, IPV6_HEADER + 4)
        val payloadStart = IPV6_HEADER + UDP_HEADER
        val payloadEnd = (IPV6_HEADER + udpLen).coerceAtMost(totalLen)
        if (payloadEnd <= payloadStart) return null

        val srcAddr = packet.copyOfRange(8, 24)
        val dstAddr = packet.copyOfRange(24, 40)
        val dnsPayload = packet.copyOfRange(payloadStart, payloadEnd)

        return ParsedDnsPacket(
            isIpv6 = true,
            srcAddress = srcAddr,
            dstAddress = dstAddr,
            srcPort = srcPort,
            dstPort = dstPort,
            identification = 0,
            dnsPayload = dnsPayload,
        )
    }

    fun buildResponse(query: ParsedDnsPacket, dnsResponse: ByteArray): ByteArray {
        return if (query.isIpv6) {
            buildIpv6UdpResponse(query, dnsResponse)
        } else {
            buildIpv4UdpResponse(query, dnsResponse)
        }
    }

    private fun buildIpv4UdpResponse(query: ParsedDnsPacket, dnsResponse: ByteArray): ByteArray {
        val udpLen = UDP_HEADER + dnsResponse.size
        val totalLen = IPV4_MIN_HEADER + udpLen
        val out = ByteArray(totalLen)

        // IPv4 Header (20 bytes)
        out[0] = 0x45.toByte() // Version 4, IHL 5 (20 bytes)
        out[1] = 0x00
        writeUint16(out, 2, totalLen)
        writeUint16(out, 4, (query.identification + 1) and 0xFFFF)
        out[6] = 0x40.toByte() // Don't fragment
        out[7] = 0x00
        out[8] = 64.toByte() // TTL
        out[9] = PROTOCOL_UDP.toByte()
        // Checksum initially 0
        out[10] = 0
        out[11] = 0
        // Swap source & destination addresses
        System.arraycopy(query.dstAddress, 0, out, 12, 4)
        System.arraycopy(query.srcAddress, 0, out, 16, 4)

        val ipChecksum = onesComplementChecksum(out, 0, IPV4_MIN_HEADER)
        writeUint16(out, 10, ipChecksum)

        // UDP Header (8 bytes)
        writeUint16(out, IPV4_MIN_HEADER, query.dstPort) // Src port = 53
        writeUint16(out, IPV4_MIN_HEADER + 2, query.srcPort) // Dst port = client port
        writeUint16(out, IPV4_MIN_HEADER + 4, udpLen)
        writeUint16(out, IPV4_MIN_HEADER + 6, 0) // Checksum 0 before calc

        System.arraycopy(dnsResponse, 0, out, IPV4_MIN_HEADER + UDP_HEADER, dnsResponse.size)

        val udpChecksum = computeIpv4UdpChecksum(out, IPV4_MIN_HEADER, udpLen)
        writeUint16(out, IPV4_MIN_HEADER + 6, udpChecksum)
        return out
    }

    private fun buildIpv6UdpResponse(query: ParsedDnsPacket, dnsResponse: ByteArray): ByteArray {
        val udpLen = UDP_HEADER + dnsResponse.size
        val totalLen = IPV6_HEADER + udpLen
        val out = ByteArray(totalLen)

        // IPv6 Header (40 bytes)
        out[0] = 0x60.toByte()
        out[1] = 0x00
        out[2] = 0x00
        out[3] = 0x00
        writeUint16(out, 4, udpLen)
        out[6] = PROTOCOL_UDP.toByte()
        out[7] = 64.toByte() // Hop limit
        System.arraycopy(query.dstAddress, 0, out, 8, 16)
        System.arraycopy(query.srcAddress, 0, out, 24, 16)

        // UDP Header (8 bytes)
        writeUint16(out, IPV6_HEADER, query.dstPort)
        writeUint16(out, IPV6_HEADER + 2, query.srcPort)
        writeUint16(out, IPV6_HEADER + 4, udpLen)
        writeUint16(out, IPV6_HEADER + 6, 0)

        System.arraycopy(dnsResponse, 0, out, IPV6_HEADER + UDP_HEADER, dnsResponse.size)

        val udpChecksum = computeIpv6UdpChecksum(out, IPV6_HEADER, udpLen)
        writeUint16(out, IPV6_HEADER + 6, udpChecksum)
        return out
    }

    private fun computeIpv4UdpChecksum(packet: ByteArray, udpOffset: Int, udpLen: Int): Int {
        var sum = 0L
        // Src IP (bytes 12..15) and Dst IP (bytes 16..19)
        for (i in 12 until 20 step 2) {
            sum += readUint16(packet, i)
        }
        sum += PROTOCOL_UDP
        sum += udpLen
        sum += sum16BitWords(packet, udpOffset, udpLen)
        val folded = foldSum(sum)
        return if (folded == 0) 0xFFFF else folded
    }

    private fun computeIpv6UdpChecksum(packet: ByteArray, udpOffset: Int, udpLen: Int): Int {
        var sum = 0L
        // Src IP (8..23) and Dst IP (24..39)
        for (i in 8 until 40 step 2) {
            sum += readUint16(packet, i)
        }
        sum += (udpLen ushr 16) and 0xFFFF
        sum += udpLen and 0xFFFF
        sum += PROTOCOL_UDP
        sum += sum16BitWords(packet, udpOffset, udpLen)
        val folded = foldSum(sum)
        return if (folded == 0) 0xFFFF else folded
    }

    private fun onesComplementChecksum(data: ByteArray, offset: Int, length: Int): Int {
        val sum = sum16BitWords(data, offset, length)
        return foldSum(sum)
    }

    private fun sum16BitWords(data: ByteArray, offset: Int, length: Int): Long {
        var sum = 0L
        var i = 0
        while (i + 1 < length) {
            sum += readUint16(data, offset + i)
            i += 2
        }
        if (i < length) {
            sum += (data[offset + i].toInt() and 0xFF) shl 8
        }
        return sum
    }

    private fun foldSum(initialSum: Long): Int {
        var sum = initialSum
        while ((sum ushr 16) != 0L) {
            sum = (sum and 0xFFFFL) + (sum ushr 16)
        }
        return (sum.toInt() xor 0xFFFF) and 0xFFFF
    }

    private fun readUint16(data: ByteArray, offset: Int): Int {
        return ((data[offset].toInt() and 0xFF) shl 8) or (data[offset + 1].toInt() and 0xFF)
    }

    private fun writeUint16(data: ByteArray, offset: Int, value: Int) {
        data[offset] = ((value ushr 8) and 0xFF).toByte()
        data[offset + 1] = (value and 0xFF).toByte()
    }
}
