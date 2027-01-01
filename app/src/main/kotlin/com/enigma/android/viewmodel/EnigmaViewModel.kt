package com.enigma.android.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.enigma.android.data.ActiveImeConfig
import com.enigma.android.data.InMemoryKeybookStorage
import com.enigma.android.data.KeybookStorage
import com.enigma.android.data.SavedKeyEntry
import com.enigma.android.data.SharedPrefsKeybookStorage
import com.enigma.engine.EnigmaMachine
import com.enigma.engine.catalog.ReflectorCatalog
import com.enigma.engine.catalog.RotorCatalog
import com.enigma.engine.codec.AutoMessageKeyCodec
import com.enigma.engine.codec.EnigmaKeyConfig
import com.enigma.engine.codec.EnigmaTextCodec
import com.enigma.engine.codec.KeyCodec
import com.enigma.engine.codec.StealthCipher
import com.enigma.engine.model.Alphabet
import com.enigma.engine.model.EnigmaModel
import com.enigma.engine.model.Plugboard
import com.enigma.engine.model.PlugboardPair
import com.enigma.engine.model.Reflector
import com.enigma.engine.model.ReflectorSpec
import com.enigma.engine.model.Rotor
import com.enigma.engine.model.RotorSpec
import com.enigma.engine.model.SignalPathTrace
import com.enigma.engine.preset.EnigmaPreset
import com.enigma.engine.preset.PresetCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.security.SecureRandom
import java.util.UUID

enum class MessageDirection {
    ENCRYPT,
    DECRYPT
}

enum class MessageTextMode {
    STEALTH_AES,
    FULL_TEXT,
    CLASSIC_AZ
}

data class EnigmaUiState(
    val model: EnigmaModel = EnigmaModel.M3,
    val selectedPresetId: String? = "wehrmacht_i",
    val reflectorSpec: ReflectorSpec = ReflectorCatalog.REFLECTOR_B,
    val greekRotorSpec: RotorSpec = RotorCatalog.ROTOR_BETA,
    val greekPosition: Char = 'A',
    val greekRing: Int = 1,
    val rotorSpecs: List<RotorSpec> = listOf(RotorCatalog.ROTOR_I, RotorCatalog.ROTOR_II, RotorCatalog.ROTOR_III),
    val positions: List<Char> = listOf('A', 'A', 'A'),
    val ringSettings: List<Int> = listOf(1, 1, 1),
    val plugboardPairs: List<PlugboardPair> = emptyList(),
    val litLamp: Char? = null,
    val outputTapeText: String = "",
    val latestTrace: SignalPathTrace? = null,
    val plugboardErrorMessage: String? = null,
    val decryptInputText: String = "",
    val decryptStartPositions: List<Char> = listOf('A', 'A', 'A'),
    val decryptStartGreekPosition: Char = 'A',
    val decryptPreserveSpaces: Boolean = true,
    val messageDirection: MessageDirection = MessageDirection.DECRYPT,
    val messageTextMode: MessageTextMode = MessageTextMode.FULL_TEXT,
    val stealthPassphrase: String = "",
    val autoMessageKeyEnabled: Boolean = false,
    val lastAutoIndicatorText: String? = null,
    val decryptOutputText: String = "",
    val decryptErrorMessage: String? = null,
    val decryptEndPositions: List<Char> = listOf('A', 'A', 'A'),
    val decryptEndGreekPosition: Char = 'A',
    val decryptProcessedLetterCount: Int = 0,
    val keyCodeStatusMessage: String? = null,
    val isKeyCodeError: Boolean = false,
    val savedKeys: List<SavedKeyEntry> = emptyList(),
    val appLanguage: String = "FA",
    val activeContactId: String? = null,
    val isStealthProcessing: Boolean = false,
    val detectedKeyPromptCode: String? = null
)

