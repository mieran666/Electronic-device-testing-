package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.DeviceCategory
import com.example.data.model.DeviceSpec
import com.example.ui.strings.AppStrings
import com.example.ui.theme.AmberCaution
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepCyanContainer
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.EmeraldWinContainer
import com.example.ui.theme.GlassBorderCyan
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GlassIconBadge
import com.example.ui.theme.GlassPillButton
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OrchidGlow
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeviceSpecsScreen(
    strings: AppStrings,
    device: DeviceSpec?,
    onOpenScanner: () -> Unit,
    onCompareDevice: (DeviceSpec) -> Unit,
    onAskAi: (DeviceSpec) -> Unit,
    modifier: Modifier = Modifier,
) {
    CyberBackground(modifier = modifier) {
        if (device == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                GlassCard(
                    modifier = Modifier.widthIn(max = 480.dp),
                    contentPadding = PaddingValues(28.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        GlassIconBadge(
                            icon = Icons.Default.QrCodeScanner,
                            contentDescription = null,
                            size = 72.dp,
                            iconSize = 34.dp,
                            tint = OrchidGlow,
                            accentColor = CyberCyan,
                            shape = CircleShape
                        )
                        Text(
                            text = strings.noDeviceSelectedTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = strings.noDeviceSelectedSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                        GlassPillButton(
                            text = strings.goToScanner,
                            icon = Icons.Default.QrCodeScanner,
                            highlighted = true,
                            onClick = onOpenScanner,
                            testTagName = "empty_specs_go_scanner_button"
                        )
                    }
                }
            }
            return@CyberBackground
        }

        var revealed by remember(device.id) { mutableStateOf(false) }
        LaunchedEffect(device.id) {
            revealed = true
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedVisibility(
                visible = revealed,
                enter = fadeIn() + slideInVertically(
                    initialOffsetY = { it / 12 },
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Hero Card
                    GlassCard(
                        borderColor = OrchidGlow.copy(alpha = 0.6f),
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!device.imagePath.isNullOrBlank()) {
                                AsyncImage(
                                    model = File(device.imagePath),
                                    contentDescription = device.modelName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(86.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                )
                            } else {
                                GlassIconBadge(
                                    icon = when (device.category) {
                                        DeviceCategory.LAPTOP -> Icons.Default.Laptop
                                        DeviceCategory.DESKTOP_PC -> Icons.Default.Memory
                                        else -> Icons.Default.Smartphone
                                    },
                                    contentDescription = null,
                                    size = 86.dp,
                                    iconSize = 40.dp,
                                    tint = OrchidGlow,
                                    accentColor = CyberCyan,
                                    shape = RoundedCornerShape(20.dp)
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    BadgePill(
                                        text = strings.categoryLabel(device.category),
                                        bg = DeepCyanContainer,
                                        fg = CyberCyan
                                    )
                                    BadgePill(
                                        text = device.confidence,
                                        bg = EmeraldWinContainer,
                                        fg = EmeraldWin
                                    )
                                }
                                Text(
                                    text = "${device.brand} ${device.modelName}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPrimary
                                )
                                Text(
                                    text = device.estimatedPrice,
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = AmberCaution
                                )
                            }
                        }

                        if (device.summary.isNotBlank()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = device.summary,
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextSecondary
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GlassPillButton(
                                text = strings.compareThisDevice,
                                icon = Icons.Default.CompareArrows,
                                highlighted = true,
                                onClick = { onCompareDevice(device) },
                                modifier = Modifier.weight(1f),
                                testTagName = "specs_compare_button"
                            )
                            GlassPillButton(
                                text = strings.askAiAboutDevice,
                                icon = Icons.Default.AutoAwesome,
                                onClick = { onAskAi(device) },
                                modifier = Modifier.weight(1f),
                                testTagName = "specs_ask_ai_button"
                            )
                        }
                    }

                    Text(
                        text = strings.specsSectionTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    val specRows = listOf(
                        Triple(strings.cpuLabel, device.cpu, Icons.Default.DeveloperBoard),
                        Triple(strings.gpuLabel, device.gpu, Icons.Default.Speed),
                        Triple(strings.ramLabel, device.ram, Icons.Default.Memory),
                        Triple(strings.storageLabel, device.storage, Icons.Default.SdStorage),
                        Triple(strings.displayLabel, device.display, Icons.Default.Smartphone),
                        Triple(strings.batteryLabel, device.battery, Icons.Default.BatteryChargingFull),
                        Triple(strings.releaseDateLabel, device.releaseDate, Icons.Default.CalendarMonth),
                        Triple(strings.estimatedPriceLabel, device.estimatedPrice, Icons.Default.AutoAwesome),
                    )

                    specRows.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { (label, value, icon) ->
                                SpecMetricCard(
                                    label = label,
                                    value = value,
                                    icon = icon,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    if (device.pros.isNotEmpty()) {
                        GlassCard(
                            borderColor = EmeraldWin.copy(alpha = 0.45f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                GlassIconBadge(
                                    icon = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    size = 34.dp,
                                    iconSize = 18.dp,
                                    tint = EmeraldWin,
                                    accentColor = EmeraldWin,
                                    shape = CircleShape
                                )
                                Text(
                                    text = strings.prosLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = EmeraldWin
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            device.pros.forEach { pro ->
                                Text(
                                    text = "• $pro",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary,
                                    modifier = Modifier.padding(vertical = 2.dp)
                                )
                            }
                        }
                    }

                    if (device.cons.isNotEmpty()) {
                        GlassCard(
                            borderColor = AmberCaution.copy(alpha = 0.45f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                GlassIconBadge(
                                    icon = Icons.Default.WarningAmber,
                                    contentDescription = null,
                                    size = 34.dp,
                                    iconSize = 18.dp,
                                    tint = AmberCaution,
                                    accentColor = AmberCaution,
                                    shape = CircleShape
                                )
                                Text(
                                    text = strings.consLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = AmberCaution
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            device.cons.forEach { con ->
                                Text(
                                    text = "• $con",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary,
                                    modifier = Modifier.padding(vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun SpecMetricCard(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    GlassCard(
        modifier = modifier,
        cornerRadius = 18.dp,
        borderColor = GlassBorderCyan,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlassIconBadge(
                icon = icon,
                contentDescription = null,
                size = 32.dp,
                iconSize = 16.dp,
                tint = OrchidGlow,
                accentColor = CyberCyan,
                shape = RoundedCornerShape(10.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = TextPrimary
        )
    }
}

@Composable
private fun BadgePill(
    text: String,
    bg: Color,
    fg: Color,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.45f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
