package com.example.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.ServerProbeResult
import com.example.data.VpnCatalog
import com.example.data.VpnServer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.math.abs
import kotlin.math.roundToInt

data class StabilityReport(
    val server: VpnServer,
    val samplesMs: List<Int?>,
    val averagePingMs: Int?,
    val minPingMs: Int?,
    val maxPingMs: Int?,
    val jitterMs: Int?,
    val packetLossPercent: Int,
    val stabilityScorePercent: Int,
    val timestampMs: Long = System.currentTimeMillis(),
)

class NetworkProber(private val context: Context) {

    fun isNetworkOnline(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    suspend fun probeAllServers(): Map<String, ServerProbeResult> = withContext(Dispatchers.IO) {
        if (!isNetworkOnline()) {
            val now = System.currentTimeMillis()
            return@withContext VpnCatalog.servers.associate { server ->
                server.id to ServerProbeResult(
                    serverId = server.id,
                    pingMs = null,
                    jitterMs = null,
                    packetLossPercent = 100,
                    isReachable = false,
                    isProbing = false,
                    lastCheckedMs = now,
                )
            }
        }

        coroutineScope {
            VpnCatalog.servers.map { server ->
                async {
                    server.id to probeServer(server, samples = 2)
                }
            }.awaitAll().toMap()
        }
    }

    suspend fun probeServer(server: VpnServer, samples: Int = 2): ServerProbeResult =
        withContext(Dispatchers.IO) {
            val measured = mutableListOf<Int>()
            var failures = 0

            repeat(samples) { index ->
                val rtt = measureTcpConnectRttMs(server.dnsIp, server.probePort)
                if (rtt != null) {
                    measured += rtt
                } else {
                    failures++
                }
                if (index < samples - 1) {
                    delay(80)
                }
            }

            val lossPercent = ((failures.toFloat() / samples.coerceAtLeast(1)) * 100f).roundToInt()
            val avgPing = if (measured.isNotEmpty()) measured.average().roundToInt() else null
            val jitter = computeJitterMs(measured)

            ServerProbeResult(
                serverId = server.id,
                pingMs = avgPing,
                jitterMs = jitter,
                packetLossPercent = lossPercent,
                isReachable = measured.isNotEmpty(),
                isProbing = false,
                lastCheckedMs = System.currentTimeMillis(),
            )
        }

    suspend fun runStabilityBenchmark(server: VpnServer, sampleCount: Int = 6): StabilityReport =
        withContext(Dispatchers.IO) {
            val samples = mutableListOf<Int?>()
            repeat(sampleCount) { index ->
                samples += measureTcpConnectRttMs(server.dnsIp, server.probePort)
                if (index < sampleCount - 1) {
                    delay(120)
                }
            }
            val successful = samples.filterNotNull()
            val avg = if (successful.isNotEmpty()) successful.average().roundToInt() else null
            val min = successful.minOrNull()
            val max = successful.maxOrNull()
            val jitter = computeJitterMs(successful)
            val loss = (((sampleCount - successful.size).toFloat() / sampleCount) * 100f).roundToInt()
            val score = computeStabilityScore(avg, jitter, loss)

            StabilityReport(
                server = server,
                samplesMs = samples,
                averagePingMs = avg,
                minPingMs = min,
                maxPingMs = max,
                jitterMs = jitter,
                packetLossPercent = loss,
                stabilityScorePercent = score,
            )
        }

    private fun measureTcpConnectRttMs(host: String, port: Int, timeoutMs: Int = 1800): Int? {
        val socket = Socket()
        return try {
            val startNs = System.nanoTime()
            socket.connect(InetSocketAddress(host, port), timeoutMs)
            val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).toInt()
            elapsedMs.coerceAtLeast(1)
        } catch (_: Exception) {
            null
        } finally {
            try {
                socket.close()
            } catch (_: Exception) {
            }
        }
    }

    internal fun computeJitterMs(samples: List<Int>): Int? {
        if (samples.size < 2) return if (samples.size == 1) 0 else null
        var diffSum = 0
        for (i in 1 until samples.size) {
            diffSum += abs(samples[i] - samples[i - 1])
        }
        return (diffSum.toFloat() / (samples.size - 1)).roundToInt()
    }

    internal fun computeStabilityScore(avgPing: Int?, jitter: Int?, lossPercent: Int): Int {
        if (avgPing == null) return 0
        val lossPenalty = lossPercent * 2
        val jitterPenalty = ((jitter ?: 0) * 1.4f).roundToInt()
        val pingPenalty = ((avgPing - 20).coerceAtLeast(0) / 8)
        return (100 - lossPenalty - jitterPenalty - pingPenalty).coerceIn(0, 100)
    }
}
