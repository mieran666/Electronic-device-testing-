package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ComparisonRow
import com.example.data.model.DeviceSpec
import com.example.data.model.WinnerSide
import com.example.ui.strings.AppStrings
import com.example.ui.theme.CoralError
import com.example.ui.theme.CoralErrorContainer
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepCyanContainer
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.EmeraldWinContainer
import com.example.ui.theme.GlassBorderCyan
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GlassIconBadge
import com.example.ui.theme.GlassPillButton
import com.example.ui.theme.GlassSurfaceDark
import com.example.ui.theme.OrchidGlow
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.CompareUiState

@Composable
fun ComparisonScreen(
    strings: AppStrings,
    primaryDevice: DeviceSpec?,
    secondaryDevice: DeviceSpec?,
    recentDevices: List<DeviceSpec>,
    compareState: CompareUiState,
    onSelectPrimary: (DeviceSpec) -> Unit,
    onSelectSecondary: (DeviceSpec) -> Unit,
    onCompareWithTypedModel: (String) -> Unit,
    onRunSelectedComparison: () -> Unit,
    onOpenScanner: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var opponentInput by remember { mutableStateOf("") }

    CyberBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassIconBadge(
                        icon = Icons.Default.CompareArrows,
                        contentDescription = null,
                        size = 40.dp,
                        iconSize = 20.dp,
                        tint = OrchidGlow,
                        accentColor = CyberCyan,
                        shape = RoundedCornerShape(12.dp)
                    )
                    Text(
                        text = strings.compareTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                }

                // Device A & Device B Selector Cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DeviceSlotCard(
                        label = strings.deviceALabel,
                        device = primaryDevice,
                        placeholder = strings.chooseDevicePlaceholder,
                        accentColor = OrchidGlow,
                        modifier = Modifier.weight(1f)
                    )
                    DeviceSlotCard(
                        label = strings.deviceBLabel,
                        device = secondaryDevice,
                        placeholder = strings.chooseDevicePlaceholder,
                        accentColor = EmeraldWin,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (recentDevices.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(recentDevices, key = { it.id }) { item ->
                            val isPrimary = primaryDevice?.id == item.id
                            val isSecondary = secondaryDevice?.id == item.id
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        if (primaryDevice == null) {
                                            onSelectPrimary(item)
                                        } else if (item.id != primaryDevice.id) {
                                            onSelectSecondary(item)
                                        }
                                    },
                                shape = RoundedCornerShape(14.dp),
                                color = when {
                                    isPrimary -> DeepCyanContainer
                                    isSecondary -> EmeraldWinContainer
                                    else -> GlassSurfaceDark
                                },
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        isPrimary -> OrchidGlow
                                        isSecondary -> EmeraldWin
                                        else -> GlassBorderSubtle
                                    }
                                )
                            ) {
                                Text(
                                    text = "${item.brand} ${item.modelName}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }

                if (primaryDevice == null) {
                    GlassCard {
                        Text(
                            text = strings.noDeviceSelectedSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        GlassPillButton(
                            text = strings.goToScanner,
                            highlighted = true,
                            onClick = onOpenScanner
                        )
                    }
                } else {
                    GlassCard {
                        OutlinedTextField(
                            value = opponentInput,
                            onValueChange = { opponentInput = it },
                            placeholder = {
                                Text(strings.enterOpponentPlaceholder, color = TextSecondary)
                            },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CyberCyan,
                                unfocusedBorderColor = GlassBorderCyan,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                cursorColor = CyberCyan
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("compare_opponent_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        GlassPillButton(
                            text = strings.runComparison,
                            icon = Icons.Default.CompareArrows,
                            highlighted = true,
                            enabled = compareState !is CompareUiState.Loading &&
                                (opponentInput.isNotBlank() || secondaryDevice != null),
                            onClick = {
                                if (opponentInput.isNotBlank()) {
                                    onCompareWithTypedModel(opponentInput)
                                } else {
                                    onRunSelectedComparison()
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            testTagName = "run_comparison_button"
                        )
                    }
                }

                AnimatedVisibility(
                    visible = compareState is CompareUiState.Loading,
                    enter = fadeIn()
                ) {
                    GlassCard(borderColor = OrchidGlow) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                color = OrchidGlow,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(26.dp)
                            )
                            Text(
                                text = strings.comparingDevices,
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextPrimary
                            )
                        }
                    }
                }

                if (compareState is CompareUiState.Error) {
                    GlassCard(
                        borderColor = CoralError,
                        containerBrush = Brush.linearGradient(
                            listOf(CoralErrorContainer, GlassSurfaceDark)
                        )
                    ) {
                        Text(
                            text = compareState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                    }
                }

                AnimatedVisibility(
                    visible = compareState is CompareUiState.Success,
                    enter = fadeIn() + slideInVertically(
                        initialOffsetY = { it / 10 },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                ) {
                    val result = (compareState as? CompareUiState.Success)?.result
                    if (result != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            GlassCard(borderColor = EmeraldWin.copy(alpha = 0.6f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    GlassIconBadge(
                                        icon = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        size = 34.dp,
                                        iconSize = 18.dp,
                                        tint = EmeraldWin,
                                        accentColor = EmeraldWin,
                                        shape = CircleShape
                                    )
                                    Text(
                                        text = strings.verdictTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = EmeraldWin
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = result.verdict,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = TextPrimary
                                )
                            }

                            GlassCard(contentPadding = PaddingValues(0.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(DeepCyanContainer.copy(alpha = 0.78f))
                                        .padding(horizontal = 14.dp, vertical = 12.dp)
                                ) {
                                    Text(
                                        text = result.primaryDevice.modelName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = OrchidGlow,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "VS",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextSecondary,
                                        modifier = Modifier.padding(horizontal = 8.dp)
                                    )
                                    Text(
                                        text = result.secondaryDevice.modelName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = EmeraldWin,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                result.rows.forEachIndexed { idx, row ->
                                    ComparisonRowItem(row = row)
                                    if (idx < result.rows.lastIndex) {
                                        HorizontalDivider(color = GlassBorderSubtle)
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun DeviceSlotCard(
    label: String,
    device: DeviceSpec?,
    placeholder: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    GlassCard(
        modifier = modifier,
        borderColor = accentColor.copy(alpha = 0.55f),
        contentPadding = PaddingValues(12.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = accentColor
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = device?.let { "${it.brand} ${it.modelName}" } ?: placeholder,
            style = MaterialTheme.typography.titleSmall,
            color = if (device != null) TextPrimary else TextSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ComparisonRowItem(row: ComparisonRow) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = row.metricLabel,
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ComparisonCell(
                value = row.primaryValue,
                isWinner = row.winner == WinnerSide.PRIMARY,
                modifier = Modifier.weight(1f)
            )
            ComparisonCell(
                value = row.secondaryValue,
                isWinner = row.winner == WinnerSide.SECONDARY,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ComparisonCell(
    value: String,
    isWinner: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = if (isWinner) EmeraldWinContainer.copy(alpha = 0.7f) else GlassSurfaceDark.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, if (isWinner) EmeraldWin.copy(alpha = 0.75f) else GlassBorderSubtle)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (isWinner) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = EmeraldWin,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (isWinner) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = if (isWinner) EmeraldWin else TextPrimary
            )
        }
    }
}
