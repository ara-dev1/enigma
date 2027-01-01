package com.enigma.android.ui.components

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.enigma.android.data.SavedKeyEntry
import com.enigma.android.ui.theme.BrassAccent
import com.enigma.android.ui.tr
import com.enigma.android.viewmodel.EnigmaUiState
import com.enigma.android.viewmodel.MessageTextMode
import com.enigma.engine.catalog.ReflectorCatalog
import com.enigma.engine.catalog.RotorCatalog
import com.enigma.engine.model.Alphabet
import com.enigma.engine.model.EnigmaModel
import com.enigma.engine.model.PlugboardPair
import com.enigma.engine.model.ReflectorSpec
import com.enigma.engine.model.RotorSpec

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KeyShareImportCard(
    isFa: Boolean,
    keyCode: String,
    statusMessage: String?,
    isError: Boolean,
    onImportKeyCode: (String) -> Boolean,
    onClearStatus: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    var importInput by remember { mutableStateOf("") }

    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Key, contentDescription = null, tint = BrassAccent)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = tr(isFa, "کد کلید اشتراکی (Key Code)", "SHAREABLE KEY CODE"),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = BrassAccent,
                    fontFamily = if (isFa) FontFamily.Default else FontFamily.Monospace
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = tr(
                    isFa,
                    "این کد را برای دوستتان بفرستید تا تنظیمات انیگما یک‌جا ست شود، یا کد دوستتان را پایین وارد کنید.",
                    "Send this code to your recipient so they can match all settings in one tap, or paste theirs below."
                ),
                fontSize = 11.sp,
                color = Color.Gray
            )
            Spacer(modifier = Modifier.height(8.dp))

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(6.dp))
                        .border(1.dp, BrassAccent.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = keyCode,
                        fontSize = 12.sp,
                        color = BrassAccent,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.testTag("shareable_key_code_text")
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(keyCode))
                        onShowToast(tr(isFa, "کد کلید کپی شد", "Key code copied"))
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("copy_key_code_button")
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(tr(isFa, "کپی کلید", "Copy Key"), fontSize = 12.sp)
                }

                OutlinedButton(
                    onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, keyCode)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share Enigma Key Code"))
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("share_key_code_button")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(tr(isFa, "ارسال کلید", "Share Key"), fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = importInput,
                    onValueChange = {
                        importInput = it
                        if (statusMessage != null) onClearStatus()
                    },
                    label = { Text(tr(isFa, "کد ENIGMA1:... دوستتان را وارد کنید", "Paste ENIGMA1:... key code"), fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("import_key_code_input")
                )
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(
                    onClick = {
                        val clip = clipboardManager.getText()?.text
                        if (!clip.isNullOrBlank()) {
                            importInput = clip.trim()
                        }
                    },
                    modifier = Modifier.testTag("paste_key_code_button")
                ) {
                    Icon(Icons.Default.ContentPaste, contentDescription = tr(isFa, "چسباندن کد کلید", "Paste Key Code"))
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Button(
                onClick = {
                    if (onImportKeyCode(importInput)) {
                        importInput = ""
                        onShowToast(tr(isFa, "کد کلید با موفقیت اعمال شد", "Key code applied"))
                    }
                },
                enabled = importInput.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrassAccent,
                    contentColor = Color.Black
                ),
                modifier = Modifier.testTag("apply_key_code_button")
            ) {
                Text(tr(isFa, "اعمال کد کلید", "Import & Apply Key"), fontWeight = FontWeight.Bold)
            }

            if (statusMessage != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = statusMessage,
                    fontSize = 12.sp,
                    color = if (isError) MaterialTheme.colorScheme.error else BrassAccent
                )
            }
        }
    }
}

