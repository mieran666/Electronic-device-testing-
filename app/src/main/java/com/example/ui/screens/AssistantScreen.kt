package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.ChatMessage
import com.example.data.model.DeviceSpec
import com.example.ui.strings.AppStrings
import com.example.ui.theme.CoralError
import com.example.ui.theme.CoralErrorContainer
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepCyanContainer
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassBorderCyan
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GlassIconBadge
import com.example.ui.theme.GlassIconButton
import com.example.ui.theme.GlassPillButton
import com.example.ui.theme.GlassSurfaceDark
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.OrchidGlow
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoiceEqualizerBars
import com.example.voice.VoiceState

@Composable
fun AssistantScreen(
    strings: AppStrings,
    activeDevice: DeviceSpec?,
    messages: List<ChatMessage>,
    isStreaming: Boolean,
    chatError: String?,
    voiceState: VoiceState,
    autoSpeak: Boolean,
    onToggleAutoSpeak: () -> Unit,
    onSendMessage: (String) -> Unit,
    onStartVoice: () -> Unit,
    onStopVoice: () -> Unit,
    onSpeakMessage: (ChatMessage) -> Unit,
    onStopSpeaking: () -> Unit,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var inputText by remember { mutableStateOf("") }
    var micPermissionDenied by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        micPermissionDenied = !granted
        if (granted) {
            onStartVoice()
        }
    }

    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    CyberBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Assistant Context Header
                GlassCard(contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GlassIconBadge(
                                icon = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                size = 40.dp,
                                iconSize = 20.dp,
                                tint = OrchidGlow,
                                accentColor = CyberCyan,
                                shape = RoundedCornerShape(12.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.assistantTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = activeDevice?.let { "${it.brand} ${it.modelName} • ${it.cpu}" }
                                        ?: strings.assistantSubtitleNoDevice,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))
                        GlassPillButton(
                            text = strings.autoSpeakLabel,
                            icon = if (autoSpeak) Icons.AutoMirrored.Filled.VolumeUp else Icons.Default.VolumeOff,
                            highlighted = autoSpeak,
                            onClick = onToggleAutoSpeak,
                            testTagName = "auto_speak_toggle"
                        )
                    }
                }

                // Voice Listening / Speaking Status Banner
                AnimatedVisibility(visible = voiceState !is VoiceState.Idle) {
                    GlassCard(
                        borderColor = if (voiceState is VoiceState.Error) CoralError else CyberCyan,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        when (voiceState) {
                            is VoiceState.Listening -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = strings.listeningLabel,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = CyberCyan
                                        )
                                        if (voiceState.partialText.isNotBlank()) {
                                            Text(
                                                text = voiceState.partialText,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TextPrimary
                                            )
                                        }
                                    }
                                    VoiceEqualizerBars(active = true, rmsLevel = voiceState.rmsDb)
                                }
                            }
                            is VoiceState.Speaking -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        VoiceEqualizerBars(active = true, rmsLevel = 8f)
                                        Text(
                                            text = strings.speakingLabel,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = CyberCyan
                                        )
                                    }
                                    GlassPillButton(
                                        text = strings.stopSpeaking,
                                        icon = Icons.Default.Stop,
                                        onClick = onStopSpeaking
                                    )
                                }
                            }
                            is VoiceState.Error -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = voiceState.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = CoralError,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = onClearError) {
                                        Text(strings.dismiss, color = CyberCyan)
                                    }
                                }
                            }
                            VoiceState.Idle -> Unit
                        }
                    }
                }

                if (micPermissionDenied) {
                    GlassCard(
                        borderColor = CoralError,
                        containerBrush = Brush.linearGradient(listOf(CoralErrorContainer, GlassSurfaceDark))
                    ) {
                        Text(
                            text = strings.micPermissionNeeded,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                    }
                }

                if (!chatError.isNullOrBlank()) {
                    GlassCard(
                        borderColor = CoralError,
                        containerBrush = Brush.linearGradient(listOf(CoralErrorContainer, GlassSurfaceDark))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = chatError,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onClearError) {
                                Text(strings.dismiss, color = CyberCyan)
                            }
                        }
                    }
                }

                // Messages List or Quick Prompts Starter
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    if (messages.isEmpty()) {
                        item {
                            GlassCard(contentPadding = PaddingValues(18.dp)) {
                                Text(
                                    text = strings.tapMicToSpeak,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CyberCyan
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = activeDevice?.let {
                                        "${it.brand} ${it.modelName}"
                                    } ?: strings.assistantSubtitleNoDevice,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    }

                    items(messages, key = { it.id }) { msg ->
                        ChatBubble(
                            message = msg,
                            isBeingSpoken = (voiceState as? VoiceState.Speaking)?.messageId == msg.id,
                            playLabel = strings.playVoice,
                            stopLabel = strings.stopSpeaking,
                            onSpeak = { onSpeakMessage(msg) },
                            onStopSpeak = onStopSpeaking
                        )
                    }
                }

                // Quick Prompt Chips
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(strings.quickPrompts) { prompt ->
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .clickable(enabled = !isStreaming) { onSendMessage(prompt) },
                            shape = RoundedCornerShape(50),
                            color = GlassSurfaceElevated.copy(alpha = 0.8f),
                            border = BorderStroke(1.dp, GlassBorderCyan)
                        ) {
                            Text(
                                text = prompt,
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                // Input Dock (Voice Mic + Text Field + Send)
                GlassCard(
                    cornerRadius = 26.dp,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val isListening = voiceState is VoiceState.Listening
                        GlassIconButton(
                            icon = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                            contentDescription = strings.tapMicToSpeak,
                            active = isListening,
                            onClick = {
                                if (isListening) {
                                    onStopVoice()
                                } else {
                                    val hasMic = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasMic) {
                                        onStartVoice()
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            testTagName = "voice_mic_button"
                        )

                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = {
                                Text(
                                    text = strings.assistantPlaceholder,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CyberCyan,
                                unfocusedBorderColor = GlassBorderSubtle,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                cursorColor = CyberCyan
                            ),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chat_text_input")
                        )

                        GlassIconButton(
                            icon = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send",
                            active = inputText.isNotBlank() && !isStreaming,
                            onClick = {
                                if (inputText.isNotBlank() && !isStreaming) {
                                    val msg = inputText
                                    inputText = ""
                                    onSendMessage(msg)
                                }
                            },
                            testTagName = "chat_send_button"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessage,
    isBeingSpoken: Boolean,
    playLabel: String,
    stopLabel: String,
    onSpeak: () -> Unit,
    onStopSpeak: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 560.dp),
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (message.isUser) 20.dp else 6.dp,
                bottomEnd = if (message.isUser) 6.dp else 20.dp
            ),
            color = if (message.isUser) DeepCyanContainer.copy(alpha = 0.88f) else GlassSurfaceElevated.copy(alpha = 0.88f),
            border = BorderStroke(
                1.dp,
                if (message.isUser) CyberCyan.copy(alpha = 0.65f) else GlassBorderSubtle
            )
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                if (message.isStreaming && message.text.isBlank()) {
                    CircularProgressIndicator(
                        color = CyberCyan,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextPrimary
                    )
                }

                if (!message.isUser && !message.isStreaming && message.text.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { if (isBeingSpoken) onStopSpeak() else onSpeak() }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isBeingSpoken) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null,
                            tint = CyberCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isBeingSpoken) stopLabel else playLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = CyberCyan
                        )
                    }
                }
            }
        }
    }
}
