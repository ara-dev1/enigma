package com.enigma.android.ui.components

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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enigma.android.ui.theme.BrassAccent
import com.enigma.android.viewmodel.EnigmaUiState
import com.enigma.engine.model.Alphabet
import com.enigma.engine.model.EnigmaModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DecryptScreen(
    uiState: EnigmaUiState,
    onInputChanged: (String) -> Unit,
    onStartPositionChanged: (Int, Char) -> Unit,
    onStartGreekPositionChanged: (Char) -> Unit,
    onSyncCurrentPositions: () -> Unit,
    onResetStartPositions: () -> Unit,
    onLoadFromTape: () -> Unit,
    onPreserveSpacesChanged: (Boolean) -> Unit,
    onClear: () -> Unit
) {
    val clipboardManager = LocalClipboardManager.current

    Column(modifier = Modifier.fillMaxWidth()) {
        // Active Key Summary + Info Banner
        Card(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LockOpen, contentDescription = null, tint = BrassAccent)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "MESSAGE DECRYPTOR & TRANSLATOR",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = BrassAccent,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Enigma is symmetric: set the exact same Model, Reflector, Rotors, Ring Settings, Plugboard, and Starting Rotor Positions used before encryption.",
                    fontSize = 12.sp,
                    color = Color.LightGray
                )
                Spacer(modifier = Modifier.height(6.dp))
                val rotorSummary = if (uiState.model == EnigmaModel.M4) {
                    "${uiState.greekRotorSpec.id}-${uiState.rotorSpecs.joinToString("-") { it.id }}"
                } else {
                    uiState.rotorSpecs.joinToString("-") { it.id }
                }
                val ringSummary = if (uiState.model == EnigmaModel.M4) {
                    "${uiState.greekRing}-${uiState.ringSettings.joinToString("-")}"
                } else {
                    uiState.ringSettings.joinToString("-")
                }
                Text(
                    text = "Active Key: ${uiState.model.name} | Ref ${uiState.reflectorSpec.id} | Rotors $rotorSummary | Rings $ringSummary | Plugs ${uiState.plugboardPairs.size}",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = BrassAccent
                )
            }
        }

        // Starting Rotor Positions (Grundstellung)
        Card(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "STARTING ROTOR POSITIONS (START KEY)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = BrassAccent,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Set the rotor letters at the start of the message (this won't alter your live keyboard rotors).",
                    fontSize = 11.sp,
                    color = Color.Gray
                )
                Spacer(modifier = Modifier.height(10.dp))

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
                        Text("Preset Start", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onSyncCurrentPositions,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("decrypt_sync_current_button")
                    ) {
                        Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Use Live Rotors", fontSize = 12.sp)
                    }
                }
            }
        }

        // Ciphertext Input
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
                        text = "ENCRYPTED / INPUT MESSAGE",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = BrassAccent,
                        fontFamily = FontFamily.Monospace
                    )
                    IconButton(
                        onClick = onClear,
                        enabled = uiState.decryptInputText.isNotEmpty(),
                        modifier = Modifier.testTag("decrypt_clear_button")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Clear Input")
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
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
                        Text("Load Output Tape", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            val clip = clipboardManager.getText()?.text
                            if (!clip.isNullOrEmpty()) {
                                onInputChanged(clip)
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("decrypt_paste_button")
                    ) {
                        Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Paste", fontSize = 12.sp)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = uiState.decryptInputText,
                    onValueChange = onInputChanged,
                    label = { Text("Paste ciphertext (or plaintext to encrypt)") },
                    placeholder = { Text("e.g. ILBDA MTZQP") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("decrypt_input_field")
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = uiState.decryptPreserveSpaces,
                        onClick = { onPreserveSpacesChanged(true) },
                        label = { Text("Keep Spaces", fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrassAccent,
                            selectedLabelColor = Color.Black
                        )
                    )
                    FilterChip(
                        selected = !uiState.decryptPreserveSpaces,
                        onClick = { onPreserveSpacesChanged(false) },
                        label = { Text("Letters A-Z Only", fontSize = 12.sp) },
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
                        text = "Note: Enigma only transforms English letters (A–Z). Numbers, punctuation, or non-Latin characters pass through unchanged without stepping rotors.",
                        fontSize = 11.sp,
                        color = BrassAccent.copy(alpha = 0.9f)
                    )
                }
            }
        }

        // Decrypted Output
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
                        text = "DECRYPTED / TRANSLATED OUTPUT",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = BrassAccent,
                        fontFamily = FontFamily.Monospace
                    )
                    IconButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(uiState.decryptOutputText))
                        },
                        enabled = uiState.decryptOutputText.isNotEmpty(),
                        modifier = Modifier.testTag("decrypt_copy_output_button")
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy Translated Output")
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
                        text = if (uiState.decryptOutputText.isEmpty()) {
                            "TRANSLATED MESSAGE WILL APPEAR HERE..."
                        } else {
                            uiState.decryptOutputText
                        },
                        color = if (uiState.decryptOutputText.isEmpty()) Color.Gray else Color.Black,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 16.sp,
                        letterSpacing = 1.sp,
                        modifier = Modifier.testTag("decrypt_output_text")
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                val endPosText = if (uiState.model == EnigmaModel.M4) {
                    "${uiState.decryptEndGreekPosition} ${uiState.decryptEndPositions.joinToString(" ")}"
                } else {
                    uiState.decryptEndPositions.joinToString(" ")
                }
                Text(
                    text = "Letters processed: ${uiState.decryptProcessedLetterCount} | End Rotor Position: $endPosText",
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
