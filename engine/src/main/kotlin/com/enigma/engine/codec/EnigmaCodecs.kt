package com.enigma.engine.codec

import com.enigma.engine.catalog.ReflectorCatalog
import com.enigma.engine.catalog.RotorCatalog
import com.enigma.engine.model.EnigmaModel
import com.enigma.engine.model.Plugboard
import com.enigma.engine.model.PlugboardPair
import com.enigma.engine.model.ReflectorSpec
import com.enigma.engine.model.RotorSpec
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction

data class EnigmaKeyConfig(
    val model: EnigmaModel,
    val reflectorSpec: ReflectorSpec,
    val greekRotorSpec: RotorSpec?,
    val greekPosition: Char,
    val greekRing: Int,
    val rotorSpecs: List<RotorSpec>,
    val positions: List<Char>,
    val ringSettings: List<Int>,
    val plugboardPairs: List<PlugboardPair>
)

/**
 * Encodes and decodes a complete Enigma configuration into a compact shareable Key Code string.
 * Format: ENIGMA1:<MODEL>:<REFLECTOR>:<GREEK_OR_DASH>:<R1>-<R2>-<R3>:<P1><P2><P3>:<RING1>-<RING2>-<RING3>:<PLUGS_OR_DASH>
 */
object KeyCodec {
    private const val PREFIX = "ENIGMA1"

    fun encode(config: EnigmaKeyConfig): String {
        val greekPart = if (config.model == EnigmaModel.M4) {
            val gSpec = config.greekRotorSpec ?: RotorCatalog.ROTOR_BETA
            "${gSpec.id},${config.greekPosition.uppercaseChar()},${config.greekRing}"
        } else {
            "-"
        }
        val rotorsPart = config.rotorSpecs.joinToString("-") { it.id }
        val posPart = config.positions.joinToString("") { it.uppercaseChar().toString() }
        val ringsPart = config.ringSettings.joinToString("-")
        val plugsPart = if (config.plugboardPairs.isEmpty()) {
            "-"
        } else {
            config.plugboardPairs.joinToString(",") { "${it.first}${it.second}" }
        }

        return listOf(
            PREFIX,
            config.model.name,
            config.reflectorSpec.id,
            greekPart,
            rotorsPart,
            posPart,
            ringsPart,
            plugsPart
        ).joinToString(":")
    }

    fun decode(rawCode: String): Result<EnigmaKeyConfig> = runCatching {
        val cleaned = rawCode.trim()
        val parts = cleaned.split(":")
        require(parts.size == 8 && parts[0].equals(PREFIX, ignoreCase = true)) {
            "Invalid Key Code format. Expected code starting with $PREFIX:"
        }

        val model = EnigmaModel.entries.firstOrNull { it.name.equals(parts[1], ignoreCase = true) }
            ?: throw IllegalArgumentException("Unknown Enigma model: ${parts[1]}")

        val reflectorSpec = ReflectorCatalog.getById(parts[2])
        if (model == EnigmaModel.M4) {
            require(reflectorSpec.isThin) { "M4 model requires a thin reflector (B_THIN or C_THIN)" }
        } else {
            require(!reflectorSpec.isThin) { "M3 model requires a standard reflector (A, B, or C)" }
        }

        val greekSpec: RotorSpec?
        val greekPos: Char
        val greekRing: Int
        if (model == EnigmaModel.M4) {
            val greekTokens = parts[3].split(",")
            require(greekTokens.size == 3) { "Invalid Greek rotor section for M4" }
            greekSpec = RotorCatalog.getById(greekTokens[0])
            require(greekSpec.isThin) { "M4 Greek rotor must be BETA or GAMMA" }
            greekPos = parseLetter(greekTokens[1], "Greek position")
            greekRing = parseRing(greekTokens[2], "Greek ring")
        } else {
            greekSpec = null
            greekPos = 'A'
            greekRing = 1
        }

        val rotorTokens = parts[4].split("-")
        require(rotorTokens.size == 3) { "Expected 3 standard rotors separated by '-'" }
        val rotorSpecs = rotorTokens.map { specId ->
            RotorCatalog.getById(specId).also {
                require(!it.isThin) { "Standard rotor slot cannot use thin rotor ${it.id}" }
            }
        }

        val posRaw = parts[5].trim().uppercase()
        require(posRaw.length == 3 && posRaw.all { it in 'A'..'Z' }) {
            "Expected 3 position letters (A-Z), got '${parts[5]}'"
        }
        val positions = posRaw.toList()

        val ringTokens = parts[6].split("-")
        require(ringTokens.size == 3) { "Expected 3 ring settings separated by '-'" }
        val ringSettings = ringTokens.map { parseRing(it, "Ring setting") }

        val plugboardPairs = if (parts[7] == "-" || parts[7].isBlank()) {
            emptyList()
        } else {
            parts[7].split(",").map { pairStr ->
                val p = pairStr.trim().uppercase()
                require(p.length == 2 && p[0] in 'A'..'Z' && p[1] in 'A'..'Z') {
                    "Invalid plugboard pair '$pairStr'"
                }
                PlugboardPair(p[0], p[1])
            }
        }
        // Validate uniqueness via Plugboard constructor
        Plugboard(plugboardPairs)

        EnigmaKeyConfig(
            model = model,
            reflectorSpec = reflectorSpec,
            greekRotorSpec = greekSpec,
            greekPosition = greekPos,
            greekRing = greekRing,
            rotorSpecs = rotorSpecs,
            positions = positions,
            ringSettings = ringSettings,
            plugboardPairs = plugboardPairs
        )
    }

