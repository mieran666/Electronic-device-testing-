package com.example.ui.theme

import android.os.Build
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun CyberBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "nebulaOrbs")
    val drift by infiniteTransition.animateFloat(
        initialValue = -18f,
        targetValue = 18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orbDrift"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orbPulse"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ObsidianBg, MidnightSurface, ObsidianBg)
                )
            )
    ) {
        val orbBlur = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.blur(95.dp)
        } else {
            Modifier
        }

        // Top-left floating luminous purple orb (GPU graphicsLayer only -> 60+ fps)
        Box(
            modifier = Modifier
                .size(310.dp)
                .graphicsLayer {
                    translationX = -110f + drift * 2.2f
                    translationY = -90f + drift
                    scaleX = pulse
                    scaleY = pulse
                }
                .then(orbBlur)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            CyberCyan.copy(alpha = 0.28f),
                            ElectricBlue.copy(alpha = 0.14f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )

        // Bottom-right floating orchid-violet orb
        Box(
            modifier = Modifier
                .size(320.dp)
                .align(Alignment.BottomEnd)
                .graphicsLayer {
                    translationX = 120f - drift * 1.8f
                    translationY = 110f - drift * 1.5f
                    scaleX = 2f - pulse
                    scaleY = 2f - pulse
                }
                .then(orbBlur)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            OrchidGlow.copy(alpha = 0.22f),
                            CyberCyanDim.copy(alpha = 0.14f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    borderColor: Color = GlassBorderCyan,
    containerBrush: Brush = Brush.linearGradient(
        colors = listOf(
            GlassSurfaceElevated.copy(alpha = 0.80f),
            GlassSurfaceDark.copy(alpha = 0.66f),
            ObsidianBg.copy(alpha = 0.72f),
        )
    ),
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val rimBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.34f),
            borderColor,
            borderColor.copy(alpha = 0.28f),
        )
    )
    Box(
        modifier = modifier
            .clip(shape)
            .background(containerBrush, shape)
            .drawBehind {
                // Subtle diagonal specular glass sheen across top-left corner
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.08f),
                            Color.Transparent,
                            CyberCyan.copy(alpha = 0.05f),
                        ),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height)
                    )
                )
            }
            .border(width = 1.dp, brush = rimBrush, shape = shape)
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

/**
 * True frosted glass-like icon badge with specular glass reflection, rim refraction, and subtle glow.
 */
