package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.VpnCatalog
import com.example.ui.Formatters
import com.example.ui.VpnUiState
import com.example.ui.components.CyberCard
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberSlate
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.IceWhite
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMint
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SlateMuted

@Composable
fun GamingScreen(
    state: VpnUiState,
    onToggleGamingMode: (Boolean) -> Unit,
    onRunStabilityTest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeNode = state.resolvedServer
    val probe = state.serverProbes[activeNode.id]
    val report = state.stabilityReport

    val displayedPing = report?.averagePingMs ?: probe?.pingMs
    val displayedJitter = report?.jitterMs ?: probe?.jitterMs
    val displayedLoss = report?.packetLossPercent ?: probe?.packetLossPercent ?: 0
    val displayedStability = report?.stabilityScorePercent ?: run {
        if (probe != null && probe.isReachable && probe.pingMs != null) {
            val jitterPenalty = ((probe.jitterMs ?: 0) * 1.4f).toInt()
            val pingPenalty = ((probe.pingMs - 20).coerceAtLeast(0) / 8)
            (100 - (probe.packetLossPercent * 2) - jitterPenalty - pingPenalty).coerceIn(0, 100)
        } else {
            0
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column {
                    Text(
                        text = "Gaming Optimization",
                        style = MaterialTheme.typography.headlineMedium,
                        color = IceWhite,
                    )
                    Text(
                        text = "Legitimate network-layer routing for minimal jitter & fast DNS resolution",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateMuted,
                    )
                }
            }

            // Gaming Mode Toggle Card
            item {
                CyberCard(
                    highlighted = state.settings.gamingModeEnabled,
                    modifier = Modifier.fillMaxWidth(),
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
                                color = if (state.settings.gamingModeEnabled) {
                                    NeonCyan.copy(alpha = 0.2f)
                                } else {
                                    ElectricBlue.copy(alpha = 0.14f)
                                },
                                modifier = Modifier.size(46.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.SportsEsports,
                                        contentDescription = null,
                                        tint = if (state.settings.gamingModeEnabled) NeonCyan else SlateMuted,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.gaming_mode_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = IceWhite,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.gaming_mode_subtitle),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SlateMuted,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = state.settings.gamingModeEnabled,
                            onCheckedChange = onToggleGamingMode,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianBlack,
                                checkedTrackColor = NeonCyan,
                                uncheckedThumbColor = SlateMuted,
                                uncheckedTrackColor = MidnightNavy,
                                uncheckedBorderColor = CyberBorder,
                            ),
                            modifier = Modifier.testTag("gaming_mode_switch"),
                        )
                    }
                }
            }

            // Network Ping & Connection Stability Card
            item {
                CyberCard(
                    highlighted = displayedStability >= 80,
                    modifier = Modifier.fillMaxWidth(),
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
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "CONNECTION STABILITY",
                                style = MaterialTheme.typography.labelLarge,
                                color = IceWhite,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Formatters.stabilityColor(displayedStability).copy(alpha = 0.16f),
                        ) {
                            Text(
                                text = if (!state.isDeviceOnline) {
                                    "OFFLINE"
                                } else if (displayedStability > 0) {
                                    "$displayedStability% STABLE"
                                } else {
                                    "UNTESTED"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (!state.isDeviceOnline) CrimsonAlert else Formatters.stabilityColor(displayedStability),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StatBadge(
                            label = "PING",
                            value = displayedPing?.let { "$it ms" } ?: "—",
                            color = Formatters.pingColor(displayedPing, displayedPing != null),
                            modifier = Modifier.weight(1f),
                        )
                        StatBadge(
                            label = "JITTER",
                            value = displayedJitter?.let { "±$it ms" } ?: "—",
                            color = NeonCyan,
                            modifier = Modifier.weight(1f),
                        )
                        StatBadge(
                            label = "LOSS",
                            value = "$displayedLoss%",
                            color = if (displayedLoss == 0) NeonMint else CrimsonAlert,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    if (report != null) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "6-Sample Probe on ${report.server.name} (${report.minPingMs ?: "-"}–${report.maxPingMs ?: "-"} ms)",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateMuted,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            val maxSample = (report.samplesMs.filterNotNull().maxOrNull() ?: 100).coerceAtLeast(40)
                            report.samplesMs.forEach { sample ->
                                val fraction = if (sample != null) {
                                    (sample.toFloat() / maxSample.toFloat()).coerceIn(0.2f, 1f)
                                } else {
                                    1f
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom,
                                ) {
                                    Text(
                                        text = sample?.let { "${it}" } ?: "X",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (sample != null) IceWhite else CrimsonAlert,
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height((26 * fraction).dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(
                                                if (sample != null) {
                                                    Formatters.pingColor(sample, true)
                                                } else {
                                                    CrimsonAlert
                                                },
                                            ),
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = onRunStabilityTest,
                        enabled = !state.isRunningBenchmark,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricBlue,
                            contentColor = IceWhite,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("run_stability_test_button"),
                    ) {
                        if (state.isRunningBenchmark) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = IceWhite,
                                strokeWidth = 2.dp,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Measuring 6 Live Samples…")
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Run Network Stability Test")
                        }
                    }
                }
            }

            // Active Gaming Route Summary
            item {
                val gamingNodesCount = VpnCatalog.servers.count { it.isGamingOptimized }
                CyberCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "LOW-LATENCY ROUTE STRATEGY",
                        style = MaterialTheme.typography.labelLarge,
                        color = NeonCyan,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "• Prioritizes $gamingNodesCount gaming-tuned Anycast & IXP-peered nodes.\n" +
                            "• Encrypts DNS via ${state.settings.protocol.shortTag} so game matchmakers resolve cleanly.\n" +
                            "• Uses split-DNS tunneling so real-time UDP game packets never suffer double encapsulation.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = IceWhite,
                    )
                }
            }

            // Fair-Play & Integrity Guarantee
            item {
                CyberCard(
                    modifier = Modifier.fillMaxWidth(),
                    highlighted = false,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = "Fair play guarantee",
                            tint = NeonMint,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.gaming_fairplay_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = NeonMint,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.gaming_fairplay_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun StatBadge(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CyberSlate,
        border = BorderStroke(1.dp, CyberBorder),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = SlateMuted,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = color,
            )
        }
    }
}
