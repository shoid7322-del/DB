package com.example.ui

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AmberLatency
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMint
import com.example.ui.theme.SlateMuted
import java.util.Locale

object Formatters {

    fun formatDuration(totalSeconds: Long): String {
        val hrs = totalSeconds / 3600
        val mins = (totalSeconds % 3600) / 60
        val secs = totalSeconds % 60
        return String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
    }

    fun formatSpeedBps(bytesPerSec: Long): String {
        if (bytesPerSec <= 0L) return "0 KB/s"
        val kb = bytesPerSec / 1024.0
        val mb = kb / 1024.0
        return when {
            mb >= 1.0 -> String.format(Locale.US, "%.2f MB/s", mb)
            kb >= 1.0 -> String.format(Locale.US, "%.1f KB/s", kb)
            else -> "$bytesPerSec B/s"
        }
    }

    fun formatMbps(bytesPerSec: Long): String {
        val mbps = (bytesPerSec * 8.0) / 1_000_000.0
        return String.format(Locale.US, "%.1f Mbps", mbps)
    }

    fun formatBytesTotal(bytes: Long): String {
        if (bytes <= 0L) return "0 KB"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        return when {
            gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
            mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
            else -> String.format(Locale.US, "%.0f KB", kb)
        }
    }

    fun pingColor(pingMs: Int?, isReachable: Boolean): Color {
        if (!isReachable || pingMs == null) return CrimsonAlert
        return when {
            pingMs <= 50 -> NeonMint
            pingMs <= 95 -> NeonCyan
            pingMs <= 160 -> AmberLatency
            else -> CrimsonAlert
        }
    }

    fun stabilityColor(score: Int): Color {
        return when {
            score >= 85 -> NeonMint
            score >= 65 -> NeonCyan
            score >= 45 -> AmberLatency
            score > 0 -> CrimsonAlert
            else -> SlateMuted
        }
    }
}