@Composable
fun GlassIconBadge(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 22.dp,
    tint: Color = CyberCyan,
    accentColor: Color = CyberCyan,
    shape: Shape = RoundedCornerShape(14.dp),
) {
    val rimBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.55f),
            accentColor.copy(alpha = 0.65f),
            accentColor.copy(alpha = 0.18f),
        )
    )
    val glassFill = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.16f),
            accentColor.copy(alpha = 0.22f),
            MidnightSurface.copy(alpha = 0.72f),
        ),
        start = Offset.Zero,
        end = Offset(140f, 140f)
    )

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(glassFill, shape)
            .border(width = 1.dp, brush = rimBrush, shape = shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun GlassPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    highlighted: Boolean = false,
    enabled: Boolean = true,
    testTagName: String? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "pillScale"
    )

    val bgBrush = if (highlighted) {
        Brush.linearGradient(
            colors = listOf(
                OrchidGlow.copy(alpha = if (enabled) 0.95f else 0.45f),
                CyberCyan.copy(alpha = if (enabled) 0.95f else 0.45f),
                ElectricBlue.copy(alpha = if (enabled) 0.95f else 0.45f),
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.14f),
                GlassSurfaceElevated.copy(alpha = 0.82f),
                GlassSurfaceDark.copy(alpha = 0.78f),
            )
        )
    }

    val contentColor = if (highlighted) ObsidianBg else TextPrimary
    val borderBrush = if (highlighted) {
        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.7f), OrchidGlow, CyberCyan))
    } else {
        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.42f), GlassBorderCyan, ElectricBlue.copy(alpha = 0.35f)))
    }

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .minimumInteractiveComponentSize()
            .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
            .clip(RoundedCornerShape(50))
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = OrchidGlow),
                onClick = onClick
            ),
        shape = RoundedCornerShape(50),
        color = Color.Transparent,
        border = BorderStroke(1.dp, borderBrush),
    ) {
        Row(
            modifier = Modifier
                .background(bgBrush)
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                color = contentColor,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = TextPrimary,
    active: Boolean = false,
    testTagName: String? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "iconBtnScale"
    )

    val rimBrush = if (active) {
        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.65f), OrchidGlow, ElectricBlue))
    } else {
        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.42f), GlassBorderCyan, Color.Transparent))
    }

    val fillBrush = if (active) {
        Brush.linearGradient(
            listOf(OrchidGlow.copy(alpha = 0.34f), DeepCyanContainer.copy(alpha = 0.9f))
        )
    } else {
        Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.16f), GlassSurfaceElevated.copy(alpha = 0.72f))
        )
    }

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = OrchidGlow),
                onClick = onClick
            ),
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, rimBrush)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(fillBrush),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) OrchidGlow else tint,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
fun LaserScanOverlay(
    isScanning: Boolean,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "laserScan")
    val sweepProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isScanning) 950 else 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "laserSweep"
    )
    val bracketAlpha by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bracketPulse"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val boxWidth = size.width * 0.76f
        val boxHeight = size.height * 0.54f
        val left = (size.width - boxWidth) / 2f
        val top = (size.height - boxHeight) / 2f
        val right = left + boxWidth
        val bottom = top + boxHeight
        val cornerLen = 36.dp.toPx()
        val strokeW = if (isScanning) 3.5.dp.toPx() else 2.5.dp.toPx()
        val cornerColor = (if (isScanning) OrchidGlow else CyberCyan).copy(alpha = if (isScanning) 1f else bracketAlpha)

        // Subtle smoked violet reticle tint
        drawRect(
            color = CyberCyan.copy(alpha = if (isScanning) 0.11f else 0.04f),
            topLeft = Offset(left, top),
            size = androidx.compose.ui.geometry.Size(boxWidth, boxHeight)
        )

        // Top-Left corner
        drawLine(cornerColor, Offset(left, top), Offset(left + cornerLen, top), strokeW, StrokeCap.Round)
        drawLine(cornerColor, Offset(left, top), Offset(left, top + cornerLen), strokeW, StrokeCap.Round)
        // Top-Right corner
        drawLine(cornerColor, Offset(right - cornerLen, top), Offset(right, top), strokeW, StrokeCap.Round)
        drawLine(cornerColor, Offset(right, top), Offset(right, top + cornerLen), strokeW, StrokeCap.Round)
        // Bottom-Left corner
        drawLine(cornerColor, Offset(left, bottom - cornerLen), Offset(left, bottom), strokeW, StrokeCap.Round)
        drawLine(cornerColor, Offset(left, bottom), Offset(left + cornerLen, bottom), strokeW, StrokeCap.Round)
        // Bottom-Right corner
        drawLine(cornerColor, Offset(right - cornerLen, bottom), Offset(right, bottom), strokeW, StrokeCap.Round)
        drawLine(cornerColor, Offset(right, bottom - cornerLen), Offset(right, bottom), strokeW, StrokeCap.Round)

        // Laser plasma glow trail + crisp beam
        val laserY = top + (boxHeight * sweepProgress)
        val trailHalfH = if (isScanning) 26.dp.toPx() else 14.dp.toPx()
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    OrchidGlow.copy(alpha = if (isScanning) 0.28f else 0.12f),
                    Color.Transparent
                ),
                startY = (laserY - trailHalfH).coerceAtLeast(top),
                endY = (laserY + trailHalfH).coerceAtMost(bottom)
            ),
            topLeft = Offset(left + 4f, (laserY - trailHalfH).coerceAtLeast(top)),
            size = androidx.compose.ui.geometry.Size(
                boxWidth - 8f,
                ((laserY + trailHalfH).coerceAtMost(bottom) - (laserY - trailHalfH).coerceAtLeast(top)).coerceAtLeast(1f)
            )
        )

        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    CyberCyan.copy(alpha = 0.45f),
                    OrchidGlow,
                    Color.White.copy(alpha = 0.9f),
                    OrchidGlow,
                    CyberCyan.copy(alpha = 0.45f),
                    Color.Transparent
                ),
                startX = left,
                endX = right
            ),
            start = Offset(left + 8f, laserY),
            end = Offset(right - 8f, laserY),
            strokeWidth = if (isScanning) 4.dp.toPx() else 2.2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun VoiceEqualizerBars(
    active: Boolean,
    rmsLevel: Float,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "voiceWave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 780, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )

    Row(
        modifier = modifier.height(28.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until 7) {
            val dynamicFactor = if (active) {
                val wave = kotlin.math.abs(kotlin.math.sin(phase + i * 0.72f))
                val boost = (rmsLevel / 12f).coerceIn(0.22f, 1f)
                (0.26f + wave * 0.74f * boost).coerceIn(0.2f, 1f)
            } else {
                0.2f
            }
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height((26 * dynamicFactor).dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (active) {
                            Brush.verticalGradient(listOf(OrchidGlow, CyberCyan))
                        } else {
                            Brush.verticalGradient(listOf(TextMuted, TextMuted))
                        }
                    )
            )
        }
    }
}
