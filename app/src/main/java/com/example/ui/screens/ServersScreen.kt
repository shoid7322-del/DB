package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ServerProbeResult
import com.example.data.ServerRegion
import com.example.data.VpnCatalog
import com.example.data.VpnServer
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
import com.example.ui.theme.SlateMuted

@Composable
fun ServersScreen(
    state: VpnUiState,
    onSelectServer: (String) -> Unit,
    onRefreshLatencies: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedRegion by remember { mutableStateOf(ServerRegion.ALL) }

    val filteredServers = remember(searchQuery, selectedRegion, state.serverProbes) {
        VpnCatalog.servers
            .filter { server ->
                val matchesRegion = when (selectedRegion) {
                    ServerRegion.ALL -> true
                    ServerRegion.GAMING -> server.isGamingOptimized
                    else -> server.region == selectedRegion
                }
                val matchesQuery = searchQuery.isBlank() ||
                    server.name.contains(searchQuery, ignoreCase = true) ||
                    server.city.contains(searchQuery, ignoreCase = true) ||
                    server.dnsIp.contains(searchQuery, ignoreCase = true)
                matchesRegion && matchesQuery
            }
            .sortedBy { server ->
                val probe = state.serverProbes[server.id]
                if (probe != null && probe.isReachable && probe.pingMs != null) {
                    probe.pingMs
                } else {
                    Int.MAX_VALUE
                }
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Tunnel Nodes",
                            style = MaterialTheme.typography.headlineMedium,
                            color = IceWhite,
                        )
                        Text(
                            text = "Real-time TCP/TLS latency across global Anycast edges",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SlateMuted,
                        )
                    }
                    IconButton(
                        onClick = onRefreshLatencies,
                        enabled = !state.isScanningServers,
                        modifier = Modifier.testTag("scan_latencies_button"),
                    ) {
                        if (state.isScanningServers) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = NeonCyan,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Scan server latencies",
                                tint = NeonCyan,
                            )
                        }
                    }
                }
            }

            item {
                val isAutoSelected = state.settings.selectedServerId == VpnCatalog.AUTO_SERVER_ID
                val autoProbe = state.serverProbes[state.resolvedServer.id]
                CyberCard(
                    highlighted = isAutoSelected,
                    onClick = { onSelectServer(VpnCatalog.AUTO_SERVER_ID) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auto_fastest_card"),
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
                                color = NeonCyan.copy(alpha = 0.18f),
                                modifier = Modifier.size(44.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = NeonCyan,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Auto Fastest Selection",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = IceWhite,
                                )
                                Text(
                                    text = "Currently routing to ${state.resolvedServer.name}" +
                                        (autoProbe?.pingMs?.let { " (${it} ms)" } ?: ""),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NeonCyan,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (isAutoSelected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Selected",
                                tint = NeonMint,
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text("Search city, node, or resolver IP", color = SlateMuted)
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = SlateMuted,
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = CyberBorder,
                        focusedContainerColor = MidnightNavy,
                        unfocusedContainerColor = MidnightNavy,
                        focusedTextColor = IceWhite,
                        unfocusedTextColor = IceWhite,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("server_search_input"),
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ServerRegion.entries) { region ->
                        val selected = region == selectedRegion
                        FilterChip(
                            selected = selected,
                            onClick = { selectedRegion = region },
                            label = {
                                Text(
                                    text = region.label,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = CyberSlate,
                                labelColor = SlateMuted,
                                selectedContainerColor = ElectricBlue.copy(alpha = 0.25f),
                                selectedLabelColor = NeonCyan,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = CyberBorder,
                                selectedBorderColor = NeonCyan,
                            ),
                        )
                    }
                }
            }

            if (filteredServers.isEmpty()) {
                item {
                    CyberCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "No matching tunnel nodes",
                                style = MaterialTheme.typography.titleMedium,
                                color = IceWhite,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Clear your search filter or tap Refresh to re-scan nodes.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SlateMuted,
                            )
                        }
                    }
                }
            } else {
                items(filteredServers, key = { it.id }) { server ->
                    ServerListItem(
                        server = server,
                        probe = state.serverProbes[server.id],
                        isSelected = state.settings.selectedServerId == server.id,
                        isDeviceOnline = state.isDeviceOnline,
                        onClick = { onSelectServer(server.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ServerListItem(
    server: VpnServer,
    probe: ServerProbeResult?,
    isSelected: Boolean,
    isDeviceOnline: Boolean,
    onClick: () -> Unit,
) {
    CyberCard(
        highlighted = isSelected,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("server_item_${server.id}"),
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
                    color = ElectricBlue.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, CyberBorder),
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(text = server.flagEmoji, fontSize = 21.sp)
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = server.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = IceWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (server.isGamingOptimized) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Rounded.SportsEsports,
                                contentDescription = "Gaming optimized",
                                tint = NeonCyan,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    Text(
                        text = "${server.city} · ${server.dnsIp}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateMuted,
                    )
                    Text(
                        text = server.securityNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(horizontalAlignment = Alignment.End) {
                val pingText = when {
                    !isDeviceOnline -> "Offline"
                    probe == null -> "Probing"
                    probe.isReachable && probe.pingMs != null -> "${probe.pingMs} ms"
                    else -> "Timeout"
                }
                val pingColor = when {
                    !isDeviceOnline -> CrimsonAlert
                    probe == null -> SlateMuted
                    else -> Formatters.pingColor(probe.pingMs, probe.isReachable)
                }
                Text(
                    text = pingText,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = pingColor,
                )
                probe?.jitterMs?.let { jitter ->
                    Text(
                        text = "±${jitter} ms",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateMuted,
                    )
                }
                if (isSelected) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Selected server",
                        tint = NeonMint,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
