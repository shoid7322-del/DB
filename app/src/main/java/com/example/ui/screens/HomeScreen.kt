package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.VpnCatalog
import com.example.data.VpnConnectionState
import com.example.ui.Formatters
import com.example.ui.VpnUiState
import com.example.ui.components.CyberCard
import com.example.ui.components.LiveThroughputChart
import com.example.ui.components.NeonPowerOrb
import com.example.ui.components.One1111BrandHeader
import com.example.ui.theme.AmberLatency
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberSlate
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.IceWhite
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMint
import com.example.ui.theme.SlateMuted

@Composable
fun HomeScreen(
    state: VpnUiState,
    onToggleConnection: () -> Unit,
    onNavigateToServers: () -> Unit,
    onNavigateToGaming: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    val conn = state.connectionState
    val isConnected = conn is VpnConnectionState.Connected
    val activeServer = when (conn) {
        is VpnConnectionState.Connected -> conn.server
        is VpnConnectionState.Connecting -> conn.server
        is VpnConnectionState.Reconnecting -> conn.server
        else -> state.resolvedServer
    }
    val probe = state.serverProbes[activeServer.id]

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            One1111BrandHeader(
                gamingModeEnabled = state.settings.gamingModeEnabled,
                onGamingQuickToggle = onNavigateToGaming,
            )

            Spacer(modifier = Modifier.height(18.dp))

            ConnectionStatusPill(connectionState = conn, isOnline = state.isDeviceOnline)

            Spacer(modifier = Modifier.height(14.dp))

            NeonPowerOrb(
                connectionState = conn,
                onClick = onToggleConnection,
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Connection Timer & Protocol Sub-badge
            Text(
                text = Formatters.formatDuration(state.sessionDurationSeconds),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = MaterialTheme.typography.labelMedium.fontFamily,
                    letterSpacing = 2.sp,
                ),
                color = if (isConnected) NeonCyan else SlateMuted,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = if (isConnected) NeonMint else SlateMuted,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${state.settings.protocol.shortTag} · ${
                        if (state.settings.dnsLeakProtection) "DNS Leak Shield ON" else "Standard DNS"
                    }",
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateMuted,
                )
            }

            // Honest Error Alert Banner
            AnimatedVisibility(
                visible = conn is VpnConnectionState.Error,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                val errMsg = (conn as? VpnConnectionState.Error)?.message.orEmpty()
                CyberCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp),
                    highlighted = false,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = "Connection error",
                            tint = CrimsonAlert,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = errMsg,
                            style = MaterialTheme.typography.bodyMedium,
                            color = IceWhite,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Selected / Active Server Quick Card
            CyberCard(
                highlighted = isConnected,
                onClick = onNavigateToServers,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("server_selector_card"),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ElectricBlue.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, CyberBorder),
                            modifier = Modifier.size(46.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = activeServer.flagEmoji,
                                    fontSize = 22.sp,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (state.settings.selectedServerId == VpnCatalog.AUTO_SERVER_ID) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = NeonCyan.copy(alpha = 0.18f),
                                    ) {
                                        Text(
                                            text = "AUTO",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = NeonCyan,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                Text(
                                    text = activeServer.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = IceWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${activeServer.city} · ${activeServer.dnsIp}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SlateMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val pingText = when {
                            !state.isDeviceOnline -> "OFFLINE"
                            probe == null -> "…"
                            probe.isReachable && probe.pingMs != null -> "${probe.pingMs} ms"
                            else -> "N/A"
                        }
                        val pingColor = if (!state.isDeviceOnline) {
                            CrimsonAlert
                        } else if (probe == null) {
                            SlateMuted
                        } else {
                            Formatters.pingColor(probe.pingMs, probe.isReachable)
                        }
                        Text(
                            text = pingText,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = pingColor,
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Choose server location",
                            tint = SlateMuted,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Speed & Telemetry Cards (Row 1: Download & Upload)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TelemetryMetricCard(
                    title = stringResource(R.string.label_download),
                    value = Formatters.formatSpeedBps(state.telemetry.downloadBytesPerSec),
                    subtitle = "${Formatters.formatMbps(state.telemetry.downloadBytesPerSec)} · Total ${
                        Formatters.formatBytesTotal(state.telemetry.totalDownloadBytes)
                    }",
                    icon = Icons.Rounded.ArrowDownward,
                    accentColor = NeonCyan,
                    modifier = Modifier.weight(1f),
                )
                TelemetryMetricCard(
                    title = stringResource(R.string.label_upload),
                    value = Formatters.formatSpeedBps(state.telemetry.uploadBytesPerSec),
                    subtitle = "${Formatters.formatMbps(state.telemetry.uploadBytesPerSec)} · Total ${
                        Formatters.formatBytesTotal(state.telemetry.totalUploadBytes)
                    }",
                    icon = Icons.Rounded.ArrowUpward,
                    accentColor = ElectricBlue,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Row 2: Ping / Stability & DNS Queries Protected
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val pingLabel = when {
                    !state.isDeviceOnline -> "Offline"
                    probe?.isReachable == true && probe.pingMs != null -> "${probe.pingMs} ms"
                    else -> "Measuring"
                }
                val jitterText = probe?.jitterMs?.let { "Jitter ${it} ms · Loss ${probe.packetLossPercent}%" }
                    ?: "Real TCP/TLS RTT"

                TelemetryMetricCard(
                    title = stringResource(R.string.label_ping),
                    value = pingLabel,
                    subtitle = jitterText,
                    icon = Icons.Rounded.Speed,
                    accentColor = if (probe?.isReachable == true) {
                        Formatters.pingColor(probe.pingMs, true)
                    } else {
                        SlateMuted
                    },
                    modifier = Modifier.weight(1f),
                )
                TelemetryMetricCard(
                    title = stringResource(R.string.label_queries_protected),
                    value = "${state.telemetry.dnsQueriesProtected}",
                    subtitle = if (state.settings.dnsLeakProtection) {
                        "${state.telemetry.ipv6QueriesShielded} IPv6 shielded"
                    } else {
                        "IPv4 tunnel active"
                    },
                    icon = Icons.Rounded.Dns,
                    accentColor = NeonMint,
                    modifier = Modifier.weight(1f),
                )
            }

            // Live Throughput Chart when connected
            AnimatedVisibility(
                visible = isConnected,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                CyberCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    highlighted = true,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.NetworkCheck,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "LIVE THROUGHPUT",
                                style = MaterialTheme.typography.labelLarge,
                                color = IceWhite,
                            )
                        }
                        Text(
                            text = "Peak ${Formatters.formatSpeedBps(state.telemetry.peakDownloadBytesPerSec)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan,
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    if (state.telemetry.downloadHistoryKbps.size >= 2) {
                        LiveThroughputChart(
                            downloadKbps = state.telemetry.downloadHistoryKbps,
                            uploadKbps = state.telemetry.uploadHistoryKbps,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(84.dp),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Sampling live interface throughput…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SlateMuted,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ConnectionStatusPill(
    connectionState: VpnConnectionState,
    isOnline: Boolean,
) {
    val (label, dotColor, icon) = when (connectionState) {
        is VpnConnectionState.Connected -> Triple(
            stringResource(R.string.status_connected),
            NeonMint,
            Icons.Rounded.Shield,
        )
        is VpnConnectionState.Connecting -> Triple(
            stringResource(R.string.status_connecting),
            AmberLatency,
            Icons.Rounded.Bolt,
        )
        is VpnConnectionState.Reconnecting -> Triple(
            "${stringResource(R.string.status_reconnecting)} (${connectionState.attempt})",
            AmberLatency,
            Icons.Rounded.Bolt,
        )
        is VpnConnectionState.Error -> Triple(
            stringResource(R.string.status_error),
            CrimsonAlert,
            Icons.Rounded.ErrorOutline,
        )
        VpnConnectionState.Disconnected -> Triple(
            if (isOnline) stringResource(R.string.status_disconnected) else "NO INTERNET CONNECTION",
            if (isOnline) SlateMuted else CrimsonAlert,
            Icons.Rounded.Shield,
        )
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = CyberSlate,
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = dotColor,
                modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = dotColor,
            )
        }
    }
}

@Composable
private fun TelemetryMetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    CyberCard(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = SlateMuted,
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(17.dp),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = MaterialTheme.typography.labelMedium.fontFamily,
                fontWeight = FontWeight.Bold,
            ),
            color = IceWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = SlateMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
