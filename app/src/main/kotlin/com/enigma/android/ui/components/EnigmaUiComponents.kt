package com.enigma.android.ui.components

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enigma.android.ui.theme.BrassAccent
import com.enigma.android.ui.theme.LampGold
import com.enigma.android.ui.tr
import com.enigma.android.viewmodel.EnigmaUiState
import com.enigma.engine.model.EnigmaModel
import com.enigma.engine.preset.PresetCatalog

@Composable
fun TopMenuBar(
    uiState: EnigmaUiState,
    onModelSelected: (EnigmaModel) -> Unit,
    onPresetSelected: (String) -> Unit,
    onLanguageToggled: (String) -> Unit
) {
    val isFa = uiState.appLanguage == "FA"
    var presetExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = tr(isFa, "ماشین رمزنگاری انیگما", "ENIGMA MACHINE"),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = BrassAccent,
                        fontFamily = if (isFa) FontFamily.Default else FontFamily.Monospace
                    )
                    Text(
                        text = tr(isFa, "شبیه‌ساز مکانیکی + AES-256", "Mechanical + Stealth AES-256"),
                        fontSize = 10.sp,
                        color = Color.Gray
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    LanguageTogglePill(
                        isFa = isFa,
                        onLanguageToggled = onLanguageToggled
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row {
                            listOf(EnigmaModel.M3, EnigmaModel.M4).forEach { model ->
                                val isSelected = uiState.model == model
                                Button(
                                    onClick = { onModelSelected(model) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isSelected) BrassAccent else MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = if (isSelected) Color.Black else MaterialTheme.colorScheme.onSurface
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .padding(horizontal = 2.dp)
                                        .testTag("model_button_${model.name.lowercase()}")
                                ) {
                                    Text(model.name, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Box {
                val currentPresetName = PresetCatalog.presets.firstOrNull { it.id == uiState.selectedPresetId }?.name
                    ?: tr(isFa, "تنظیمات سفارشی", "Custom Configuration")
                OutlinedButton(
                    onClick = { presetExpanded = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("preset_dropdown_button")
                ) {
                    Text(
                        text = tr(isFa, "پریست تاریخی: $currentPresetName", "Preset: $currentPresetName"),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    Icon(Icons.Default.ArrowDropDown, contentDescription = tr(isFa, "انتخاب پریست", "Select Preset"))
                }

                DropdownMenu(
                    expanded = presetExpanded,
                    onDismissRequest = { presetExpanded = false }
                ) {
                    PresetCatalog.presets.forEach { preset ->
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(preset.name, fontWeight = FontWeight.Bold)
                                    Text(preset.description, fontSize = 11.sp, color = Color.Gray)
                                }
                            },
                            onClick = {
                                presetExpanded = false
                                onPresetSelected(preset.id)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CompactStatusHeader(
    uiState: EnigmaUiState,
    titleFa: String,
    titleEn: String,
    onLanguageToggled: (String) -> Unit
) {
    val isFa = uiState.appLanguage == "FA"
    val activeContact = uiState.savedKeys.firstOrNull { it.id == uiState.activeContactId }
    val presetName = PresetCatalog.presets.firstOrNull { it.id == uiState.selectedPresetId }?.name
    val summary = when {
        activeContact != null -> tr(
            isFa,
            "کلید مخاطب: ${activeContact.name} (${uiState.model.name})",
            "Contact: ${activeContact.name} (${uiState.model.name})"
        )
        presetName != null -> "${uiState.model.name} • $presetName"
        else -> tr(isFa, "${uiState.model.name} • کلید سفارشی", "${uiState.model.name} • Custom Key")
    }

    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr(isFa, titleFa, titleEn),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = BrassAccent
                )
                Text(
                    text = summary,
                    fontSize = 11.sp,
                    color = Color.LightGray,
                    maxLines = 1
                )
            }
            LanguageTogglePill(
                isFa = isFa,
                onLanguageToggled = onLanguageToggled
            )
        }
    }
}

@Composable
fun LanguageTogglePill(
    isFa: Boolean,
    onLanguageToggled: (String) -> Unit
) {
    OutlinedButton(
        onClick = { onLanguageToggled(if (isFa) "EN" else "FA") },
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
        modifier = Modifier.testTag("app_language_toggle")
    ) {
        Icon(Icons.Default.Translate, contentDescription = null, modifier = Modifier.size(15.dp), tint = BrassAccent)
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = if (isFa) "EN" else "فارسی",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = BrassAccent
        )
    }
}

@Composable
fun LiveRotorWindowBar(
    uiState: EnigmaUiState,
    onResetPositions: () -> Unit,
    onStepRotor: (Int, Int) -> Unit,
    onStepGreek: (Int) -> Unit
) {
    val isFa = uiState.appLanguage == "FA"
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr(isFa, "پنجره روتورها", "ROTOR WINDOW"),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = BrassAccent,
                    fontFamily = if (isFa) FontFamily.Default else FontFamily.Monospace
                )
                Text(
                    text = tr(
                        isFa,
                        "رفلکتور: ${uiState.reflectorSpec.id} | پلاگ: ${uiState.plugboardPairs.size}",
                        "Ref: ${uiState.reflectorSpec.id} | Plugs: ${uiState.plugboardPairs.size}"
                    ),
                    fontSize = 11.sp,
                    color = Color.Gray
                )
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (uiState.model == EnigmaModel.M4) {
                        InteractiveRotorWindowCell(
                            specId = uiState.greekRotorSpec.id,
                            position = uiState.greekPosition,
                            onStepUp = { onStepGreek(-1) },
                            onStepDown = { onStepGreek(+1) }
                        )
                    }
                    for (i in 0..2) {
                        InteractiveRotorWindowCell(
                            specId = uiState.rotorSpecs[i].id,
                            position = uiState.positions[i],
                            onStepUp = { onStepRotor(i, -1) },
                            onStepDown = { onStepRotor(i, +1) }
                        )
                    }
                    IconButton(
                        onClick = onResetPositions,
                        modifier = Modifier.testTag("reset_rotors_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = tr(isFa, "بازنشانی روتورها", "Reset Rotor Positions"),
                            tint = BrassAccent
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InteractiveRotorWindowCell(
    specId: String,
    position: Char,
    onStepUp: () -> Unit,
    onStepDown: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.border(1.dp, BrassAccent.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(
                text = specId.take(4),
                fontSize = 9.sp,
                color = Color.Gray,
                fontFamily = FontFamily.Monospace
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(22.dp)
                    .clickable(onClick = onStepUp)
            ) {
                Text("▲", fontSize = 9.sp, color = Color.LightGray)
            }
            AnimatedContent(
                targetState = position,
                transitionSpec = {
                    (slideInVertically(animationSpec = tween(120)) { -it / 2 } + fadeIn(tween(120)))
                        .togetherWith(slideOutVertically(animationSpec = tween(120)) { it / 2 } + fadeOut(tween(120)))
                },
                label = "rotor_letter_anim"
            ) { letter ->
                Text(
                    text = "$letter",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = BrassAccent,
                    fontFamily = FontFamily.Monospace
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(22.dp)
                    .clickable(onClick = onStepDown)
            ) {
                Text("▼", fontSize = 9.sp, color = Color.LightGray)
            }
        }
    }
}

@Composable
fun LampboardAndKeyboardPanel(
    isFa: Boolean,
    litLamp: Char?,
    onKeyPress: (Char) -> Unit,
    onKeyRelease: () -> Unit,
    onQuickTypeText: (String) -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    var quickInput by remember { mutableStateOf("") }
    val keyboardRows = listOf(
        listOf('Q', 'W', 'E', 'R', 'T', 'Z', 'U', 'I', 'O'),
        listOf('A', 'S', 'D', 'F', 'G', 'H', 'J', 'K'),
        listOf('P', 'Y', 'X', 'C', 'V', 'B', 'N', 'M', 'L')
    )

    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = tr(isFa, "صفحه چراغ‌ها (خروجی زنده)", "LAMPBOARD (LIGHT OUTPUT)"),
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = BrassAccent,
                fontFamily = if (isFa) FontFamily.Default else FontFamily.Monospace
            )
            Spacer(modifier = Modifier.height(8.dp))

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val cellPadding = 2.dp
                    val maxSlotWidth = maxWidth / 9
                    val lampSize = minOf(34.dp, maxSlotWidth - cellPadding * 2)
                    val keySize = minOf(36.dp, maxSlotWidth - cellPadding * 2)

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        keyboardRows.forEach { row ->
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                            ) {
                                row.forEach { char ->
                                    val isLit = litLamp == char
                                    val scale by animateFloatAsState(
                                        targetValue = if (isLit) 1.12f else 1.0f,
                                        animationSpec = tween(90),
                                        label = "lamp_scale"
                                    )
                                    val lampModifier = if (isLit) {
                                        Modifier.background(
                                            brush = Brush.radialGradient(
                                                colors = listOf(Color(0xFFFFF8DC), LampGold, Color(0xFFB8860B))
                                            ),
                                            shape = CircleShape
                                        )
                                    } else {
                                        Modifier.background(Color(0xFF282828), CircleShape)
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .padding(horizontal = cellPadding)
                                            .size(lampSize)
                                            .scale(scale)
                                            .shadow(if (isLit) 12.dp else 0.dp, CircleShape, ambientColor = LampGold, spotColor = LampGold)
                                            .clip(CircleShape)
                                            .then(lampModifier)
                                            .border(
                                                width = if (isLit) 2.dp else 1.5.dp,
                                                color = if (isLit) Color.White else Color.DarkGray,
                                                shape = CircleShape
                                            )
                                    ) {
                                        Text(
                                            text = "$char",
                                            color = if (isLit) Color.Black else Color.Gray,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = tr(isFa, "صفحه‌کلید انیگما (ورودی مکانیکی)", "ENIGMA KEYBOARD (INPUT)"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = BrassAccent,
                            fontFamily = if (isFa) FontFamily.Default else FontFamily.Monospace
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        keyboardRows.forEach { row ->
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                            ) {
                                row.forEach { char ->
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .padding(horizontal = cellPadding)
                                            .size(keySize)
                                            .clip(CircleShape)
                                            .background(Color(0xFF1D1D1D))
                                            .border(2.dp, BrassAccent, CircleShape)
                                            .testTag("enigma_key_$char")
                                            .pointerInput(char) {
                                                detectTapGestures(
                                                    onPress = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        onKeyPress(char)
                                                        tryAwaitRelease()
                                                        onKeyRelease()
                                                    }
                                                )
                                            }
                                    ) {
                                        Text(
                                            text = "$char",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = quickInput,
                    onValueChange = { input ->
                        quickInput = input.filter { it in 'a'..'z' || it in 'A'..'Z' }.uppercase()
                    },
                    label = {
                        Text(
                            tr(isFa, "تایپ سریع حروف انگلیسی (A-Z)", "Quick Type (A-Z with phone keyboard)"),
                            fontSize = 11.sp
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_type_input")
                )
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        if (quickInput.isNotEmpty()) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onQuickTypeText(quickInput)
                            quickInput = ""
                        }
                    },
                    enabled = quickInput.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrassAccent,
                        contentColor = Color.Black
                    ),
                    modifier = Modifier.testTag("quick_type_send_button")
                ) {
                    Text(tr(isFa, "تایپ", "Type"), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun OutputTapePanel(
    isFa: Boolean,
    text: String,
    onClear: () -> Unit,
    onSendToDecrypt: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    val formattedText = text.chunked(5).joinToString(" ")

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
                    text = tr(isFa, "نوار خروجی (OUTPUT TAPE)", "OUTPUT TAPE"),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = BrassAccent,
                    fontFamily = if (isFa) FontFamily.Default else FontFamily.Monospace
                )
                Row {
                    IconButton(
                        onClick = onSendToDecrypt,
                        enabled = text.isNotEmpty(),
                        modifier = Modifier.testTag("send_tape_to_decrypt_button")
                    ) {
                        Icon(
                            Icons.Default.LockOpen,
                            contentDescription = tr(isFa, "ارسال به تب پیام برای رمزگشایی", "Send to Message tab"),
                            tint = if (text.isNotEmpty()) BrassAccent else Color.Gray
                        )
                    }
                    IconButton(
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, formattedText)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share Encrypted Tape"))
                        },
                        enabled = text.isNotEmpty(),
                        modifier = Modifier.testTag("share_tape_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = tr(isFa, "اشتراک‌گذاری", "Share Text"))
                    }
                    IconButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(formattedText))
                            onShowToast(tr(isFa, "نوار خروجی کپی شد", "Output tape copied"))
                        },
                        enabled = text.isNotEmpty(),
                        modifier = Modifier.testTag("copy_tape_button")
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = tr(isFa, "کپی", "Copy Text"))
                    }
                    IconButton(
                        onClick = onClear,
                        enabled = text.isNotEmpty(),
                        modifier = Modifier.testTag("clear_tape_button")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = tr(isFa, "پاک کردن", "Clear Tape"))
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFFFFDD0), RoundedCornerShape(4.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = if (formattedText.isEmpty()) {
                            tr(isFa, "حروف تایپ‌شده اینجا چاپ می‌شوند...", "TYPED CHARACTERS WILL APPEAR HERE...")
                        } else {
                            formattedText
                        },
                        color = if (formattedText.isEmpty()) Color.Gray else Color.Black,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 16.sp,
                        letterSpacing = 1.sp
                    )
                }
            }
        }
    }
}

@Composable
fun SignalPathTraceView(uiState: EnigmaUiState) {
    val isFa = uiState.appLanguage == "FA"
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(vertical = 8.dp)
                    .testTag("signal_trace_toggle"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Info, contentDescription = "Trace", tint = BrassAccent)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = tr(isFa, "ردیابی مسیر سیگنال الکتریکی", "ELECTRICAL SIGNAL PATH TRACE"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = BrassAccent,
                        fontFamily = if (isFa) FontFamily.Default else FontFamily.Monospace
                    )
                }
                Text(if (expanded) "▲" else "▼", color = BrassAccent)
            }

            AnimatedVisibility(visible = expanded) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Column(modifier = Modifier.padding(top = 8.dp)) {
                        val trace = uiState.latestTrace
                        if (trace == null) {
                            Text(
                                tr(isFa, "برای مشاهده مسیر جریان، یک کلید روی کیبورد انیگما بزنید.", "Press a key on the keyboard to trace the electrical signal path."),
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        } else {
                            Text(
                                "Signal Trace for Key '${trace.inputChar}' -> Lamp '${trace.outputChar}':",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            trace.steps.forEachIndexed { index, step ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "${index + 1}. ",
                                        fontSize = 11.sp,
                                        color = BrassAccent,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text(
                                        text = step.stage,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.width(110.dp)
                                    )
                                    Text(
                                        text = "-> '${step.character}' ",
                                        fontSize = 11.sp,
                                        color = LampGold,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.width(50.dp)
                                    )
                                    Text(
                                        text = step.description,
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
