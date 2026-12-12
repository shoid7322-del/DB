package com.example.network

import android.net.TrafficStats
import com.example.data.TrafficTelemetry
import com.example.vpn.TunnelCounters

class TrafficMonitor {

    private var lastRxBytes: Long? = null
    private var lastTxBytes: Long? = null
    private var lastSampleTimeMs: Long = 0L

    private var sessionStartRxBytes: Long? = null
    private var sessionStartTxBytes: Long? = null
    private var peakDownloadBps: Long = 0L

    private val downloadHistory = ArrayDeque<Float>(MAX_HISTORY)
    private val uploadHistory = ArrayDeque<Float>(MAX_HISTORY)

    fun resetSession() {
        val currentRx = safeTotalRxBytes()
        val currentTx = safeTotalTxBytes()
        sessionStartRxBytes = currentRx
        sessionStartTxBytes = currentTx
        lastRxBytes = currentRx
        lastTxBytes = currentTx
        lastSampleTimeMs = System.currentTimeMillis()
        peakDownloadBps = 0L
        downloadHistory.clear()
        uploadHistory.clear()
    }

    fun sample(isConnected: Boolean, counters: TunnelCounters): TrafficTelemetry {
        val now = System.currentTimeMillis()
        val currentRx = safeTotalRxBytes()
        val currentTx = safeTotalTxBytes()

        if (!isConnected) {
            lastRxBytes = currentRx
            lastTxBytes = currentTx
            lastSampleTimeMs = now
            sessionStartRxBytes = null
            sessionStartTxBytes = null
            peakDownloadBps = 0L
            downloadHistory.clear()
            uploadHistory.clear()
            return TrafficTelemetry()
        }

        if (sessionStartRxBytes == null && currentRx != null) {
            sessionStartRxBytes = currentRx
        }
        if (sessionStartTxBytes == null && currentTx != null) {
            sessionStartTxBytes = currentTx
        }

        val elapsedMs = (now - lastSampleTimeMs).coerceAtLeast(250L)
        val rxDelta = if (currentRx != null && lastRxBytes != null && lastSampleTimeMs > 0L) {
            (currentRx - lastRxBytes!!).coerceAtLeast(0L)
        } else {
            0L
        }
        val txDelta = if (currentTx != null && lastTxBytes != null && lastSampleTimeMs > 0L) {
            (currentTx - lastTxBytes!!).coerceAtLeast(0L)
        } else {
            0L
        }

        val dlBps = (rxDelta * 1000L) / elapsedMs
        val ulBps = (txDelta * 1000L) / elapsedMs
        if (dlBps > peakDownloadBps) {
            peakDownloadBps = dlBps
        }

        val dlKbps = dlBps / 1024f
        val ulKbps = ulBps / 1024f
        appendHistory(downloadHistory, dlKbps)
        appendHistory(uploadHistory, ulKbps)

        lastRxBytes = currentRx
        lastTxBytes = currentTx
        lastSampleTimeMs = now

        val totalDl = if (currentRx != null && sessionStartRxBytes != null) {
            (currentRx - sessionStartRxBytes!!).coerceAtLeast(counters.tunnelBytesRx)
        } else {
            counters.tunnelBytesRx
        }
        val totalUl = if (currentTx != null && sessionStartTxBytes != null) {
            (currentTx - sessionStartTxBytes!!).coerceAtLeast(counters.tunnelBytesTx)
        } else {
            counters.tunnelBytesTx
        }

        return TrafficTelemetry(
            downloadBytesPerSec = dlBps,
            uploadBytesPerSec = ulBps,
            totalDownloadBytes = totalDl,
            totalUploadBytes = totalUl,
            peakDownloadBytesPerSec = peakDownloadBps,
            dnsQueriesProtected = counters.dnsQueriesProtected,
            ipv6QueriesShielded = counters.ipv6QueriesShielded,
            downloadHistoryKbps = downloadHistory.toList(),
            uploadHistoryKbps = uploadHistory.toList(),
        )
    }

    private fun appendHistory(queue: ArrayDeque<Float>, value: Float) {
        if (queue.size >= MAX_HISTORY) {
            queue.removeFirst()
        }
        queue.addLast(value)
    }

    private fun safeTotalRxBytes(): Long? {
        val raw = TrafficStats.getTotalRxBytes()
        return if (raw == TrafficStats.UNSUPPORTED.toLong()) null else raw
    }

    private fun safeTotalTxBytes(): Long? {
        val raw = TrafficStats.getTotalTxBytes()
        return if (raw == TrafficStats.UNSUPPORTED.toLong()) null else raw
    }

    companion object {
        private const val MAX_HISTORY = 24
    }
}