class EnigmaViewModel(
    private val keybookStorage: KeybookStorage = InMemoryKeybookStorage()
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        EnigmaUiState(
            savedKeys = keybookStorage.loadEntries(),
            appLanguage = keybookStorage.loadLanguage()
        )
    )
    val uiState: StateFlow<EnigmaUiState> = _uiState.asStateFlow()

    private var machine: EnigmaMachine = EnigmaMachine.createDefaultM3()
    private val secureRandom = SecureRandom()
    private var currentAutoIndicator: String? = null
    private var stealthJob: Job? = null

    init {
        applyPreset(PresetCatalog.WEHRMACHT_I)
    }

    private fun buildMachine(
        state: EnigmaUiState,
        positions: List<Char>,
        greekPosition: Char
    ): EnigmaMachine {
        val ref = Reflector(state.reflectorSpec)
        val left = Rotor(state.rotorSpecs[0], positions[0], state.ringSettings[0])
        val middle = Rotor(state.rotorSpecs[1], positions[1], state.ringSettings[1])
        val right = Rotor(state.rotorSpecs[2], positions[2], state.ringSettings[2])
        val greek = if (state.model == EnigmaModel.M4) {
            Rotor(state.greekRotorSpec, greekPosition, state.greekRing)
        } else null
        val plug = Plugboard(state.plugboardPairs)

        return EnigmaMachine(
            model = state.model,
            reflector = ref,
            greekRotor = greek,
            leftRotor = left,
            middleRotor = middle,
            rightRotor = right,
            plugboard = plug
        )
    }

    private fun rebuildMachine(): EnigmaMachine {
        val state = _uiState.value
        return buildMachine(state, state.positions, state.greekPosition)
    }

    private fun buildKeyConfig(
        state: EnigmaUiState,
        useMessageStartPositions: Boolean
    ): EnigmaKeyConfig {
        return EnigmaKeyConfig(
            model = state.model,
            reflectorSpec = state.reflectorSpec,
            greekRotorSpec = if (state.model == EnigmaModel.M4) state.greekRotorSpec else null,
            greekPosition = if (useMessageStartPositions) state.decryptStartGreekPosition else state.greekPosition,
            greekRing = state.greekRing,
            rotorSpecs = state.rotorSpecs,
            positions = if (useMessageStartPositions) state.decryptStartPositions else state.positions,
            ringSettings = state.ringSettings,
            plugboardPairs = state.plugboardPairs
        )
    }

    private fun syncActiveImeConfig() {
        val state = _uiState.value
        val keyCode = KeyCodec.encode(buildKeyConfig(state, useMessageStartPositions = true))
        keybookStorage.saveActiveConfig(
            ActiveImeConfig(
                keyCode = keyCode,
                passphrase = state.stealthPassphrase,
                modeName = state.messageTextMode.name
            )
        )
    }

    private fun ensureAutoIndicator(model: EnigmaModel): String {
        val neededLen = if (model == EnigmaModel.M4) 4 else 3
        val existing = currentAutoIndicator
        if (existing != null && existing.length == neededLen) {
            return existing
        }
        val generated = buildString(neededLen) {
            repeat(neededLen) {
                append(('A'.code + secureRandom.nextInt(26)).toChar())
            }
        }
        currentAutoIndicator = generated
        return generated
    }

    private fun recomputeMessage() {
        stealthJob?.cancel()
        syncActiveImeConfig()

        val snapshotState = _uiState.value
        val rawInput = snapshotState.decryptInputText
        if (rawInput.isEmpty()) {
            _uiState.update {
                it.copy(
                    decryptOutputText = "",
                    decryptErrorMessage = null,
                    lastAutoIndicatorText = null,
                    decryptEndPositions = it.decryptStartPositions,
                    decryptEndGreekPosition = it.decryptStartGreekPosition,
                    decryptProcessedLetterCount = 0
                )
            }
            return
        }

        if (snapshotState.messageTextMode == MessageTextMode.STEALTH_AES) {
            val baseConfig = buildKeyConfig(snapshotState, useMessageStartPositions = true)
            val pass = snapshotState.stealthPassphrase
            if (pass.length < 4) {
                val isFa = snapshotState.appLanguage == "FA"
                _uiState.update {
                    it.copy(
                        isStealthProcessing = false,
                        decryptOutputText = "",
                        decryptErrorMessage = if (isFa) {
                            "برای مود Stealth AES-256 یک رمز شخصی (حداقل ۴ کاراکتر) وارد کنید."
                        } else {
                            "Enter a secret passphrase (min 4 characters) for Stealth AES-256 mode."
                        },
                        lastAutoIndicatorText = null,
                        decryptProcessedLetterCount = 0
                    )
                }
                return
            }

            _uiState.update { it.copy(isStealthProcessing = true, decryptErrorMessage = null) }
            val direction = snapshotState.messageDirection
            stealthJob = viewModelScope.launch(Dispatchers.Default) {
                val result = if (direction == MessageDirection.ENCRYPT) {
                    StealthCipher.encrypt(rawInput, baseConfig, pass)
                } else {
                    StealthCipher.decrypt(rawInput, baseConfig, pass)
                }
                _uiState.update { current ->
                    if (current.decryptInputText != rawInput ||
                        current.messageTextMode != MessageTextMode.STEALTH_AES ||
                        current.messageDirection != direction
                    ) {
                        return@update current.copy(isStealthProcessing = false)
                    }
                    result.fold(
                        onSuccess = { text ->
                            current.copy(
                                isStealthProcessing = false,
                                decryptOutputText = text,
                                decryptErrorMessage = null,
                                lastAutoIndicatorText = "AES-256-GCM",
                                decryptEndPositions = current.decryptStartPositions,
                                decryptEndGreekPosition = current.decryptStartGreekPosition,
                                decryptProcessedLetterCount = text.length
                            )
                        },
                        onFailure = { err ->
                            val isFa = current.appLanguage == "FA"
                            val friendlyError = if (isFa) {
                                val rawMsg = err.message.orEmpty()
                                when {
                                    rawMsg.contains("ENX1:") -> "متن باید با پیشوند ENX1: شروع شود."
                                    rawMsg.contains("truncated") -> "متن رمزشده ناقص کپی شده یا خراب است."
                                    else -> "رمزگشایی ناموفق بود: کلید انیگما یا رمز شخصی با فرستنده یکسان نیست."
                                }
                            } else {
                                err.message ?: "Stealth AES operation failed."
                            }
                            current.copy(
                                isStealthProcessing = false,
                                decryptOutputText = "",
                                decryptErrorMessage = friendlyError,
                                lastAutoIndicatorText = null,
                                decryptProcessedLetterCount = 0
                            )
                        }
                    )
                }
            }
            return
        }

        _uiState.update { state ->
            if (state.autoMessageKeyEnabled) {
                val baseConfig = buildKeyConfig(state, useMessageStartPositions = true)
                return@update recomputeWithAutoKey(state, baseConfig, rawInput)
            }

            val snapshotMachine = buildMachine(
                state = state,
                positions = state.decryptStartPositions,
                greekPosition = state.decryptStartGreekPosition
            )

            when (state.messageTextMode) {
                MessageTextMode.STEALTH_AES -> state
                MessageTextMode.CLASSIC_AZ -> {
                    val sourceText = if (state.decryptPreserveSpaces) {
                        rawInput
                    } else {
                        rawInput.filter { it.uppercaseChar() in 'A'..'Z' }
                    }
                    var letterCount = 0
                    for (ch in sourceText) {
                        if (ch.uppercaseChar() in 'A'..'Z') letterCount++
                    }
                    val output = snapshotMachine.processText(sourceText)
                    val endPositions = listOf(
                        snapshotMachine.leftRotor.position,
                        snapshotMachine.middleRotor.position,
                        snapshotMachine.rightRotor.position
                    )
                    val endGreek = snapshotMachine.greekRotor?.position ?: state.decryptStartGreekPosition

                    state.copy(
                        decryptOutputText = output,
                        decryptErrorMessage = null,
                        lastAutoIndicatorText = null,
                        decryptEndPositions = endPositions,
                        decryptEndGreekPosition = endGreek,
                        decryptProcessedLetterCount = letterCount
                    )
                }

                MessageTextMode.FULL_TEXT -> {
                    if (state.messageDirection == MessageDirection.ENCRYPT) {
                        val encodedLetters = EnigmaTextCodec.encodeToLetters(rawInput)
                        val cipherRaw = snapshotMachine.processText(encodedLetters)
                        val groupedCipher = cipherRaw.chunked(5).joinToString(" ")
                        val endPositions = listOf(
                            snapshotMachine.leftRotor.position,
                            snapshotMachine.middleRotor.position,
                            snapshotMachine.rightRotor.position
                        )
                        val endGreek = snapshotMachine.greekRotor?.position ?: state.decryptStartGreekPosition

                        state.copy(
                            decryptOutputText = groupedCipher,
                            decryptErrorMessage = null,
                            lastAutoIndicatorText = null,
                            decryptEndPositions = endPositions,
                            decryptEndGreekPosition = endGreek,
                            decryptProcessedLetterCount = encodedLetters.length
                        )
                    } else {
                        val cleanCipher = rawInput.filter { it.uppercaseChar() in 'A'..'Z' }
                        if (cleanCipher.isEmpty()) {
                            return@update state.copy(
                                decryptOutputText = "",
                                decryptErrorMessage = "Enter Enigma ciphertext letters (A-Z) to decrypt.",
                                lastAutoIndicatorText = null,
                                decryptEndPositions = state.decryptStartPositions,
                                decryptEndGreekPosition = state.decryptStartGreekPosition,
                                decryptProcessedLetterCount = 0
                            )
                        }
                        val decryptedLetters = snapshotMachine.processText(cleanCipher)
                        val decodedResult = EnigmaTextCodec.decodeFromLetters(decryptedLetters)
                        val endPositions = listOf(
                            snapshotMachine.leftRotor.position,
                            snapshotMachine.middleRotor.position,
                            snapshotMachine.rightRotor.position
                        )
                        val endGreek = snapshotMachine.greekRotor?.position ?: state.decryptStartGreekPosition

                        decodedResult.fold(
                            onSuccess = { plain ->
                                state.copy(
                                    decryptOutputText = plain,
                                    decryptErrorMessage = null,
                                    lastAutoIndicatorText = null,
                                    decryptEndPositions = endPositions,
                                    decryptEndGreekPosition = endGreek,
                                    decryptProcessedLetterCount = cleanCipher.length
                                )
                            },
                            onFailure = { err ->
                                state.copy(
                                    decryptOutputText = "",
                                    decryptErrorMessage = err.message ?: "Unable to decode message with current key.",
                                    lastAutoIndicatorText = null,
                                    decryptEndPositions = endPositions,
                                    decryptEndGreekPosition = endGreek,
                                    decryptProcessedLetterCount = cleanCipher.length
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    private fun recomputeWithAutoKey(
        state: EnigmaUiState,
        baseConfig: EnigmaKeyConfig,
        rawInput: String
    ): EnigmaUiState {
        return if (state.messageDirection == MessageDirection.ENCRYPT) {
            val plainLetters = when (state.messageTextMode) {
                MessageTextMode.FULL_TEXT -> EnigmaTextCodec.encodeToLetters(rawInput)
                MessageTextMode.CLASSIC_AZ, MessageTextMode.STEALTH_AES ->
                    rawInput.filter { it.uppercaseChar() in 'A'..'Z' }.uppercase()
            }
            if (plainLetters.isEmpty()) {
                return state.copy(
                    decryptOutputText = "",
                    decryptErrorMessage = "Enter letters to encrypt.",
                    lastAutoIndicatorText = null,
                    decryptProcessedLetterCount = 0
                )
            }
            val indicator = ensureAutoIndicator(state.model)
            val enc = AutoMessageKeyCodec.encrypt(baseConfig, plainLetters, fixedIndicatorForTest = indicator)
            val indicatorDisplay = if (state.model == EnigmaModel.M4) {
                "${enc.messageGreekPosition} ${enc.messagePositions.joinToString(" ")}"
            } else {
                enc.messagePositions.joinToString(" ")
            }
            state.copy(
                decryptOutputText = enc.fullCipherLetters.chunked(5).joinToString(" "),
                decryptErrorMessage = null,
                lastAutoIndicatorText = indicatorDisplay,
                decryptEndPositions = enc.endPositions,
                decryptEndGreekPosition = enc.endGreekPosition,
                decryptProcessedLetterCount = enc.fullCipherLetters.length
            )
        } else {
            val cleanCipher = rawInput.filter { it.uppercaseChar() in 'A'..'Z' }.uppercase()
            val decResult = AutoMessageKeyCodec.decrypt(baseConfig, cleanCipher)
            decResult.fold(
                onSuccess = { dec ->
                    val recoveredDisplay = if (state.model == EnigmaModel.M4) {
                        "${dec.recoveredGreekPosition} ${dec.recoveredPositions.joinToString(" ")}"
                    } else {
                        dec.recoveredPositions.joinToString(" ")
                    }
                    when (state.messageTextMode) {
                        MessageTextMode.CLASSIC_AZ, MessageTextMode.STEALTH_AES -> {
                            state.copy(
                                decryptOutputText = dec.plainLetters,
                                decryptErrorMessage = null,
                                lastAutoIndicatorText = recoveredDisplay,
                                decryptEndPositions = dec.endPositions,
                                decryptEndGreekPosition = dec.endGreekPosition,
                                decryptProcessedLetterCount = cleanCipher.length
                            )
                        }
                        MessageTextMode.FULL_TEXT -> {
                            EnigmaTextCodec.decodeFromLetters(dec.plainLetters).fold(
                                onSuccess = { plain ->
                                    state.copy(
                                        decryptOutputText = plain,
                                        decryptErrorMessage = null,
                                        lastAutoIndicatorText = recoveredDisplay,
                                        decryptEndPositions = dec.endPositions,
                                        decryptEndGreekPosition = dec.endGreekPosition,
                                        decryptProcessedLetterCount = cleanCipher.length
                                    )
                                },
                                onFailure = { err ->
                                    state.copy(
                                        decryptOutputText = "",
                                        decryptErrorMessage = err.message ?: "Unable to decode message.",
                                        lastAutoIndicatorText = recoveredDisplay,
                                        decryptEndPositions = dec.endPositions,
                                        decryptEndGreekPosition = dec.endGreekPosition,
                                        decryptProcessedLetterCount = cleanCipher.length
                                    )
                                }
                            )
                        }
                    }
                },
                onFailure = { err ->
                    state.copy(
                        decryptOutputText = "",
                        decryptErrorMessage = err.message ?: "Unable to recover message start key.",
                        lastAutoIndicatorText = null,
                        decryptProcessedLetterCount = cleanCipher.length
                    )
                }
            )
        }
    }

    fun getShareableKeyCode(useMessageStartPositions: Boolean = true): String {
        return KeyCodec.encode(buildKeyConfig(_uiState.value, useMessageStartPositions))
    }

    fun importKeyCode(rawCode: String): Boolean {
        val result = KeyCodec.decode(rawCode)
        return result.fold(
            onSuccess = { config ->
                _uiState.update { current ->
                    current.copy(
                        model = config.model,
                        selectedPresetId = null,
                        activeContactId = null,
                        reflectorSpec = config.reflectorSpec,
                        greekRotorSpec = config.greekRotorSpec ?: current.greekRotorSpec,
                        greekPosition = config.greekPosition,
                        greekRing = config.greekRing,
                        rotorSpecs = config.rotorSpecs,
                        positions = config.positions,
                        ringSettings = config.ringSettings,
                        plugboardPairs = config.plugboardPairs,
                        litLamp = null,
                        latestTrace = null,
                        plugboardErrorMessage = null,
                        decryptStartPositions = config.positions,
                        decryptStartGreekPosition = config.greekPosition,
                        keyCodeStatusMessage = "Key imported: ${config.model.name} (${config.positions.joinToString("")})",
                        isKeyCodeError = false
                    )
                }
                machine = rebuildMachine()
                recomputeMessage()
                true
            },
            onFailure = { err ->
                _uiState.update {
                    it.copy(
                        keyCodeStatusMessage = err.message ?: "Invalid Key Code",
                        isKeyCodeError = true
                    )
                }
                false
            }
        )
    }

    fun saveCurrentKeyToKeybook(contactName: String, savePassphrase: Boolean = true): Boolean {
        val trimmed = contactName.trim()
        if (trimmed.isEmpty()) {
            _uiState.update {
                it.copy(keyCodeStatusMessage = "Please enter a name for this key.", isKeyCodeError = true)
            }
            return false
        }
        val state = _uiState.value
        val code = getShareableKeyCode(useMessageStartPositions = true)
        val entry = SavedKeyEntry(
            id = UUID.randomUUID().toString(),
            name = trimmed,
            keyCode = code,
            passphrase = if (savePassphrase) state.stealthPassphrase else "",
            preferredMode = state.messageTextMode.name
        )
        val updated = state.savedKeys.filterNot { it.name.equals(trimmed, ignoreCase = true) } + entry
        keybookStorage.saveEntries(updated)
        _uiState.update {
            it.copy(
                savedKeys = updated,
                activeContactId = entry.id,
                keyCodeStatusMessage = "Saved key for '$trimmed'",
                isKeyCodeError = false
            )
        }
        return true
    }

    fun applySavedKey(entry: SavedKeyEntry) {
        if (importKeyCode(entry.keyCode)) {
            val preferred = MessageTextMode.entries.firstOrNull { it.name == entry.preferredMode }
                ?: _uiState.value.messageTextMode
            _uiState.update {
                it.copy(
                    activeContactId = entry.id,
                    stealthPassphrase = if (entry.passphrase.isNotEmpty()) entry.passphrase else it.stealthPassphrase,
                    messageTextMode = preferred,
                    keyCodeStatusMessage = "Loaded key '${entry.name}'",
                    isKeyCodeError = false
                )
            }
            recomputeMessage()
        }
    }

    fun deleteSavedKey(entry: SavedKeyEntry) {
        val updated = _uiState.value.savedKeys.filterNot { it.id == entry.id }
        keybookStorage.saveEntries(updated)
        _uiState.update { current ->
            current.copy(
                savedKeys = updated,
                activeContactId = if (current.activeContactId == entry.id) null else current.activeContactId
            )
        }
    }

    fun clearKeyCodeStatus() {
        _uiState.update { it.copy(keyCodeStatusMessage = null, isKeyCodeError = false) }
    }

    fun updateStealthPassphrase(passphrase: String) {
        _uiState.update { it.copy(stealthPassphrase = passphrase) }
        recomputeMessage()
    }

    fun generateStrongPassphrase(): String {
        val words = listOf(
            "Atlas", "Kobra", "Sahara", "Parsa", "Simorgh", "Damavand",
            "Orion", "Noor", "Phoenix", "Caspian", "Vega", "Cygnus"
        )
        val w1 = words[secureRandom.nextInt(words.size)]
        val w2 = words[secureRandom.nextInt(words.size)]
        val digits = 100 + secureRandom.nextInt(900)
        val suffix = ('A'.code + secureRandom.nextInt(26)).toChar()
        val generated = "$w1-$digits-$w2-$suffix"
        updateStealthPassphrase(generated)
        return generated
    }

    fun setAppLanguage(language: String) {
        val normalized = if (language == "EN") "EN" else "FA"
        keybookStorage.saveLanguage(normalized)
        _uiState.update { it.copy(appLanguage = normalized) }
        recomputeMessage()
    }

    fun stepLiveRotor(index: Int, delta: Int) {
        val currentPos = _uiState.value.positions[index]
        val nextPos = Alphabet.toChar(Alphabet.toIndex(currentPos) + delta)
        setRotorPosition(index, nextPos)
    }

    fun stepLiveGreekRotor(delta: Int) {
        val currentPos = _uiState.value.greekPosition
        val nextPos = Alphabet.toChar(Alphabet.toIndex(currentPos) + delta)
        setGreekPosition(nextPos)
    }

    fun selectModel(model: EnigmaModel) {
        if (_uiState.value.model == model) return
        _uiState.update { current ->
            val refSpec = if (model == EnigmaModel.M4) ReflectorCatalog.REFLECTOR_B_THIN else ReflectorCatalog.REFLECTOR_B
            current.copy(
                model = model,
                selectedPresetId = null,
                reflectorSpec = refSpec
            )
        }
        currentAutoIndicator = null
        machine = rebuildMachine()
        recomputeMessage()
    }

    fun applyPreset(preset: EnigmaPreset) {
        _uiState.update { current ->
            current.copy(
                model = preset.model,
                selectedPresetId = preset.id,
                activeContactId = null,
                reflectorSpec = preset.reflectorSpec,
                greekRotorSpec = preset.greekRotorSpec ?: RotorCatalog.ROTOR_BETA,
                greekPosition = preset.greekRotorPosition,
                greekRing = preset.greekRotorRing,
                rotorSpecs = preset.rotorSpecs,
                positions = preset.positions,
                ringSettings = preset.ringSettings,
                plugboardPairs = preset.plugboardPairs,
                litLamp = null,
                latestTrace = null,
                plugboardErrorMessage = null,
                keyCodeStatusMessage = null,
                isKeyCodeError = false,
                decryptStartPositions = preset.positions,
                decryptStartGreekPosition = preset.greekRotorPosition
            )
        }
        machine = rebuildMachine()
        recomputeMessage()
    }

    fun setReflector(reflectorSpec: ReflectorSpec) {
        _uiState.update { it.copy(reflectorSpec = reflectorSpec, selectedPresetId = null) }
        machine = rebuildMachine()
        recomputeMessage()
    }

    fun setRotorSpec(index: Int, spec: RotorSpec) {
        _uiState.update { current ->
            val updatedSpecs = current.rotorSpecs.toMutableList()
            updatedSpecs[index] = spec
            current.copy(rotorSpecs = updatedSpecs, selectedPresetId = null)
        }
        machine = rebuildMachine()
        recomputeMessage()
    }

    fun setGreekRotorSpec(spec: RotorSpec) {
        _uiState.update { it.copy(greekRotorSpec = spec, selectedPresetId = null) }
        machine = rebuildMachine()
        recomputeMessage()
    }

    fun setRotorPosition(index: Int, position: Char) {
        _uiState.update { current ->
            val updatedPositions = current.positions.toMutableList()
            updatedPositions[index] = position.uppercaseChar()
            current.copy(positions = updatedPositions, selectedPresetId = null)
        }
        machine = rebuildMachine()
    }

    fun setGreekPosition(position: Char) {
        _uiState.update { it.copy(greekPosition = position.uppercaseChar(), selectedPresetId = null) }
        machine = rebuildMachine()
    }

    fun resetMachinePositions() {
        val presetId = _uiState.value.selectedPresetId
        val preset = presetId?.let { id -> PresetCatalog.presets.firstOrNull { it.id == id } }
        val targetPositions = preset?.positions ?: listOf('A', 'A', 'A')
        val targetGreek = preset?.greekRotorPosition ?: 'A'
        _uiState.update { current ->
            current.copy(
                positions = targetPositions,
                greekPosition = targetGreek,
                litLamp = null,
                latestTrace = null
            )
        }
        machine = rebuildMachine()
    }

    fun setRingSetting(index: Int, ring: Int) {
        _uiState.update { current ->
            val updatedRings = current.ringSettings.toMutableList()
            updatedRings[index] = ring
            current.copy(ringSettings = updatedRings, selectedPresetId = null)
        }
        machine = rebuildMachine()
        recomputeMessage()
    }

    fun setGreekRing(ring: Int) {
        _uiState.update { it.copy(greekRing = ring, selectedPresetId = null) }
        machine = rebuildMachine()
        recomputeMessage()
    }

    fun addPlugboardPair(char1: Char, char2: Char) {
        val c1 = char1.uppercaseChar()
        val c2 = char2.uppercaseChar()
        if (c1 !in 'A'..'Z' || c2 !in 'A'..'Z') {
            _uiState.update { it.copy(plugboardErrorMessage = "Plugboard letters must be A-Z") }
            return
        }
        if (c1 == c2) {
            _uiState.update { it.copy(plugboardErrorMessage = "Cannot connect character to itself: $c1") }
            return
        }

        val currentPairs = _uiState.value.plugboardPairs
        val used = currentPairs.flatMap { listOf(it.first, it.second) }.toSet()
        if (used.contains(c1) || used.contains(c2)) {
            _uiState.update { it.copy(plugboardErrorMessage = "Character $c1 or $c2 is already connected") }
            return
        }

        val newPairs = currentPairs + PlugboardPair(c1, c2)
        _uiState.update {
            it.copy(
                plugboardPairs = newPairs,
                selectedPresetId = null,
                plugboardErrorMessage = null
            )
        }
        machine = rebuildMachine()
        recomputeMessage()
    }

    fun removePlugboardPair(pair: PlugboardPair) {
        _uiState.update { current ->
            val updated = current.plugboardPairs.filterNot { it.first == pair.first && it.second == pair.second }
            current.copy(plugboardPairs = updated, selectedPresetId = null, plugboardErrorMessage = null)
        }
        machine = rebuildMachine()
        recomputeMessage()
    }

    fun clearPlugboard() {
        _uiState.update { it.copy(plugboardPairs = emptyList(), selectedPresetId = null, plugboardErrorMessage = null) }
        machine = rebuildMachine()
        recomputeMessage()
    }

    fun onKeyPress(char: Char) {
        val upper = char.uppercaseChar()
        if (upper !in 'A'..'Z') return

        val trace = machine.processWithTrace(upper)

        val newGreekPos = machine.greekRotor?.position ?: _uiState.value.greekPosition
        val newPositions = listOf(
            machine.leftRotor.position,
            machine.middleRotor.position,
            machine.rightRotor.position
        )

        _uiState.update { current ->
            current.copy(
                greekPosition = newGreekPos,
                positions = newPositions,
                litLamp = trace.outputChar,
                outputTapeText = current.outputTapeText + trace.outputChar,
                latestTrace = trace
            )
        }
    }

    fun onKeyRelease() {
        _uiState.update { it.copy(litLamp = null) }
    }

    fun onQuickTypeText(text: String) {
        val letters = text.filter { it.uppercaseChar() in 'A'..'Z' }.map { it.uppercaseChar() }
        if (letters.isEmpty()) return

        var lastTrace: SignalPathTrace? = null
        val appended = StringBuilder()
        for (ch in letters) {
            val trace = machine.processWithTrace(ch)
            appended.append(trace.outputChar)
            lastTrace = trace
        }

        val newGreekPos = machine.greekRotor?.position ?: _uiState.value.greekPosition
        val newPositions = listOf(
            machine.leftRotor.position,
            machine.middleRotor.position,
            machine.rightRotor.position
        )

        _uiState.update { current ->
            current.copy(
                greekPosition = newGreekPos,
                positions = newPositions,
                litLamp = lastTrace?.outputChar,
                outputTapeText = current.outputTapeText + appended.toString(),
                latestTrace = lastTrace ?: current.latestTrace
            )
        }
    }

    fun clearTape() {
        _uiState.update { it.copy(outputTapeText = "", latestTrace = null, litLamp = null) }
    }

    fun updateDecryptInput(text: String) {
        val trimmed = text.trim()
        val isEnigmaKey = trimmed.startsWith("ENIGMA1:") && KeyCodec.decode(trimmed).isSuccess
        _uiState.update {
            it.copy(
                decryptInputText = text,
                detectedKeyPromptCode = if (isEnigmaKey) trimmed else null
            )
        }
        if (trimmed.startsWith("ENX1:") &&
            (_uiState.value.messageDirection != MessageDirection.DECRYPT ||
                _uiState.value.messageTextMode != MessageTextMode.STEALTH_AES)
        ) {
            _uiState.update {
                it.copy(
                    messageDirection = MessageDirection.DECRYPT,
                    messageTextMode = MessageTextMode.STEALTH_AES
                )
            }
        }
        recomputeMessage()
    }

    fun applyDetectedKeyFromInput(): Boolean {
        val code = _uiState.value.detectedKeyPromptCode ?: return false
        val applied = importKeyCode(code)
        if (applied) {
            _uiState.update {
                it.copy(
                    decryptInputText = "",
                    detectedKeyPromptCode = null
                )
            }
            recomputeMessage()
        }
        return applied
    }

    fun dismissDetectedKeyPrompt() {
        _uiState.update { it.copy(detectedKeyPromptCode = null) }
    }

    fun setMessageDirection(direction: MessageDirection) {
        _uiState.update { it.copy(messageDirection = direction) }
        recomputeMessage()
    }

    fun setMessageTextMode(mode: MessageTextMode) {
        _uiState.update { it.copy(messageTextMode = mode) }
        recomputeMessage()
    }

    fun setAutoMessageKeyEnabled(enabled: Boolean) {
        if (enabled && currentAutoIndicator == null) {
            ensureAutoIndicator(_uiState.value.model)
        }
        _uiState.update { it.copy(autoMessageKeyEnabled = enabled) }
        recomputeMessage()
    }

    fun regenerateAutoMessageKey() {
        currentAutoIndicator = null
        ensureAutoIndicator(_uiState.value.model)
        recomputeMessage()
    }

    fun swapOutputToDecrypt() {
        val currentOutput = _uiState.value.decryptOutputText
        if (currentOutput.isBlank()) return
        val nextDirection = if (_uiState.value.messageDirection == MessageDirection.ENCRYPT) {
            MessageDirection.DECRYPT
        } else {
            MessageDirection.ENCRYPT
        }
        _uiState.update {
            it.copy(
                decryptInputText = currentOutput,
                messageDirection = nextDirection
            )
        }
        recomputeMessage()
    }

    fun setDecryptStartPosition(index: Int, position: Char) {
        _uiState.update { current ->
            val updated = current.decryptStartPositions.toMutableList()
            updated[index] = position.uppercaseChar()
            current.copy(decryptStartPositions = updated)
        }
        recomputeMessage()
    }

    fun setDecryptStartGreekPosition(position: Char) {
        _uiState.update { it.copy(decryptStartGreekPosition = position.uppercaseChar()) }
        recomputeMessage()
    }

    fun syncDecryptKeyFromCurrentMachine() {
        _uiState.update { current ->
            current.copy(
                decryptStartPositions = current.positions,
                decryptStartGreekPosition = current.greekPosition
            )
        }
        recomputeMessage()
    }

    fun resetDecryptStartPositions() {
        val presetId = _uiState.value.selectedPresetId
        val preset = presetId?.let { id -> PresetCatalog.presets.firstOrNull { it.id == id } }
        val targetPositions = preset?.positions ?: listOf('A', 'A', 'A')
        val targetGreek = preset?.greekRotorPosition ?: 'A'
        _uiState.update {
            it.copy(
                decryptStartPositions = targetPositions,
                decryptStartGreekPosition = targetGreek
            )
        }
        recomputeMessage()
    }

    fun loadOutputTapeIntoDecrypt() {
        val formattedTape = _uiState.value.outputTapeText.chunked(5).joinToString(" ")
        _uiState.update {
            it.copy(
                decryptInputText = formattedTape,
                messageTextMode = MessageTextMode.CLASSIC_AZ,
                messageDirection = MessageDirection.DECRYPT
            )
        }
        recomputeMessage()
    }

    fun toggleDecryptPreserveSpaces(preserve: Boolean) {
        _uiState.update { it.copy(decryptPreserveSpaces = preserve) }
        recomputeMessage()
    }

    fun clearDecrypt() {
        _uiState.update { it.copy(decryptInputText = "") }
        recomputeMessage()
    }

    companion object {
        fun provideFactory(context: Context): ViewModelProvider.Factory {
            val appContext = context.applicationContext
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return EnigmaViewModel(SharedPrefsKeybookStorage(appContext)) as T
                }
            }
        }
    }
}
