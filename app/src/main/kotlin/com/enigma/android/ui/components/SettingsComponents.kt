package com.enigma.android.ui.components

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enigma.android.ui.theme.BrassAccent
import com.enigma.android.viewmodel.EnigmaUiState
import com.enigma.engine.catalog.ReflectorCatalog
import com.enigma.engine.catalog.RotorCatalog
import com.enigma.engine.model.Alphabet
import com.enigma.engine.model.EnigmaModel
import com.enigma.engine.model.PlugboardPair
import com.enigma.engine.model.ReflectorSpec
import com.enigma.engine.model.RotorSpec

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
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                "ROTOR & REFLECTOR CONFIGURATION",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = BrassAccent,
                fontFamily = FontFamily.Monospace
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Reflector: ", fontWeight = FontWeight.Medium, modifier = Modifier.width(86.dp))
                val availableReflectors = if (uiState.model == EnigmaModel.M4) {
                    ReflectorCatalog.thinReflectors
                } else {
                    ReflectorCatalog.standardReflectors
                }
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

            Spacer(modifier = Modifier.height(12.dp))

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
    pairs: List<PlugboardPair>,
    errorMessage: String?,
    onAddPair: (Char, Char) -> Unit,
    onRemovePair: (PlugboardPair) -> Unit,
    onClearAll: () -> Unit
) {
    var char1Input by remember { mutableStateOf("") }
    var char2Input by remember { mutableStateOf("") }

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
                    "STECKERBRETT (PLUGBOARD)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = BrassAccent,
                    fontFamily = FontFamily.Monospace
                )
                if (pairs.isNotEmpty()) {
                    IconButton(
                        onClick = onClearAll,
                        modifier = Modifier.testTag("clear_plugboard_button")
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Clear Plugboard",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (pairs.isEmpty()) {
                Text(
                    "No plugboard cables connected. Add letter pairs below to swap signals.",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            } else {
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

            Spacer(modifier = Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = char1Input,
                    onValueChange = { input ->
                        char1Input = input.filter { it in 'a'..'z' || it in 'A'..'Z' }.take(1).uppercase()
                    },
                    label = { Text("Letter 1", fontSize = 10.sp) },
                    singleLine = true,
                    modifier = Modifier.width(84.dp).testTag("plugboard_input_1")
                )
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedTextField(
                    value = char2Input,
                    onValueChange = { input ->
                        char2Input = input.filter { it in 'a'..'z' || it in 'A'..'Z' }.take(1).uppercase()
                    },
                    label = { Text("Letter 2", fontSize = 10.sp) },
                    singleLine = true,
                    modifier = Modifier.width(84.dp).testTag("plugboard_input_2")
                )
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        if (char1Input.isNotEmpty() && char2Input.isNotEmpty()) {
                            onAddPair(char1Input[0], char2Input[0])
                            char1Input = ""
                            char2Input = ""
                        }
                    },
                    enabled = char1Input.isNotEmpty() && char2Input.isNotEmpty(),
                    modifier = Modifier.testTag("plugboard_connect_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Connect")
                    Text(" Connect")
                }
            }

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(errorMessage, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
            }
        }
    }
}
