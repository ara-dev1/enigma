package com.enigma.android.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enigma.android.ui.theme.BrassAccent
import com.enigma.android.ui.theme.LampGold
import com.enigma.android.viewmodel.EnigmaUiState
import com.enigma.engine.model.EnigmaModel
import com.enigma.engine.preset.PresetCatalog

@Composable
fun TopMenuBar(
    uiState: EnigmaUiState,
    onModelSelected: (EnigmaModel) -> Unit,
    onPresetSelected: (String) -> Unit
) {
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
                Text(
                    text = "ENIGMA MACHINE",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = BrassAccent,
                    fontFamily = FontFamily.Monospace
                )

                Row {
                    listOf(EnigmaModel.M3, EnigmaModel.M4).forEach { model ->
                        val isSelected = uiState.model == model
                        Button(
                            onClick = { onModelSelected(model) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSelected) BrassAccent else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (isSelected) Color.Black else MaterialTheme.colorScheme.onSurface
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier
                                .padding(horizontal = 2.dp)
                                .testTag("model_button_${model.name.lowercase()}")
                        ) {
                            Text(model.name, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Box {
                val currentPresetName = PresetCatalog.presets.firstOrNull { it.id == uiState.selectedPresetId }?.name
                    ?: "Custom Configuration"
                OutlinedButton(
                    onClick = { presetExpanded = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("preset_dropdown_button")
                ) {
                    Text(
                        "Preset: $currentPresetName",
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    Icon(Icons.Default.ArrowDropDown, contentDescription = "Select Preset")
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
fun LiveRotorWindowBar(
    uiState: EnigmaUiState,
    onResetPositions: () -> Unit
) {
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
            Column {
                Text(
                    text = "ROTOR WINDOW",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = BrassAccent,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "Ref: ${uiState.reflectorSpec.id} | Plugs: ${uiState.plugboardPairs.size}",
                    fontSize = 11.sp,
                    color = Color.Gray
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (uiState.model == EnigmaModel.M4) {
                    RotorWindowCell(
                        specId = uiState.greekRotorSpec.id,
                        position = uiState.greekPosition
                    )
                }
                for (i in 0..2) {
                    RotorWindowCell(
                        specId = uiState.rotorSpecs[i].id,
                        position = uiState.positions[i]
                    )
                }
                IconButton(
                    onClick = onResetPositions,
                    modifier = Modifier.testTag("reset_rotors_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Reset Rotor Positions",
                        tint = BrassAccent
                    )
                }
            }
        }
    }
}

@Composable
private fun RotorWindowCell(specId: String, position: Char) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.border(1.dp, BrassAccent.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(
                text = specId.take(4),
                fontSize = 9.sp,
                color = Color.Gray,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = "$position",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = BrassAccent,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Composable
fun LampboardAndKeyboardPanel(
    litLamp: Char?,
    onKeyPress: (Char) -> Unit,
    onKeyRelease: () -> Unit
) {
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
                "LAMPBOARD (LIGHT OUTPUT)",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = BrassAccent,
                fontFamily = FontFamily.Monospace
            )
            Spacer(modifier = Modifier.height(8.dp))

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
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .padding(horizontal = cellPadding)
                                        .size(lampSize)
                                        .clip(CircleShape)
                                        .background(if (isLit) LampGold else Color(0xFF2B2B2B))
                                        .shadow(if (isLit) 8.dp else 0.dp, CircleShape)
                                        .border(
                                            width = 2.dp,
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

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        "ENIGMA KEYBOARD (INPUT)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = BrassAccent,
                        fontFamily = FontFamily.Monospace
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
                                        .background(Color(0xFF1E1E1E))
                                        .border(2.dp, BrassAccent, CircleShape)
                                        .testTag("enigma_key_$char")
                                        .pointerInput(char) {
                                            detectTapGestures(
                                                onPress = {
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
    }
}

@Composable
fun OutputTapePanel(
    text: String,
    onClear: () -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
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
                    "OUTPUT TAPE",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = BrassAccent,
                    fontFamily = FontFamily.Monospace
                )
                Row {
                    IconButton(
                        onClick = { clipboardManager.setText(AnnotatedString(formattedText)) },
                        enabled = text.isNotEmpty(),
                        modifier = Modifier.testTag("copy_tape_button")
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy Text")
                    }
                    IconButton(
                        onClick = onClear,
                        enabled = text.isNotEmpty(),
                        modifier = Modifier.testTag("clear_tape_button")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Clear Tape")
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFFFFDD0), RoundedCornerShape(4.dp))
                    .padding(12.dp)
            ) {
                Text(
                    text = if (formattedText.isEmpty()) "TYPED CHARACTERS WILL APPEAR HERE..." else formattedText,
                    color = if (formattedText.isEmpty()) Color.Gray else Color.Black,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 16.sp,
                    letterSpacing = 1.sp
                )
            }
        }
    }
}

@Composable
fun SignalPathTraceView(uiState: EnigmaUiState) {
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
                        "ELECTRICAL SIGNAL PATH TRACE",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = BrassAccent,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Text(if (expanded) "▲" else "▼", color = BrassAccent)
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 8.dp)) {
                    val trace = uiState.latestTrace
                    if (trace == null) {
                        Text(
                            "Press a key on the keyboard to trace the electrical signal path.",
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
