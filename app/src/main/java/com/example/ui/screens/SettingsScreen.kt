package com.example.ui.screens

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SettingsEthernet
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.VpnProtocol
import com.example.ui.VpnUiState
import com.example.ui.components.CyberCard
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.IceWhite
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMint
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SlateMuted

@Composable
fun SettingsScreen(
    state: VpnUiState,
    onSelectProtocol: (VpnProtocol) -> Unit,
    onToggleAutoReconnect: (Boolean) -> Unit,
    onToggleDnsLeakProtection: (Boolean) -> Unit,
    onToggleBatteryMode: (Boolean) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            },
        )
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasNotificationPermission = granted
        if (!granted) {
            onShowMessage("Notification permission denied. Tunnel status will remain visible inside the app.")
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
                        text = "Settings & Help",
                        style = MaterialTheme.typography.headlineMedium,
                        color = IceWhite,
                    )
                    Text(
                        text = "Protocol security, leak protection, battery efficiency & diagnostics",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateMuted,
                    )
                }
            }

            // Tunnel Protocol Selection
            item {
                CyberCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.SettingsEthernet,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "VPN TUNNEL PROTOCOL",
                            style = MaterialTheme.typography.labelLarge,
                            color = NeonCyan,
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    VpnProtocol.entries.forEachIndexed { idx, protocol ->
                        val selected = state.settings.protocol == protocol
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectProtocol(protocol) }
                                .padding(vertical = 8.dp)
                                .testTag("protocol_${protocol.name}"),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(
                                imageVector = if (selected) {
                                    Icons.Rounded.RadioButtonChecked
                                } else {
                                    Icons.Rounded.RadioButtonUnchecked
                                },
                                contentDescription = protocol.title,
                                tint = if (selected) NeonCyan else SlateMuted,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = protocol.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (selected) IceWhite else SlateMuted,
                                )
                                Text(
                                    text = protocol.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SlateMuted,
                                )
                            }
                        }
                        if (idx == 0) {
                            HorizontalDivider(color = CyberBorder.copy(alpha = 0.5f))
                        }
                    }
                }
            }

            // Protection & Battery Toggles
            item {
                CyberCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "PROTECTION & POWER",
                        style = MaterialTheme.typography.labelLarge,
                        color = NeonCyan,
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    SettingToggleRow(
                        icon = Icons.Rounded.Sync,
                        title = "Automatic Reconnection",
                        subtitle = "Restores VPN tunnel automatically after Wi-Fi/5G handoffs.",
                        checked = state.settings.autoReconnect,
                        onCheckedChange = onToggleAutoReconnect,
                        testTag = "auto_reconnect_switch",
                    )
                    HorizontalDivider(color = CyberBorder.copy(alpha = 0.45f))

                    SettingToggleRow(
                        icon = Icons.Rounded.Security,
                        title = "DNS Leak Protection (IPv4 + IPv6)",
                        subtitle = "Captures both IPv4 & IPv6 DNS queries inside the VpnService tunnel.",
                        checked = state.settings.dnsLeakProtection,
                        onCheckedChange = onToggleDnsLeakProtection,
                        testTag = "dns_leak_switch",
                    )
                    HorizontalDivider(color = CyberBorder.copy(alpha = 0.45f))

                    SettingToggleRow(
                        icon = Icons.Rounded.BatteryChargingFull,
                        title = "Battery-Efficient Background Mode",
                        subtitle = "Uses blocking I/O wakeups and throttles telemetry polling when idle.",
                        checked = state.settings.batteryEfficientMode,
                        onCheckedChange = onToggleBatteryMode,
                        testTag = "battery_saver_switch",
                    )
                }
            }

            // Android System VPN & Notification Controls
            item {
                CyberCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "SYSTEM INTEGRATION",
                        style = MaterialTheme.typography.labelLarge,
                        color = NeonCyan,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Enable Always-On VPN or Block Connections Without VPN directly in Android system settings.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateMuted,
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = {
                            try {
                                context.startActivity(Intent(Settings.ACTION_VPN_SETTINGS))
                            } catch (_: ActivityNotFoundException) {
                                onShowMessage("VPN settings screen is not available on this device.")
                            }
                        },
                        border = BorderStroke(1.dp, NeonCyan),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("open_vpn_settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open Android VPN Settings", color = NeonCyan)
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                        val isIgnoringBattery = pm?.isIgnoringBatteryOptimizations(context.packageName) == true
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                try {
                                    context.startActivity(
                                        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
                                    )
                                } catch (_: ActivityNotFoundException) {
                                    onShowMessage("Battery optimization settings unavailable on this device.")
                                }
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isIgnoringBattery) NeonMint else CyberBorder,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("battery_optimization_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BatteryChargingFull,
                                contentDescription = null,
                                tint = if (isIgnoringBattery) NeonMint else SlateMuted,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isIgnoringBattery) {
                                    "Background Unrestrict Active"
                                } else {
                                    "Allow Unrestricted Background"
                                },
                                color = if (isIgnoringBattery) NeonMint else IceWhite,
                            )
                        }
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricBlue,
                                contentColor = IceWhite,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("grant_notifications_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Enable Tunnel Status Notification")
                        }
                    }
                }
            }

            // Privacy Pledge
            item {
                CyberCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.PrivacyTip,
                            contentDescription = null,
                            tint = NeonMint,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ZERO-DATA PRIVACY GUARANTEE",
                            style = MaterialTheme.typography.labelLarge,
                            color = NeonMint,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "1111 VPN collects no personal data, requires no account login, and stores only your local tunnel preferences on-device via Jetpack DataStore.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateMuted,
                    )
                }
            }

            // Help & FAQ
            item {
                CyberCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "HELP & FAQ",
                            style = MaterialTheme.typography.labelLarge,
                            color = NeonCyan,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    FaqItem(
                        question = "How does 1111 VPN protect my connection?",
                        answer = "It establishes a genuine Android VpnService TUN interface that captures IPv4 and IPv6 DNS queries and resolves them over TLS 1.3 DNS-over-HTTPS (or protected UDP sockets) to your chosen resolver—preventing ISP DNS hijacking and leaks.",
                    )
                    HorizontalDivider(color = CyberBorder.copy(alpha = 0.4f))
                    FaqItem(
                        question = "Why is Gaming Mode safe for Free Fire & ranked play?",
                        answer = "Gaming Mode only optimizes DNS server selection based on measured TCP latency and keeps game UDP traffic on direct native routes. It never injects code, alters memory, or modifies any game files.",
                    )
                    HorizontalDivider(color = CyberBorder.copy(alpha = 0.4f))
                    FaqItem(
                        question = "How do I build a release APK?",
                        answer = "Run `./gradlew assembleDebug` for a debug APK or `./gradlew assembleRelease` with your signing keystore configured. See BUILD_INSTRUCTIONS.md in the project root for full CLI steps.",
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) NeonCyan else SlateMuted,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = IceWhite,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateMuted,
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBlack,
                checkedTrackColor = NeonCyan,
                uncheckedThumbColor = SlateMuted,
                uncheckedTrackColor = MidnightNavy,
                uncheckedBorderColor = CyberBorder,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
private fun FaqItem(
    question: String,
    answer: String,
) {
    var expanded by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
            .padding(vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = question,
                style = MaterialTheme.typography.titleMedium,
                color = IceWhite,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "Collapse" else "Expand",
                tint = SlateMuted,
            )
        }
        AnimatedVisibility(visible = expanded) {
            Text(
                text = answer,
                style = MaterialTheme.typography.bodyMedium,
                color = SlateMuted,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}