@Composable
fun KeybookCard(
    isFa: Boolean,
    savedKeys: List<SavedKeyEntry>,
    activeContactId: String?,
    currentPassphrase: String,
    currentMode: MessageTextMode,
    onSaveKey: (String, Boolean) -> Boolean,
    onApplySavedKey: (SavedKeyEntry) -> Unit,
    onDeleteSavedKey: (SavedKeyEntry) -> Unit,
    onShowToast: (String) -> Unit
) {
    var nameInput by remember { mutableStateOf("") }
    var savePassphrase by remember { mutableStateOf(true) }

    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Contacts, contentDescription = null, tint = BrassAccent)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = tr(isFa, "دفترچه کلید مخاطبین (Keybook)", "CONTACT KEYBOOK"),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = BrassAccent,
                    fontFamily = if (isFa) FontFamily.Default else FontFamily.Monospace
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = tr(
                    isFa,
                    "کلید هر دوست را ذخیره کنید تا هم در تب پیام و هم داخل کیبورد تلگرام/واتساپ با یک لمس انتخاب شود.",
                    "Save Enigma keys (and encrypted Stealth passphrases) per contact. Accessible in both Message tab and Enigma Keyboard."
                ),
                fontSize = 11.sp,
                color = Color.Gray
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text(tr(isFa, "نام دوست یا گروه", "Contact / Group Name"), fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("keybook_name_input")
                )
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        val savedName = nameInput.trim()
                        if (onSaveKey(nameInput, savePassphrase)) {
                            nameInput = ""
                            onShowToast(tr(isFa, "کلید '$savedName' ذخیره شد", "Saved '$savedName'"))
                        }
                    },
                    enabled = nameInput.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrassAccent,
                        contentColor = Color.Black
                    ),
                    modifier = Modifier.testTag("keybook_save_button")
                ) {
                    Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(tr(isFa, "ذخیره", "Save"), fontWeight = FontWeight.Bold)
                }
            }

            if (currentPassphrase.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { savePassphrase = !savePassphrase }
                        .padding(top = 4.dp)
                ) {
                    Checkbox(
                        checked = savePassphrase,
                        onCheckedChange = { savePassphrase = it },
                        colors = CheckboxDefaults.colors(checkedColor = BrassAccent)
                    )
                    Text(
                        text = tr(
                            isFa,
                            "ذخیره رمز شخصی با قفل سخت‌افزاری Android Keystore (حالت: ${currentMode.name})",
                            "Include Stealth passphrase (Android Keystore encrypted) • Mode: ${currentMode.name}"
                        ),
                        fontSize = 11.sp,
                        color = Color.LightGray
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (savedKeys.isEmpty()) {
                Text(
                    text = tr(isFa, "هنوز هیچ کلیدی برای مخاطبین ذخیره نشده است.", "No saved contact keys yet."),
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            } else {
                savedKeys.forEach { entry ->
                    val isActive = entry.id == activeContactId
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .then(
                                if (isActive) Modifier.border(1.5.dp, BrassAccent, RoundedCornerShape(8.dp))
                                else Modifier
                            )
                            .clickable {
                                onApplySavedKey(entry)
                                onShowToast(tr(isFa, "کلید '${entry.name}' فعال شد", "Loaded '${entry.name}'"))
                            }
                            .testTag("keybook_item_${entry.name}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = entry.name,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = BrassAccent
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    val modeBadge = when (entry.preferredMode) {
                                        "STEALTH_AES" -> "STEALTH AES"
                                        "FULL_TEXT" -> "FULL TEXT"
                                        else -> "CLASSIC"
                                    }
                                    Text(
                                        text = modeBadge,
                                        fontSize = 9.sp,
                                        color = Color.Black,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .background(BrassAccent.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                    if (entry.passphrase.isNotEmpty()) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = "Passphrase Saved",
                                            tint = BrassAccent,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = entry.keyCode,
                                    fontSize = 10.sp,
                                    color = Color.Gray,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 1
                                )
                            }
                            IconButton(onClick = { onDeleteSavedKey(entry) }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete ${entry.name}",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CompanionKeyboardSetupCard(isFa: Boolean) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    fun checkImeEnabled(): Boolean {
        return try {
            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            val enabledList = imm?.enabledInputMethodList ?: emptyList()
            enabledList.any { it.packageName == context.packageName }
        } catch (_: Exception) {
            false
        }
    }

    var isImeEnabled by remember { mutableStateOf(checkImeEnabled()) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isImeEnabled = checkImeEnabled()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Keyboard, contentDescription = null, tint = BrassAccent)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = tr(isFa, "کیبورد پیام‌رسان انیگما", "ENIGMA COMPANION KEYBOARD"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = BrassAccent,
                        fontFamily = if (isFa) FontFamily.Default else FontFamily.Monospace
                    )
                }
                if (isImeEnabled) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Enabled",
                            tint = Color(0xFF66BB6A),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = tr(isFa, "فعال است", "Enabled"),
                            fontSize = 11.sp,
                            color = Color(0xFF66BB6A),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = tr(
                    isFa,
                    "داخل تلگرام، واتساپ یا پیامک: پیامتان را با کیبورد معمولی بنویسید، با دکمه تغییر کیبورد (🌐) کیبورد انیگما را بیاورید و با یک لمس رمزنگاری یا پیام کپی‌شده را خصوصی رمزگشایی کنید.",
                    "Use Enigma Keyboard inside Telegram, WhatsApp, or SMS to encrypt messages right in the chat box and privately decrypt received messages without leaving the chat."
                ),
                fontSize = 11.sp,
                color = Color.LightGray
            )

            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrassAccent,
                        contentColor = Color.Black
                    ),
                    modifier = Modifier.testTag("enable_ime_settings_button")
                ) {
                    Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        tr(isFa, "۱. فعال‌سازی در تنظیمات گوشی", "1. Enable Keyboard"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }

                OutlinedButton(
                    onClick = {
                        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                        imm?.showInputMethodPicker()
                    },
                    modifier = Modifier.testTag("switch_ime_picker_button")
                ) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(tr(isFa, "۲. انتخاب / تست کیبورد", "2. Switch Keyboard"), fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun RotorControlPanel(
    uiState: EnigmaUiState,
    onReflectorChanged: (ReflectorSpec) -> Unit,
    onRotorSpecChanged: (Int, RotorSpec) -> Unit,
    onGreekSpecChanged: (RotorSpec) -> Unit,
    onPositionChanged: (Int, Char) -> Unit,
    onGreekPositionChanged: (Char) -> Unit,
    onRingChanged: (Int, Int) -> Unit,
    onGreekRingChanged: (Int) -> Unit
) {
    val isFa = uiState.appLanguage == "FA"
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = tr(isFa, "تنظیمات روتور و رفلکتور (Rotors & Reflector)", "ROTOR & REFLECTOR CONFIGURATION"),
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = BrassAccent,
                fontFamily = if (isFa) FontFamily.Default else FontFamily.Monospace
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(tr(isFa, "رفلکتور: ", "Reflector: "), fontWeight = FontWeight.Medium, modifier = Modifier.width(82.dp))
                val availableReflectors = if (uiState.model == EnigmaModel.M4) {
                    ReflectorCatalog.thinReflectors
                } else {
                    ReflectorCatalog.standardReflectors
                }
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row {
                        availableReflectors.forEach { refSpec ->
                            val isSelected = uiState.reflectorSpec.id == refSpec.id
                            OutlinedButton(
                                onClick = { onReflectorChanged(refSpec) },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (isSelected) BrassAccent else Color.Transparent,
                                    contentColor = if (isSelected) Color.Black else MaterialTheme.colorScheme.onSurface
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .testTag("reflector_button_${refSpec.id}")
                            ) {
                                Text(refSpec.name.replace("Reflector ", ""), maxLines = 1)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    if (uiState.model == EnigmaModel.M4) {
                        SingleRotorDial(
                            label = "Greek",
                            currentSpec = uiState.greekRotorSpec,
                            availableSpecs = RotorCatalog.greekRotors,
                            position = uiState.greekPosition,
                            ring = uiState.greekRing,
                            onSpecChanged = onGreekSpecChanged,
                            onPositionChanged = onGreekPositionChanged,
                            onRingChanged = onGreekRingChanged
                        )
                    }

                    val labels = listOf("Left (1)", "Middle (2)", "Right (3)")
                    for (i in 0..2) {
                        SingleRotorDial(
                            label = labels[i],
                            currentSpec = uiState.rotorSpecs[i],
                            availableSpecs = RotorCatalog.standardRotors,
                            position = uiState.positions[i],
                            ring = uiState.ringSettings[i],
                            onSpecChanged = { spec -> onRotorSpecChanged(i, spec) },
                            onPositionChanged = { pos -> onPositionChanged(i, pos) },
                            onRingChanged = { ring -> onRingChanged(i, ring) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SingleRotorDial(
    label: String,
    currentSpec: RotorSpec,
    availableSpecs: List<RotorSpec>,
    position: Char,
    ring: Int,
    onSpecChanged: (RotorSpec) -> Unit,
    onPositionChanged: (Char) -> Unit,
    onRingChanged: (Int) -> Unit
) {
    var specExpanded by remember { mutableStateOf(false) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(2.dp)
    ) {
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray)

        Box {
            OutlinedButton(
                onClick = { specExpanded = true },
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                modifier = Modifier.width(78.dp)
            ) {
                Text(currentSpec.id, fontSize = 12.sp, maxLines = 1)
            }
            DropdownMenu(expanded = specExpanded, onDismissRequest = { specExpanded = false }) {
                availableSpecs.forEach { spec ->
                    DropdownMenuItem(
                        text = { Text(spec.name) },
                        onClick = {
                            specExpanded = false
                            onSpecChanged(spec)
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.border(1.dp, BrassAccent, RoundedCornerShape(8.dp))
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(4.dp)) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(32.dp)
                        .clickable {
                            val prev = Alphabet.toChar(Alphabet.toIndex(position) - 1)
                            onPositionChanged(prev)
                        }
                ) {
                    Text("▲", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                }

                Text(
                    text = "$position",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = BrassAccent,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(vertical = 2.dp)
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(32.dp)
                        .clickable {
                            val next = Alphabet.toChar(Alphabet.toIndex(position) + 1)
                            onPositionChanged(next)
                        }
                ) {
                    Text("▼", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("R:", fontSize = 10.sp, color = Color.Gray)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(26.dp)
                    .border(1.dp, BrassAccent.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                    .clickable {
                        val newRing = if (ring == 1) 26 else ring - 1
                        onRingChanged(newRing)
                    }
            ) {
                Text("-", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Text(
                text = String.format("%02d", ring),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(horizontal = 3.dp)
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(26.dp)
                    .border(1.dp, BrassAccent.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                    .clickable {
                        val newRing = if (ring == 26) 1 else ring + 1
                        onRingChanged(newRing)
                    }
            ) {
                Text("+", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlugboardPanel(
    isFa: Boolean,
    pairs: List<PlugboardPair>,
    errorMessage: String?,
    onAddPair: (Char, Char) -> Unit,
    onRemovePair: (PlugboardPair) -> Unit,
    onClearAll: () -> Unit
) {
    var pendingFirstChar by remember { mutableStateOf<Char?>(null) }

    val connectedMap = remember(pairs) {
        buildMap {
            pairs.forEach { pair ->
                put(pair.first, pair)
                put(pair.second, pair)
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr(isFa, "پلاگ‌برد لمسی (Steckerbrett)", "VISUAL STECKERBRETT (PLUGBOARD)"),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = BrassAccent,
                    fontFamily = if (isFa) FontFamily.Default else FontFamily.Monospace
                )
                if (pairs.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            pendingFirstChar = null
                            onClearAll()
                        },
                        modifier = Modifier.testTag("clear_plugboard_button")
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = tr(isFa, "حذف همه اتصالات", "Clear Plugboard"),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            val pending = pendingFirstChar
            Text(
                text = if (pending != null) {
                    tr(
                        isFa,
                        "حرف '$pending' انتخاب شد — حالا حرف دوم را لمس کنید تا متصل شوند (یا دوباره '$pending' را بزنید).",
                        "Selected '$pending' — tap a second letter to connect (or tap '$pending' again to cancel)."
                    )
                } else {
                    tr(
                        isFa,
                        "روی دو حرف زیر بزنید تا سیم بین آن‌ها وصل شود؛ لمس حروف متصل‌، سیم را قطع می‌کند.",
                        "Tap any two letters below to connect a cable; tap a connected letter to unplug it."
                    )
                },
                fontSize = 11.sp,
                color = if (pending != null) BrassAccent else Color.Gray
            )

            Spacer(modifier = Modifier.height(8.dp))

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    for (ch in 'A'..'Z') {
                        val existingPair = connectedMap[ch]
                        val isPending = pendingFirstChar == ch
                        val bgColor = when {
                            isPending -> BrassAccent
                            existingPair != null -> BrassAccent.copy(alpha = 0.25f)
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                        val borderColor = when {
                            isPending -> Color.White
                            existingPair != null -> BrassAccent
                            else -> Color.DarkGray
                        }
                        val textColor = when {
                            isPending -> Color.Black
                            existingPair != null -> BrassAccent
                            else -> MaterialTheme.colorScheme.onSurface
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .background(bgColor, RoundedCornerShape(8.dp))
                                .border(1.dp, borderColor, RoundedCornerShape(8.dp))
                                .clickable {
                                    if (existingPair != null) {
                                        pendingFirstChar = null
                                        onRemovePair(existingPair)
                                    } else if (pendingFirstChar == null) {
                                        pendingFirstChar = ch
                                    } else if (pendingFirstChar == ch) {
                                        pendingFirstChar = null
                                    } else {
                                        val first = pendingFirstChar!!
                                        pendingFirstChar = null
                                        onAddPair(first, ch)
                                    }
                                }
                                .testTag("plugboard_key_$ch")
                        ) {
                            Text(
                                text = "$ch",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                color = textColor
                            )
                        }
                    }
                }
            }

            if (pairs.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    FlowRow(
                        horizontalArrangement = Arrangement.Start,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        pairs.forEach { pair ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.padding(3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
                                ) {
                                    Text(
                                        "${pair.first} ↔ ${pair.second}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = BrassAccent
                                    )
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(28.dp)
                                            .clickable { onRemovePair(pair) }
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Remove Pair ${pair.first}-${pair.second}",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(errorMessage, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
            }
        }
    }
}