    private fun parseLetter(token: String, label: String): Char {
        val upper = token.trim().uppercase()
        require(upper.length == 1 && upper[0] in 'A'..'Z') { "$label must be A-Z, got '$token'" }
        return upper[0]
    }

    private fun parseRing(token: String, label: String): Int {
        val value = token.trim().toIntOrNull()
            ?: throw IllegalArgumentException("$label must be a number 1..26, got '$token'")
        require(value in 1..26) { "$label must be between 1 and 26, got $value" }
        return value
    }
}

/**
 * Encodes arbitrary Unicode/Persian text into A-P nibble letters for Enigma processing,
 * and strictly decodes A-P nibble letters back to UTF-8 text.
 */
object EnigmaTextCodec {
    fun encodeToLetters(plainText: String): String {
        val bytes = plainText.toByteArray(Charsets.UTF_8)
        val sb = StringBuilder(bytes.size * 2)
        for (byte in bytes) {
            val unsigned = byte.toInt() and 0xFF
            val high = (unsigned ushr 4) and 0x0F
            val low = unsigned and 0x0F
            sb.append(('A'.code + high).toChar())
            sb.append(('A'.code + low).toChar())
        }
        return sb.toString()
    }

    fun decodeFromLetters(rawLetters: String): Result<String> = runCatching {
        val letters = rawLetters.filter { !it.isWhitespace() }.uppercase()
        require(letters.isNotEmpty()) { "No letters to decode." }
        require(letters.length % 2 == 0) {
            "Ciphertext length must be even for Full-Text/Persian decoding."
        }
        val bytes = ByteArray(letters.length / 2)
        for (i in bytes.indices) {
            val c1 = letters[i * 2]
            val c2 = letters[i * 2 + 1]
            require(c1 in 'A'..'P' && c2 in 'A'..'P') {
                "Decoded data does not match Full-Text/Persian format. Check Key Code, Start Position, and mode."
            }
            val high = c1.code - 'A'.code
            val low = c2.code - 'A'.code
            bytes[i] = ((high shl 4) or low).toByte()
        }
        val decoder = Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
        decoder.decode(ByteBuffer.wrap(bytes)).toString()
    }
}

data class AutoKeyEncryptResult(
    val fullCipherLetters: String,
    val messagePositions: List<Char>,
    val messageGreekPosition: Char,
    val endPositions: List<Char>,
    val endGreekPosition: Char
)

data class AutoKeyDecryptResult(
    val plainLetters: String,
    val recoveredPositions: List<Char>,
    val recoveredGreekPosition: Char,
    val endPositions: List<Char>,
    val endGreekPosition: Char
)

/**
 * Implements historical Enigma per-message random start-key indicator protocol:
 * Encrypts a random message start key under the shared base key, prepends it to the
 * ciphertext, and uses the random start key to encrypt the payload.
 */
object AutoMessageKeyCodec {
    private val secureRandom = java.security.SecureRandom()

