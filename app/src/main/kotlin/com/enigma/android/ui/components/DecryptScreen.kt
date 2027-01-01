package com.enigma.android.ui.components

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enigma.android.data.SavedKeyEntry
import com.enigma.android.ui.theme.BrassAccent
import com.enigma.android.ui.tr
import com.enigma.android.viewmodel.EnigmaUiState
import com.enigma.android.viewmodel.MessageDirection
import com.enigma.android.viewmodel.MessageTextMode
import com.enigma.engine.model.Alphabet
import com.enigma.engine.model.EnigmaModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DecryptScreen(
    uiState: EnigmaUiState,
    shareableKeyCode: String,
    onInputChanged: (String) -> Unit,
    onDirectionChanged: (MessageDirection) -> Unit,
    onTextModeChanged: (MessageTextMode) -> Unit,
    onStealthPassphraseChanged: (String) -> Unit,
    onGenerateStrongPassphrase: () -> String,
    onAutoMessageKeyChanged: (Boolean) -> Unit,
    onRegenerateAutoKey: () -> Unit,
    onSwapOutputToInput: () -> Unit,
    onStartPositionChanged: (Int, Char) -> Unit,
    onStartGreekPositionChanged: (Char) -> Unit,
    onSyncCurrentPositions: () -> Unit,
    onResetStartPositions: () -> Unit,
    onLoadFromTape: () -> Unit,
    onPreserveSpacesChanged: (Boolean) -> Unit,
    onImportKeyCode: (String) -> Boolean,
    onApplyDetectedKey: () -> Boolean,
    onDismissDetectedKey: () -> Unit,
    onApplySavedKey: (SavedKeyEntry) -> Unit,
    onClearKeyStatus: () -> Unit,
    onClear: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val isFa = uiState.appLanguage == "FA"
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    var showKeyPanel by remember { mutableStateOf(false) }
    var keyImportInput by remember { mutableStateOf("") }
    var showPassphrase by remember { mutableStateOf(false) }
    var expandAdvancedStealthRotors by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        // 1. Contact Quick-Switch Strip
        if (uiState.savedKeys.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Contacts, contentDescription = null, tint = BrassAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = tr(isFa, "انتخاب سریع کلید مخاطب:", "Quick Contact Key:"),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = BrassAccent
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        uiState.savedKeys.forEach { entry ->
                            val isSelected = uiState.activeContactId == entry.id
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    onApplySavedKey(entry)
                                    onShowToast(tr(isFa, "کلید '${entry.name}' انتخاب شد", "Selected '${entry.name}'"))
                                },
                                leadingIcon = if (entry.passphrase.isNotEmpty()) {
                                    {
                                        Icon(
                                            Icons.Default.Lock,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                } else null,
                                label = { Text(entry.name, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BrassAccent,
                                    selectedLabelColor = Color.Black,
                                    selectedLeadingIconColor = Color.Black
                                ),
                                modifier = Modifier.testTag("quick_contact_chip_${entry.name}")
                            )
                        }
                    }
                }
            }
        }

        // 2. Mode & Direction Card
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
                        Icon(
                            imageVector = if (uiState.messageDirection == MessageDirection.ENCRYPT) {
                                Icons.Default.Lock
                            } else {
                                Icons.Default.LockOpen
                            },
                            contentDescription = null,
                            tint = BrassAccent
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = tr(isFa, "رمزنگاری و رمزگشایی پیام", "ENCRYPT & DECRYPT MESSAGE"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = BrassAccent,
                            fontFamily = if (isFa) FontFamily.Default else FontFamily.Monospace
                        )
                    }

                    OutlinedButton(
                        onClick = { showKeyPanel = !showKeyPanel },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("toggle_quick_key_button")
                    ) {
                        Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(tr(isFa, "کد کلید", "Key Code"), fontSize = 11.sp)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Direction Chips
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = uiState.messageDirection == MessageDirection.ENCRYPT,
                        onClick = { onDirectionChanged(MessageDirection.ENCRYPT) },
                        label = { Text(tr(isFa, "رمزنگاری (Encrypt)", "Encrypt"), fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrassAccent,
                            selectedLabelColor = Color.Black
                        ),
                        modifier = Modifier.testTag("mode_encrypt_chip")
                    )
                    FilterChip(
                        selected = uiState.messageDirection == MessageDirection.DECRYPT,
                        onClick = { onDirectionChanged(MessageDirection.DECRYPT) },
                        label = { Text(tr(isFa, "رمزگشایی (Decrypt)", "Decrypt"), fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrassAccent,
                            selectedLabelColor = Color.Black
                        ),
                        modifier = Modifier.testTag("mode_decrypt_chip")
                    )
                }

                // Text Mode Chips
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = uiState.messageTextMode == MessageTextMode.STEALTH_AES,
                        onClick = { onTextModeChanged(MessageTextMode.STEALTH_AES) },
                        leadingIcon = {
                            Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text(tr(isFa, "امنیت واقعی (Stealth AES)", "Stealth AES-256"), fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrassAccent,
                            selectedLabelColor = Color.Black,
                            selectedLeadingIconColor = Color.Black
                        ),
                        modifier = Modifier.testTag("text_mode_stealth_chip")
                    )
                    FilterChip(
                        selected = uiState.messageTextMode == MessageTextMode.FULL_TEXT,
                        onClick = { onTextModeChanged(MessageTextMode.FULL_TEXT) },
                        label = { Text(tr(isFa, "فارسی / متن کامل", "Persian / Full Text"), fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrassAccent,
                            selectedLabelColor = Color.Black
                        ),
                        modifier = Modifier.testTag("text_mode_full_chip")
                    )
                    FilterChip(
                        selected = uiState.messageTextMode == MessageTextMode.CLASSIC_AZ,
                        onClick = { onTextModeChanged(MessageTextMode.CLASSIC_AZ) },
                        label = { Text(tr(isFa, "کلاسیک A-Z", "Classic A-Z"), fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrassAccent,
                            selectedLabelColor = Color.Black
                        ),
                        modifier = Modifier.testTag("text_mode_classic_chip")
                    )
                }

                if (uiState.messageTextMode == MessageTextMode.STEALTH_AES) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = uiState.stealthPassphrase,
                            onValueChange = onStealthPassphraseChanged,
                            label = { Text(tr(isFa, "رمز شخصی (حداقل ۴ کاراکتر)", "Secret Passphrase (min 4 chars)"), fontSize = 11.sp) },
                            placeholder = { Text("e.g. Atlas-749-Kobra-Q", fontSize = 12.sp) },
                            singleLine = true,
                            visualTransformation = if (showPassphrase) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            trailingIcon = {
                                IconButton(
                                    onClick = { showPassphrase = !showPassphrase },
                                    modifier = Modifier.testTag("toggle_passphrase_visibility_button")
                                ) {
                                    Icon(
                                        imageVector = if (showPassphrase) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (showPassphrase) "Hide Passphrase" else "Show Passphrase"
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stealth_passphrase_input")
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        IconButton(
                            onClick = {
                                val generated = onGenerateStrongPassphrase()
                                showPassphrase = true
                                clipboardManager.setText(AnnotatedString(generated))
                                onShowToast(tr(isFa, "رمز قوی ساخته و کپی شد", "Strong passphrase generated & copied"))
                            },
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                                .border(1.dp, BrassAccent.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                .testTag("generate_passphrase_button")
                        ) {
                            Icon(
                                Icons.Default.Casino,
                                contentDescription = tr(isFa, "ساخت رمز تصادفی قوی", "Generate Strong Passphrase"),
                                tint = BrassAccent
                            )
                        }
                    }

                    // Passphrase strength indicator
                    if (uiState.stealthPassphrase.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        val passLen = uiState.stealthPassphrase.length
                        val (strengthLabel, strengthColor) = when {
                            passLen < 4 -> tr(isFa, "قدرت رمز: خیلی کوتاه (حداقل ۴ حرف)", "Too short (min 4 chars)") to MaterialTheme.colorScheme.error
                            passLen < 10 -> tr(isFa, "قدرت رمز: متوسط (۱۲+ کاراکتر پیشنهاد می‌شود)", "Medium (12+ chars recommended)") to BrassAccent
                            else -> tr(isFa, "قدرت رمز: عالی و امن (AES-256)", "Strong (AES-256 ready)") to Color(0xFF66BB6A)
                        }
                        Text(text = strengthLabel, fontSize = 11.sp, color = strengthColor)
                    }
                } else {
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilterChip(
                            selected = uiState.autoMessageKeyEnabled,
                            onClick = { onAutoMessageKeyChanged(!uiState.autoMessageKeyEnabled) },
                            leadingIcon = {
                                Icon(Icons.Default.Casino, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text(tr(isFa, "کلید شروع تصادفی خودکار", "Auto Random Start Key"), fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BrassAccent,
                                selectedLabelColor = Color.Black,
                                selectedLeadingIconColor = Color.Black
                            ),
                            modifier = Modifier.testTag("auto_message_key_chip")
                        )

                        if (uiState.autoMessageKeyEnabled && uiState.messageDirection == MessageDirection.ENCRYPT) {
                            OutlinedButton(
                                onClick = onRegenerateAutoKey,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("regenerate_auto_key_button")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(tr(isFa, "کلید جدید", "New Random Key"), fontSize = 11.sp)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = when {
                        uiState.messageTextMode == MessageTextMode.STEALTH_AES -> tr(
                            isFa,
                            "امنیت واقعی: کلید انیگما + رمز شخصی با استاندارد AES-256-GCM ترکیب می‌شوند (خروجی ENX1:). غیرقابل شکستن بدون هر دو قفل.",
                            "Stealth AES-256: combines Enigma Key + Secret Passphrase via PBKDF2-HMAC-SHA256 & AES-256-GCM (ENX1:)."
                        )
                        uiState.autoMessageKeyEnabled -> tr(
                            isFa,
                            "برای هر پیام یک موقعیت شروع تصادفی می‌سازد و در ابتدای متن رمزگذاری می‌کند تا گیرنده خودکار بازش کند.",
                            "Generates a fresh random start position for every message and embeds it encrypted at the start."
                        )
                        uiState.messageTextMode == MessageTextMode.FULL_TEXT -> tr(
                            isFa,
                            "متن فارسی، اعداد و ایموجی را به حروف انیگما کدگذاری کرده و از روتورهای واقعی عبور می‌دهد.",
                            "Encodes Persian, English, numbers & emojis through the real Enigma rotors."
                        )
                        else -> tr(
                            isFa,
                            "حروف انگلیسی A-Z را مستقیماً با مکانیک تاریخی انیگما رمزنگاری می‌کند.",
                            "Transforms A–Z letters directly using historical Enigma mechanics."
                        )
                    },
                    fontSize = 11.sp,
                    color = Color.Gray
                )

                // Quick Share/Import Key Code drawer
                AnimatedVisibility(visible = showKeyPanel) {
                    Column(modifier = Modifier.padding(top = 10.dp)) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(6.dp))
                                    .border(1.dp, BrassAccent.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = shareableKeyCode,
                                    fontSize = 11.sp,
                                    color = BrassAccent,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                        if (uiState.messageTextMode == MessageTextMode.STEALTH_AES) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = tr(
                                    isFa,
                                    "نکته امنیتی: این کد فقط تنظیمات انیگما را شامل می‌شود (نه رمز شخصی را). رمز شخصی را جداگانه بفرستید.",
                                    "Security tip: ENIGMA1:... shares the Enigma setup only, NOT your passphrase. Share the passphrase separately."
                                ),
                                fontSize = 10.sp,
                                color = BrassAccent
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(shareableKeyCode))
                                    onShowToast(tr(isFa, "کد کلید کپی شد", "Key code copied"))
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(tr(isFa, "کپی کلید", "Copy Key"), fontSize = 11.sp)
                            }
                            OutlinedButton(
                                onClick = {
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareableKeyCode)
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Share Key Code"))
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(tr(isFa, "ارسال کلید", "Share Key"), fontSize = 11.sp)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = keyImportInput,
                                onValueChange = {
                                    keyImportInput = it
                                    if (uiState.keyCodeStatusMessage != null) onClearKeyStatus()
                                },
                                label = { Text(tr(isFa, "کد ENIGMA1:... دوستتان", "Paste friend's ENIGMA1:... key"), fontSize = 10.sp) },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("message_import_key_input")
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            IconButton(
                                onClick = {
                                    val clip = clipboardManager.getText()?.text
                                    if (!clip.isNullOrBlank()) {
                                        keyImportInput = clip.trim()
                                    }
                                }
                            ) {
                                Icon(Icons.Default.ContentPaste, contentDescription = tr(isFa, "چسباندن کلید", "Paste Key"))
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = {
                                if (onImportKeyCode(keyImportInput)) {
                                    keyImportInput = ""
                                    onShowToast(tr(isFa, "کلید جدید اعمال شد", "Key code applied"))
                                }
                            },
                            enabled = keyImportInput.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BrassAccent,
                                contentColor = Color.Black
                            ),
                            modifier = Modifier.testTag("message_apply_key_button")
                        ) {
                            Text(tr(isFa, "اعمال کلید", "Apply Key Code"), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        if (uiState.keyCodeStatusMessage != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = uiState.keyCodeStatusMessage,
                                fontSize = 11.sp,
                                color = if (uiState.isKeyCodeError) MaterialTheme.colorScheme.error else BrassAccent
                            )
                        }
                    }
                }
            }
        }

        // 3. Starting Rotor Positions Card (compact/collapsible in Stealth AES mode to avoid accidental tweaks)
        val isStealthMode = uiState.messageTextMode == MessageTextMode.STEALTH_AES
        val showRotorGrid = !isStealthMode || expandAdvancedStealthRotors
        val basePosSummary = if (uiState.model == EnigmaModel.M4) {
            "${uiState.decryptStartGreekPosition} ${uiState.decryptStartPositions.joinToString(" ")}"
        } else {
            uiState.decryptStartPositions.joinToString(" ")
        }

        Card(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (isStealthMode) Modifier.clickable { expandAdvancedStealthRotors = !expandAdvancedStealthRotors }
                            else Modifier
                        ),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                isStealthMode -> tr(isFa, "قفل پایه انیگما: ${uiState.model.name} ($basePosSummary)", "BASE ENIGMA LOCK: ${uiState.model.name} ($basePosSummary)")
                                uiState.autoMessageKeyEnabled -> tr(isFa, "کلید پایه مشترک (روزانه)", "BASE KEY POSITIONS (SHARED DAILY KEY)")
                                else -> tr(isFa, "موقعیت شروع روتورها (Start Key)", "STARTING ROTOR POSITIONS (START KEY)")
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = BrassAccent,
                            fontFamily = if (isFa) FontFamily.Default else FontFamily.Monospace
                        )
                        if (isStealthMode) {
                            Text(
                                text = tr(
                                    isFa,
                                    "برای امنیت هماهنگ با فرستنده، دست نزنید (برای تغییر لمس کنید).",
                                    "Keep matched with recipient (tap to expand advanced dials)."
                                ),
                                fontSize = 10.sp,
                                color = Color.Gray
                            )
                        }
                    }
                    if (isStealthMode) {
                        Text(
                            text = if (expandAdvancedStealthRotors) "▲" else "▼",
                            color = BrassAccent,
                            fontSize = 12.sp
                        )
                    }
                }

                AnimatedVisibility(visible = showRotorGrid) {
                    Column {
                        if (!isStealthMode) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (uiState.autoMessageKeyEnabled) {
                                    tr(
                                        isFa,
                                        "این کلید پایه را با دوستتان یکی نگه دارید؛ هر پیام کلید تصادفی خودش را می‌سازد.",
                                        "Keep this shared base key the same as your friend; each message uses its own random start key."
                                    )
                                } else {
                                    tr(
                                        isFa,
                                        "فرستنده و گیرنده باید موقعیت شروع یکسانی بگذارند (تب دستگاه تغییر نمی‌کند).",
                                        "Both sender & receiver must use the same start key (doesn't alter live keyboard rotors)."
                                    )
                                },
                                fontSize = 11.sp,
                                color = Color.Gray
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))

                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                if (uiState.model == EnigmaModel.M4) {
                                    CompactPositionStepper(
                                        label = "Greek (${uiState.greekRotorSpec.id})",
                                        position = uiState.decryptStartGreekPosition,
                                        onPositionChanged = onStartGreekPositionChanged
                                    )
                                }
                                val labels = listOf("Left", "Middle", "Right")
                                for (i in 0..2) {
                                    CompactPositionStepper(
                                        label = "${labels[i]} (${uiState.rotorSpecs[i].id})",
                                        position = uiState.decryptStartPositions[i],
                                        onPositionChanged = { onStartPositionChanged(i, it) }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = onResetStartPositions,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("decrypt_reset_start_button")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(tr(isFa, "بازنشانی شروع", "Preset Start"), fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = onSyncCurrentPositions,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("decrypt_sync_current_button")
                            ) {
                                Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(tr(isFa, "کپی از روتور زنده", "Use Live Rotors"), fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // 4. Input Card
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
                        text = if (uiState.messageDirection == MessageDirection.ENCRYPT) {
                            tr(isFa, "متن اصلی برای رمزنگاری", "PLAINTEXT INPUT")
                        } else {
                            tr(isFa, "متن رمزشده برای رمزگشایی", "CIPHERTEXT INPUT")
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = BrassAccent,
                        fontFamily = if (isFa) FontFamily.Default else FontFamily.Monospace
                    )
                    IconButton(
                        onClick = onClear,
                        enabled = uiState.decryptInputText.isNotEmpty(),
                        modifier = Modifier.testTag("decrypt_clear_button")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = tr(isFa, "پاک کردن ورودی", "Clear Input"))
                    }
                }

                // Smart ENIGMA1 key detection banner
                AnimatedVisibility(visible = uiState.detectedKeyPromptCode != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                            .background(BrassAccent.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
                            .border(1.dp, BrassAccent, RoundedCornerShape(8.dp))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = tr(
                                isFa,
                                "کد کلید انیگما (ENIGMA1) شناسایی شد! این پیام نیست، تنظیمات کلید است. اعمال شود؟",
                                "ENIGMA1 key code detected! Apply it as your active machine configuration?"
                            ),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = BrassAccent
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    if (onApplyDetectedKey()) {
                                        onShowToast(tr(isFa, "کلید جدید اعمال شد!", "Key configuration applied!"))
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BrassAccent,
                                    contentColor = Color.Black
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("apply_detected_key_button")
                            ) {
                                Text(tr(isFa, "اعمال کلید", "Apply Key"), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            TextButton(onClick = onDismissDetectedKey) {
                                Text(tr(isFa, "نادیده گرفتن", "Dismiss"), fontSize = 12.sp)
                            }
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (uiState.messageDirection == MessageDirection.DECRYPT) {
                        Button(
                            onClick = onLoadFromTape,
                            enabled = uiState.outputTapeText.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BrassAccent,
                                contentColor = Color.Black
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("decrypt_load_tape_button")
                        ) {
                            Text(tr(isFa, "بارگذاری نوار دستگاه", "Load Output Tape"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            val clip = clipboardManager.getText()?.text
                            if (!clip.isNullOrEmpty()) {
                                onInputChanged(clip)
                            } else {
                                onShowToast(tr(isFa, "کلیپ‌بورد خالی است", "Clipboard is empty"))
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("decrypt_paste_button")
                    ) {
                        Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(tr(isFa, "چسباندن (Paste)", "Paste"), fontSize = 12.sp)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = uiState.decryptInputText,
                    onValueChange = onInputChanged,
                    label = {
                        Text(
                            if (uiState.messageDirection == MessageDirection.ENCRYPT) {
                                when (uiState.messageTextMode) {
                                    MessageTextMode.STEALTH_AES -> tr(isFa, "پیام محرمانه خود را بنویسید (فارسی، انگلیسی، ایموجی)...", "Type secret message (Persian, English, emojis)...")
                                    MessageTextMode.FULL_TEXT -> tr(isFa, "پیام فارسی یا انگلیسی را بنویسید...", "Type Persian or English message...")
                                    MessageTextMode.CLASSIC_AZ -> tr(isFa, "فقط حروف انگلیسی A-Z...", "Type English letters (A-Z)...")
                                }
                            } else {
                                if (uiState.messageTextMode == MessageTextMode.STEALTH_AES) {
                                    tr(isFa, "متن رمزشده ENX1:... را وارد کنید...", "Paste ENX1:... Stealth ciphertext...")
                                } else {
                                    tr(isFa, "متن رمزشده انیگما را وارد کنید...", "Paste Enigma ciphertext...")
                                }
                            }
                        )
                    },
                    placeholder = {
                        Text(
                            if (uiState.messageDirection == MessageDirection.ENCRYPT) {
                                if (uiState.messageTextMode == MessageTextMode.CLASSIC_AZ) {
                                    "e.g. ILBDA MTZQP"
                                } else {
                                    tr(isFa, "سلام! امشب ساعت ۹ قرار داریم", "Hello! Secret meeting at 9 PM")
                                }
                            } else {
                                if (uiState.messageTextMode == MessageTextMode.STEALTH_AES) {
                                    "ENX1:..."
                                } else {
                                    "e.g. ILBDA MTZQP"
                                }
                            }
                        )
                    },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("decrypt_input_field")
                )

                if (uiState.messageTextMode == MessageTextMode.CLASSIC_AZ) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = uiState.decryptPreserveSpaces,
                            onClick = { onPreserveSpacesChanged(true) },
                            label = { Text(tr(isFa, "حفظ فاصله‌ها", "Keep Spaces"), fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BrassAccent,
                                selectedLabelColor = Color.Black
                            )
                        )
                        FilterChip(
                            selected = !uiState.decryptPreserveSpaces,
                            onClick = { onPreserveSpacesChanged(false) },
                            label = { Text(tr(isFa, "فقط حروف A-Z", "Letters A-Z Only"), fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BrassAccent,
                                selectedLabelColor = Color.Black
                            )
                        )
                    }

                    val hasNonAsciiLetters = uiState.decryptInputText.any { ch ->
                        val u = ch.uppercaseChar()
                        u !in 'A'..'Z' && !ch.isWhitespace()
                    }
                    if (hasNonAsciiLetters) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = tr(
                                isFa,
                                "راهنما: برای رمزنگاری متن فارسی یا عدد، مود «امنیت واقعی» یا «فارسی / متن کامل» را انتخاب کنید!",
                                "Tip: Switch to 'Stealth AES-256' or 'Persian / Full Text' mode above for non-English text!"
                            ),
                            fontSize = 11.sp,
                            color = BrassAccent
                        )
                    }
                }
            }
        }

        // 5. Output Card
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
                        text = if (uiState.messageDirection == MessageDirection.ENCRYPT) {
                            tr(isFa, "خروجی رمزشده", "ENCRYPTED OUTPUT")
                        } else {
                            tr(isFa, "پیام رمزگشایی‌شده", "DECRYPTED MESSAGE")
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = BrassAccent,
                        fontFamily = if (isFa) FontFamily.Default else FontFamily.Monospace
                    )
                    IconButton(
                        onClick = onSwapOutputToInput,
                        enabled = uiState.decryptOutputText.isNotEmpty(),
                        modifier = Modifier.testTag("decrypt_swap_button")
                    ) {
                        Icon(Icons.Default.SwapVert, contentDescription = tr(isFa, "تبدیل خروجی به ورودی", "Swap Output to Input"))
                    }
                }

                if (uiState.isStealthProcessing) {
                    LinearProgressIndicator(
                        color = BrassAccent,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                val outputIsLtr = uiState.messageDirection == MessageDirection.ENCRYPT ||
                    uiState.messageTextMode == MessageTextMode.CLASSIC_AZ

                CompositionLocalProvider(
                    LocalLayoutDirection provides if (outputIsLtr) LayoutDirection.Ltr else LocalLayoutDirection.current
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFFFFDD0), RoundedCornerShape(4.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = when {
                                uiState.decryptErrorMessage != null -> uiState.decryptErrorMessage
                                uiState.decryptOutputText.isEmpty() -> tr(isFa, "نتیجه اینجا نمایش داده می‌شود...", "RESULT WILL APPEAR HERE...")
                                else -> uiState.decryptOutputText
                            },
                            color = when {
                                uiState.decryptErrorMessage != null -> MaterialTheme.colorScheme.error
                                uiState.decryptOutputText.isEmpty() -> Color.Gray
                                else -> Color.Black
                            },
                            fontFamily = if (outputIsLtr && uiState.decryptErrorMessage == null) {
                                FontFamily.Monospace
                            } else {
                                FontFamily.Default
                            },
                            fontSize = 15.sp,
                            letterSpacing = if (outputIsLtr) 0.4.sp else 0.sp,
                            modifier = Modifier.testTag("decrypt_output_text")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Clear labeled Copy & Share buttons
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(uiState.decryptOutputText))
                            onShowToast(tr(isFa, "خروجی کپی شد!", "Output copied!"))
                        },
                        enabled = uiState.decryptOutputText.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrassAccent,
                            contentColor = Color.Black
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("decrypt_copy_output_button")
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr(isFa, "کپی خروجی", "Copy Output"), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }

                    OutlinedButton(
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, uiState.decryptOutputText)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share Message"))
                        },
                        enabled = uiState.decryptOutputText.isNotEmpty(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("decrypt_share_output_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr(isFa, "ارسال در پیام‌رسان", "Share"), fontSize = 12.sp)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                val statusLine = if (uiState.messageTextMode == MessageTextMode.STEALTH_AES) {
                    tr(
                        isFa,
                        "مود: Stealth AES-256-GCM (PBKDF2) | کاراکتر خروجی: ${uiState.decryptProcessedLetterCount}",
                        "Mode: Stealth AES-256-GCM (PBKDF2) | Chars: ${uiState.decryptProcessedLetterCount}"
                    )
                } else {
                    val endPosText = if (uiState.model == EnigmaModel.M4) {
                        "${uiState.decryptEndGreekPosition} ${uiState.decryptEndPositions.joinToString(" ")}"
                    } else {
                        uiState.decryptEndPositions.joinToString(" ")
                    }
                    val autoIndicatorInfo = uiState.lastAutoIndicatorText?.let { " | Msg Key: $it" } ?: ""
                    tr(
                        isFa,
                        "تعداد گام: ${uiState.decryptProcessedLetterCount}$autoIndicatorInfo | موقعیت پایان: $endPosText",
                        "Steps: ${uiState.decryptProcessedLetterCount}$autoIndicatorInfo | End: $endPosText"
                    )
                }
                Text(
                    text = statusLine,
                    fontSize = 11.sp,
                    color = Color.Gray,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

@Composable
private fun CompactPositionStepper(
    label: String,
    position: Char,
    onPositionChanged: (Char) -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            fontSize = 10.sp,
            color = Color.Gray,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(4.dp))
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                .border(1.dp, BrassAccent, RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(28.dp)
                    .clickable {
                        onPositionChanged(Alphabet.toChar(Alphabet.toIndex(position) - 1))
                    }
            ) {
                Text("▲", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
            }
            Text(
                text = "$position",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = BrassAccent,
                fontFamily = FontFamily.Monospace
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(28.dp)
                    .clickable {
                        onPositionChanged(Alphabet.toChar(Alphabet.toIndex(position) + 1))
                    }
            ) {
                Text("▼", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}
