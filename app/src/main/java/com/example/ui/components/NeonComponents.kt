package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.VpnConnectionState
import com.example.ui.theme.AmberLatency
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberSlate
import com.example.ui.theme.CyberSurfaceElevated
import com.example.ui.theme.DeepCyberBlue
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.IceWhite
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMint
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SlateMuted

@Composable
fun CyberBackground(
    isConnected: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val glowAlpha by animateFloatAsState(
        targetValue = if (isConnected) 0.24f else 0.11f,
        animationSpec = tween(600),
        label = "bgGlow",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Subtle atmospheric neon radial bloom
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ElectricBlue.copy(alpha = glowAlpha),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.22f),
                    radius = size.maxDimension * 0.55f,
                ),
                radius = size.maxDimension * 0.55f,
                center = Offset(size.width * 0.5f, size.height * 0.22f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        NeonCyan.copy(alpha = glowAlpha * 0.65f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.85f),
                    radius = size.maxDimension * 0.4f,
                ),
                radius = size.maxDimension * 0.4f,
                center = Offset(size.width * 0.85f, size.height * 0.85f),
            )
        }
        content()
    }
}

@Composable
fun One1111BrandHeader(
    gamingModeEnabled: Boolean,
    onGamingQuickToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(listOf(NeonCyan, ElectricBlue)),
                        shape = RoundedCornerShape(12.dp),
                    ),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_vpn_logo),
                    contentDescription = "1111 VPN Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "1111",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                        ),
                        color = NeonCyan,
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "VPN",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                        ),
                        color = IceWhite,
                    )
                }
                Text(
                    text = stringResource(R.string.brand_tagline),
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateMuted,
                )
            }
        }

        Surface(
            onClick = onGamingQuickToggle,
            shape = RoundedCornerShape(50),
            color = if (gamingModeEnabled) ElectricBlue.copy(alpha = 0.22f) else CyberSlate,
            border = BorderStroke(
                width = 1.dp,
                color = if (gamingModeEnabled) NeonCyan else CyberBorder,
            ),
            modifier = Modifier
                .testTag("header_gaming_pill")
                .height(38.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (gamingModeEnabled) NeonMint else SlateMuted),
                )
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = if (gamingModeEnabled) "GAMING ON" else "GAMING",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (gamingModeEnabled) NeonCyan else SlateMuted,
                )
            }
        }
    }
}

@Composable
fun NeonPowerOrb(
    connectionState: VpnConnectionState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isConnected = connectionState is VpnConnectionState.Connected
    val isTransitioning = connectionState is VpnConnectionState.Connecting ||
        connectionState is VpnConnectionState.Reconnecting
    val isError = connectionState is VpnConnectionState.Error

    val primaryAccent by animateColorAsState(
        targetValue = when {
            isConnected -> NeonCyan
            isTransitioning -> AmberLatency
            isError -> CrimsonAlert
            else -> ElectricBlue
        },
        animationSpec = tween(450),
        label = "orbAccent",
    )

    val coreScale by animateFloatAsState(
        targetValue = if (isConnected) 1.03f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "orbScale",
    )

    val infiniteTransition = rememberInfiniteTransition(label = "orbPulse")
    val pulseRadius by infiniteTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulseRadius",
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 0.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulseAlpha",
    )
    val sweepAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "sweepAngle",
    )

    val actionLabel = when {
        isConnected -> stringResource(R.string.action_disconnect)
        isTransitioning -> stringResource(R.string.action_cancel)
        else -> stringResource(R.string.action_connect)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(216.dp)
                .scale(coreScale)
                .clip(CircleShape)
                .testTag("connect_button")
                .semantics {
                    contentDescription = actionLabel
                }
                .clickable(role = Role.Button, onClick = onClick),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxR = size.minDimension / 2f

                // Outer radar pulse when connected or connecting
                if (isConnected || isTransitioning) {
                    drawCircle(
                        color = primaryAccent.copy(alpha = pulseAlpha),
                        radius = maxR * pulseRadius,
                        center = center,
                        style = Stroke(width = 3.dp.toPx()),
                    )
                }

                // Soft ambient neon halo
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryAccent.copy(alpha = if (isConnected) 0.34f else 0.14f),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = maxR * 0.95f,
                    ),
                    radius = maxR * 0.95f,
                    center = center,
                )

                // Outer metallic track ring
                drawCircle(
                    color = CyberBorder.copy(alpha = 0.8f),
                    radius = maxR * 0.78f,
                    center = center,
                    style = Stroke(width = 6.dp.toPx()),
                )

                // Active / connecting arc
                if (isTransitioning) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(Color.Transparent, primaryAccent, NeonCyan),
                        ),
                        startAngle = sweepAngle,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(center.x - maxR * 0.78f, center.y - maxR * 0.78f),
                        size = androidx.compose.ui.geometry.Size(maxR * 1.56f, maxR * 1.56f),
                        style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round),
                    )
                } else if (isConnected) {
                    drawCircle(
                        brush = Brush.linearGradient(listOf(NeonCyan, ElectricBlue, NeonMint)),
                        radius = maxR * 0.78f,
                        center = center,
                        style = Stroke(width = 5.dp.toPx()),
                    )
                }

                // Inner obsidian button disc
                drawCircle(
                    brush = Brush.verticalGradient(
                        colors = if (isConnected) {
                            listOf(Color(0xFF0E294B), Color(0xFF071326))
                        } else {
                            listOf(CyberSurfaceElevated, MidnightNavy)
                        },
                    ),
                    radius = maxR * 0.67f,
                    center = center,
                )

                drawCircle(
                    color = primaryAccent.copy(alpha = if (isConnected) 0.75f else 0.35f),
                    radius = maxR * 0.67f,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx()),
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Rounded.PowerSettingsNew,
                    contentDescription = null,
                    tint = if (isConnected) NeonCyan else IceWhite,
                    modifier = Modifier.size(54.dp),
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isConnected) "ACTIVE" else if (isTransitioning) "SYNCING" else "CONNECT",
                    style = MaterialTheme.typography.labelLarge.copy(
                        letterSpacing = 1.8.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = if (isConnected) NeonCyan else IceWhite,
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = actionLabel,
            style = MaterialTheme.typography.labelSmall,
            color = SlateMuted,
        )
    }
}

