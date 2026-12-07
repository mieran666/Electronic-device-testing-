package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.AppLanguage
import com.example.firebase.configureAppCheck
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.ComparisonScreen
import com.example.ui.screens.DeviceSpecsScreen
import com.example.ui.screens.ScannerScreen
import com.example.ui.strings.stringsFor
import com.example.ui.theme.DeepCyanContainer
import com.example.ui.theme.DeviceIdentifierTheme
import com.example.ui.theme.GlassSurfaceDark
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OrchidGlow
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AppTab
import com.example.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or ViewModel creation.
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(ObsidianBg.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(MidnightSurface.toArgb())
        )

        setContent {
            DeviceIdentifierTheme {
                DeviceIdentifierApp()
            }
        }
    }
}

@Composable
fun DeviceIdentifierApp(
    viewModel: MainViewModel = viewModel(),
) {
    val language by viewModel.language.collectAsStateWithLifecycle()
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val scannerState by viewModel.scannerState.collectAsStateWithLifecycle()
    val selectedDevice by viewModel.selectedDevice.collectAsStateWithLifecycle()
    val recentDevices by viewModel.recentDevices.collectAsStateWithLifecycle()
    val comparePrimary by viewModel.comparePrimary.collectAsStateWithLifecycle()
    val compareSecondary by viewModel.compareSecondary.collectAsStateWithLifecycle()
    val compareState by viewModel.compareState.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val isChatStreaming by viewModel.isChatStreaming.collectAsStateWithLifecycle()
    val chatError by viewModel.chatError.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val autoSpeak by viewModel.autoSpeakVoice.collectAsStateWithLifecycle()

    val strings = stringsFor(language)
    val layoutDirection = if (language == AppLanguage.ARABIC) {
        LayoutDirection.Rtl
    } else {
        LayoutDirection.Ltr
    }

    BackHandler(enabled = currentTab != AppTab.SCAN) {
        viewModel.selectTab(AppTab.SCAN)
    }

    val navItems = listOf(
        Triple(AppTab.SCAN, strings.tabScan, Icons.Default.QrCodeScanner),
        Triple(AppTab.SPECS, strings.tabSpecs, Icons.Default.Memory),
        Triple(AppTab.COMPARE, strings.tabCompare, Icons.Default.CompareArrows),
        Triple(AppTab.ASSISTANT, strings.tabAssistant, Icons.Default.AutoAwesome),
    )

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            if (useRail) {
                Scaffold(
                    containerColor = ObsidianBg,
                    contentWindowInsets = WindowInsets.safeDrawing
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        NavigationRail(
                            containerColor = GlassSurfaceDark,
                            contentColor = TextPrimary
                        ) {
                            navItems.forEach { (tab, label, icon) ->
                                NavigationRailItem(
                                    selected = currentTab == tab,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = { Icon(icon, contentDescription = label) },
                                    label = { Text(label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = OrchidGlow,
                                        selectedTextColor = OrchidGlow,
                                        indicatorColor = DeepCyanContainer,
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary
                                    ),
                                    modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}")
                                )
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            ScreenContent(
                                currentTab = currentTab,
                                strings = strings,
                                scannerState = scannerState,
                                selectedDevice = selectedDevice,
                                recentDevices = recentDevices,
                                comparePrimary = comparePrimary,
                                compareSecondary = compareSecondary,
                                compareState = compareState,
                                chatMessages = chatMessages,
                                isChatStreaming = isChatStreaming,
                                chatError = chatError,
                                voiceState = voiceState,
                                autoSpeak = autoSpeak,
                                viewModel = viewModel
                            )
                        }
                    }
                }
            } else {
                Scaffold(
                    containerColor = ObsidianBg,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    bottomBar = {
                        NavigationBar(
                            containerColor = MidnightSurface,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            navItems.forEach { (tab, label, icon) ->
                                NavigationBarItem(
                                    selected = currentTab == tab,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = { Icon(icon, contentDescription = label) },
                                    label = { Text(label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = OrchidGlow,
                                        selectedTextColor = OrchidGlow,
                                        indicatorColor = DeepCyanContainer,
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary
                                    ),
                                    modifier = Modifier.testTag("nav_bar_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        ScreenContent(
                            currentTab = currentTab,
                            strings = strings,
                            scannerState = scannerState,
                            selectedDevice = selectedDevice,
                            recentDevices = recentDevices,
                            comparePrimary = comparePrimary,
                            compareSecondary = compareSecondary,
                            compareState = compareState,
                            chatMessages = chatMessages,
                            isChatStreaming = isChatStreaming,
                            chatError = chatError,
                            voiceState = voiceState,
                            autoSpeak = autoSpeak,
                            viewModel = viewModel
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScreenContent(
    currentTab: AppTab,
    strings: com.example.ui.strings.AppStrings,
    scannerState: com.example.ui.viewmodel.ScannerUiState,
    selectedDevice: com.example.data.model.DeviceSpec?,
    recentDevices: List<com.example.data.model.DeviceSpec>,
    comparePrimary: com.example.data.model.DeviceSpec?,
    compareSecondary: com.example.data.model.DeviceSpec?,
    compareState: com.example.ui.viewmodel.CompareUiState,
    chatMessages: List<com.example.data.model.ChatMessage>,
    isChatStreaming: Boolean,
    chatError: String?,
    voiceState: com.example.voice.VoiceState,
    autoSpeak: Boolean,
    viewModel: MainViewModel,
) {
    AnimatedContent(
        targetState = currentTab,
        transitionSpec = {
            (fadeIn(animationSpec = tween(240, easing = FastOutSlowInEasing)) +
                scaleIn(initialScale = 0.97f, animationSpec = tween(240, easing = FastOutSlowInEasing)))
                .togetherWith(fadeOut(animationSpec = tween(160)))
        },
        label = "tabTransition"
    ) { tab ->
        when (tab) {
            AppTab.SCAN -> ScannerScreen(
                strings = strings,
                scannerState = scannerState,
                recentDevices = recentDevices,
                onToggleLanguage = viewModel::toggleLanguage,
                onPickPhoto = viewModel::scanImageUri,
                onCaptureFile = viewModel::scanCapturedFile,
                onSearchModel = viewModel::lookupDeviceByName,
                onSelectRecentDevice = viewModel::openDeviceDetails,
                onDismissError = viewModel::dismissScannerError
            )
            AppTab.SPECS -> DeviceSpecsScreen(
                strings = strings,
                device = selectedDevice,
                onOpenScanner = { viewModel.selectTab(AppTab.SCAN) },
                onCompareDevice = viewModel::startComparingWith,
                onAskAi = viewModel::openAssistantFor
            )
            AppTab.COMPARE -> ComparisonScreen(
                strings = strings,
                primaryDevice = comparePrimary ?: selectedDevice,
                secondaryDevice = compareSecondary,
                recentDevices = recentDevices,
                compareState = compareState,
                onSelectPrimary = viewModel::setPrimaryCompareDevice,
                onSelectSecondary = viewModel::setSecondaryCompareDevice,
                onCompareWithTypedModel = viewModel::compareWithTypedModel,
                onRunSelectedComparison = viewModel::runSelectedComparison,
                onOpenScanner = { viewModel.selectTab(AppTab.SCAN) }
            )
            AppTab.ASSISTANT -> AssistantScreen(
                strings = strings,
                activeDevice = selectedDevice,
                messages = chatMessages,
                isStreaming = isChatStreaming,
                chatError = chatError,
                voiceState = voiceState,
                autoSpeak = autoSpeak,
                onToggleAutoSpeak = viewModel::toggleAutoSpeak,
                onSendMessage = { viewModel.sendChatMessage(it, fromVoice = false) },
                onStartVoice = viewModel::startVoiceInput,
                onStopVoice = viewModel::stopVoiceInput,
                onSpeakMessage = viewModel::speakMessage,
                onStopSpeaking = viewModel::stopSpeaking,
                onClearError = {
                    viewModel.clearChatError()
                    viewModel.clearVoiceError()
                }
            )
        }
    }
}