    private fun buildMachine(
        config: EnigmaKeyConfig,
        positions: List<Char>,
        greekPosition: Char
    ): com.enigma.engine.EnigmaMachine {
        val ref = com.enigma.engine.model.Reflector(config.reflectorSpec)
        val left = com.enigma.engine.model.Rotor(config.rotorSpecs[0], positions[0], config.ringSettings[0])
        val middle = com.enigma.engine.model.Rotor(config.rotorSpecs[1], positions[1], config.ringSettings[1])
        val right = com.enigma.engine.model.Rotor(config.rotorSpecs[2], positions[2], config.ringSettings[2])
        val greek = if (config.model == EnigmaModel.M4) {
            val gSpec = config.greekRotorSpec ?: RotorCatalog.ROTOR_BETA
            com.enigma.engine.model.Rotor(gSpec, greekPosition, config.greekRing)
        } else null
        val plug = Plugboard(config.plugboardPairs)
        return com.enigma.engine.EnigmaMachine(
            model = config.model,
            reflector = ref,
            greekRotor = greek,
            leftRotor = left,
            middleRotor = middle,
            rightRotor = right,
            plugboard = plug
        )
    }

    fun encrypt(
        baseConfig: EnigmaKeyConfig,
        plainLetters: String,
        fixedIndicatorForTest: String? = null
    ): AutoKeyEncryptResult {
        val cleanPlain = plainLetters.filter { it.uppercaseChar() in 'A'..'Z' }.uppercase()
        val indicatorLen = if (baseConfig.model == EnigmaModel.M4) 4 else 3
        val rawIndicator = fixedIndicatorForTest ?: buildString(indicatorLen) {
            repeat(indicatorLen) {
                append(('A'.code + secureRandom.nextInt(26)).toChar())
            }
        }
        require(rawIndicator.length == indicatorLen && rawIndicator.all { it in 'A'..'Z' })

        val msgGreek = if (baseConfig.model == EnigmaModel.M4) rawIndicator[0] else baseConfig.greekPosition
        val msgPositions = if (baseConfig.model == EnigmaModel.M4) {
            listOf(rawIndicator[1], rawIndicator[2], rawIndicator[3])
        } else {
            listOf(rawIndicator[0], rawIndicator[1], rawIndicator[2])
        }

        val baseMachine = buildMachine(baseConfig, baseConfig.positions, baseConfig.greekPosition)
        val encryptedIndicator = baseMachine.processText(rawIndicator)

        val payloadMachine = buildMachine(baseConfig, msgPositions, msgGreek)
        val encryptedPayload = payloadMachine.processText(cleanPlain)

        return AutoKeyEncryptResult(
            fullCipherLetters = encryptedIndicator + encryptedPayload,
            messagePositions = msgPositions,
            messageGreekPosition = msgGreek,
            endPositions = listOf(
                payloadMachine.leftRotor.position,
                payloadMachine.middleRotor.position,
                payloadMachine.rightRotor.position
            ),
            endGreekPosition = payloadMachine.greekRotor?.position ?: msgGreek
        )
    }

    fun decrypt(baseConfig: EnigmaKeyConfig, cipherLetters: String): Result<AutoKeyDecryptResult> = runCatching {
        val cleanCipher = cipherLetters.filter { it.uppercaseChar() in 'A'..'Z' }.uppercase()
        val indicatorLen = if (baseConfig.model == EnigmaModel.M4) 4 else 3
        require(cleanCipher.length > indicatorLen) {
            "Ciphertext must contain more than $indicatorLen letters when Auto Start Key is enabled."
        }

        val encryptedIndicator = cleanCipher.substring(0, indicatorLen)
        val encryptedPayload = cleanCipher.substring(indicatorLen)

        val baseMachine = buildMachine(baseConfig, baseConfig.positions, baseConfig.greekPosition)
        val recoveredIndicator = baseMachine.processText(encryptedIndicator)

        val msgGreek = if (baseConfig.model == EnigmaModel.M4) recoveredIndicator[0] else baseConfig.greekPosition
        val msgPositions = if (baseConfig.model == EnigmaModel.M4) {
            listOf(recoveredIndicator[1], recoveredIndicator[2], recoveredIndicator[3])
        } else {
            listOf(recoveredIndicator[0], recoveredIndicator[1], recoveredIndicator[2])
        }

        val payloadMachine = buildMachine(baseConfig, msgPositions, msgGreek)
        val plainLetters = payloadMachine.processText(encryptedPayload)

        AutoKeyDecryptResult(
            plainLetters = plainLetters,
            recoveredPositions = msgPositions,
            recoveredGreekPosition = msgGreek,
            endPositions = listOf(
                payloadMachine.leftRotor.position,
                payloadMachine.middleRotor.position,
                payloadMachine.rightRotor.position
            ),
            endGreekPosition = payloadMachine.greekRotor?.position ?: msgGreek
        )
    }
}