@Composable
fun CyberCard(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val borderBrush = if (highlighted) {
        Brush.linearGradient(listOf(NeonCyan.copy(alpha = 0.75f), ElectricBlue.copy(alpha = 0.65f)))
    } else {
        Brush.linearGradient(listOf(CyberBorder, CyberBorder.copy(alpha = 0.5f)))
    }

    val shape = RoundedCornerShape(18.dp)
    val baseModifier = modifier
        .clip(shape)
        .background(
            brush = Brush.verticalGradient(
                colors = listOf(
                    CyberSlate.copy(alpha = 0.92f),
                    MidnightNavy.copy(alpha = 0.96f),
                ),
            ),
        )
        .border(width = 1.dp, brush = borderBrush, shape = shape)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)

    Column(
        modifier = baseModifier.padding(16.dp),
        content = content,
    )
}

@Composable
fun LiveThroughputChart(
    downloadKbps: List<Float>,
    uploadKbps: List<Float>,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        if (downloadKbps.size < 2 && uploadKbps.size < 2) return@Canvas

        val maxVal = (downloadKbps + uploadKbps).maxOrNull()?.coerceAtLeast(10f) ?: 10f

        // Subtle horizontal grid lines
        for (step in 1..3) {
            val y = size.height * (step / 4f)
            drawLine(
                color = CyberBorder.copy(alpha = 0.45f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx(),
            )
        }

        fun drawSeries(values: List<Float>, strokeColor: Color, fillTopColor: Color) {
            if (values.size < 2) return
            val stepX = size.width / (values.size - 1).coerceAtLeast(1)
            val linePath = Path()
            val fillPath = Path()

            values.forEachIndexed { idx, value ->
                val x = idx * stepX
                val normalized = (value / maxVal).coerceIn(0f, 1f)
                val y = size.height - (normalized * (size.height * 0.84f)) - (size.height * 0.08f)
                if (idx == 0) {
                    linePath.moveTo(x, y)
                    fillPath.moveTo(x, size.height)
                    fillPath.lineTo(x, y)
                } else {
                    linePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
            }
            fillPath.lineTo(size.width, size.height)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(fillTopColor.copy(alpha = 0.28f), Color.Transparent),
                ),
            )
            drawPath(
                path = linePath,
                color = strokeColor,
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round),
            )
        }

        drawSeries(uploadKbps, ElectricBlue, DeepCyberBlue)
        drawSeries(downloadKbps, NeonCyan, NeonCyan)
    }
}
