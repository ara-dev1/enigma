package com.enigma.android.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.enigma.android.ui.components.CompanionKeyboardSetupCard
import com.enigma.android.ui.components.CompactStatusHeader
import com.enigma.android.ui.components.DecryptScreen
import com.enigma.android.ui.components.GuideScreen
import com.enigma.android.ui.components.KeyShareImportCard
import com.enigma.android.ui.components.KeybookCard
import com.enigma.android.ui.components.LampboardAndKeyboardPanel
import com.enigma.android.ui.components.LiveRotorWindowBar
import com.enigma.android.ui.components.OutputTapePanel
import com.enigma.android.ui.components.PlugboardPanel
import com.enigma.android.ui.components.RotorControlPanel
import com.enigma.android.ui.components.SignalPathTraceView
import com.enigma.android.ui.components.TopMenuBar
import com.enigma.android.ui.theme.BrassAccent
import com.enigma.android.viewmodel.EnigmaViewModel
import com.enigma.engine.preset.PresetCatalog
import kotlinx.coroutines.launch

private data class NavDestination(
    val labelFa: String,
    val labelEn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val navDestinations = listOf(
    NavDestination("دستگاه", "Machine", Icons.Filled.Keyboard, Icons.Outlined.Keyboard, "nav_machine"),
    NavDestination("پیام", "Message", Icons.Filled.LockOpen, Icons.Outlined.LockOpen, "nav_decrypt"),
    NavDestination("تنظیمات", "Settings", Icons.Filled.Tune, Icons.Outlined.Tune, "nav_settings"),
    NavDestination("آموزش", "Guide", Icons.AutoMirrored.Filled.MenuBook, Icons.AutoMirrored.Outlined.MenuBook, "nav_guide")
)

@Composable
fun MainScreen(viewModel: EnigmaViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val isFa = uiState.appLanguage == "FA"
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val showToast: (String) -> Unit = { message ->
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message = message, duration = SnackbarDuration.Short)
        }
    }

    if (selectedTab != 0) {
        BackHandler {
            selectedTab = 0
        }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides if (isFa) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = BrassAccent,
                        contentColor = Color.Black
                    )
                }
            },
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    navDestinations.forEachIndexed { index, dest ->
                        val isSelected = selectedTab == index
                        val label = tr(isFa, dest.labelFa, dest.labelEn)
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = { selectedTab = index },
                            icon = {
                                Icon(
                                    imageVector = if (isSelected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = label
                                )
                            },
                            label = { Text(label, maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color.Black,
                                selectedTextColor = BrassAccent,
                                indicatorColor = BrassAccent,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                unselectedTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            ),
                            modifier = Modifier.testTag(dest.testTag)
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 4.dp)
                ) {
                    when (selectedTab) {
                        0 -> {
                            TopMenuBar(
                                uiState = uiState,
                                onModelSelected = { viewModel.selectModel(it) },
                                onPresetSelected = { presetId ->
                                    val preset = PresetCatalog.getById(presetId)
                                    viewModel.applyPreset(preset)
                                },
                                onLanguageToggled = { viewModel.setAppLanguage(it) }
                            )
                            LiveRotorWindowBar(
                                uiState = uiState,
                                onResetPositions = { viewModel.resetMachinePositions() },
                                onStepRotor = { idx, delta -> viewModel.stepLiveRotor(idx, delta) },
                                onStepGreek = { delta -> viewModel.stepLiveGreekRotor(delta) }
                            )
                            LampboardAndKeyboardPanel(
                                isFa = isFa,
                                litLamp = uiState.litLamp,
                                onKeyPress = { viewModel.onKeyPress(it) },
                                onKeyRelease = { viewModel.onKeyRelease() },
                                onQuickTypeText = { viewModel.onQuickTypeText(it) }
                            )
                            OutputTapePanel(
                                isFa = isFa,
                                text = uiState.outputTapeText,
                                onClear = { viewModel.clearTape() },
                                onSendToDecrypt = {
                                    viewModel.loadOutputTapeIntoDecrypt()
                                    selectedTab = 1
                                },
                                onShowToast = showToast
                            )
                            SignalPathTraceView(uiState = uiState)
                        }

                        1 -> {
                            CompactStatusHeader(
                                uiState = uiState,
                                titleFa = "مرکز رمزنگاری و رمزگشایی پیام",
                                titleEn = "MESSAGE CENTER",
                                onLanguageToggled = { viewModel.setAppLanguage(it) }
                            )
                            DecryptScreen(
                                uiState = uiState,
                                shareableKeyCode = viewModel.getShareableKeyCode(useMessageStartPositions = true),
                                onInputChanged = { viewModel.updateDecryptInput(it) },
                                onDirectionChanged = { viewModel.setMessageDirection(it) },
                                onTextModeChanged = { viewModel.setMessageTextMode(it) },
                                onStealthPassphraseChanged = { viewModel.updateStealthPassphrase(it) },
                                onGenerateStrongPassphrase = { viewModel.generateStrongPassphrase() },
                                onAutoMessageKeyChanged = { viewModel.setAutoMessageKeyEnabled(it) },
                                onRegenerateAutoKey = { viewModel.regenerateAutoMessageKey() },
                                onSwapOutputToInput = { viewModel.swapOutputToDecrypt() },
                                onStartPositionChanged = { idx, pos -> viewModel.setDecryptStartPosition(idx, pos) },
                                onStartGreekPositionChanged = { viewModel.setDecryptStartGreekPosition(it) },
                                onSyncCurrentPositions = { viewModel.syncDecryptKeyFromCurrentMachine() },
                                onResetStartPositions = { viewModel.resetDecryptStartPositions() },
                                onLoadFromTape = { viewModel.loadOutputTapeIntoDecrypt() },
                                onPreserveSpacesChanged = { viewModel.toggleDecryptPreserveSpaces(it) },
                                onImportKeyCode = { viewModel.importKeyCode(it) },
                                onApplyDetectedKey = { viewModel.applyDetectedKeyFromInput() },
                                onDismissDetectedKey = { viewModel.dismissDetectedKeyPrompt() },
                                onApplySavedKey = { viewModel.applySavedKey(it) },
                                onClearKeyStatus = { viewModel.clearKeyCodeStatus() },
                                onClear = { viewModel.clearDecrypt() },
                                onShowToast = showToast
                            )
                        }

                        2 -> {
                            CompactStatusHeader(
                                uiState = uiState,
                                titleFa = "تنظیمات کلید، کیبورد و روتورها",
                                titleEn = "SETTINGS & KEYBOOK",
                                onLanguageToggled = { viewModel.setAppLanguage(it) }
                            )
                            CompanionKeyboardSetupCard(isFa = isFa)
                            KeybookCard(
                                isFa = isFa,
                                savedKeys = uiState.savedKeys,
                                activeContactId = uiState.activeContactId,
                                currentPassphrase = uiState.stealthPassphrase,
                                currentMode = uiState.messageTextMode,
                                onSaveKey = { name, savePass -> viewModel.saveCurrentKeyToKeybook(name, savePass) },
                                onApplySavedKey = { viewModel.applySavedKey(it) },
                                onDeleteSavedKey = { viewModel.deleteSavedKey(it) },
                                onShowToast = showToast
                            )
                            KeyShareImportCard(
                                isFa = isFa,
                                keyCode = viewModel.getShareableKeyCode(useMessageStartPositions = false),
                                statusMessage = uiState.keyCodeStatusMessage,
                                isError = uiState.isKeyCodeError,
                                onImportKeyCode = { viewModel.importKeyCode(it) },
                                onClearStatus = { viewModel.clearKeyCodeStatus() },
                                onShowToast = showToast
                            )
                            RotorControlPanel(
                                uiState = uiState,
                                onReflectorChanged = { viewModel.setReflector(it) },
                                onRotorSpecChanged = { idx, spec -> viewModel.setRotorSpec(idx, spec) },
                                onGreekSpecChanged = { viewModel.setGreekRotorSpec(it) },
                                onPositionChanged = { idx, pos -> viewModel.setRotorPosition(idx, pos) },
                                onGreekPositionChanged = { viewModel.setGreekPosition(it) },
                                onRingChanged = { idx, ring -> viewModel.setRingSetting(idx, ring) },
                                onGreekRingChanged = { viewModel.setGreekRing(it) }
                            )
                            PlugboardPanel(
                                isFa = isFa,
                                pairs = uiState.plugboardPairs,
                                errorMessage = uiState.plugboardErrorMessage,
                                onAddPair = { c1, c2 -> viewModel.addPlugboardPair(c1, c2) },
                                onRemovePair = { viewModel.removePlugboardPair(it) },
                                onClearAll = { viewModel.clearPlugboard() }
                            )
                        }

                        else -> {
                            GuideScreen(
                                isFa = isFa,
                                onLanguageToggled = { viewModel.setAppLanguage(it) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}
