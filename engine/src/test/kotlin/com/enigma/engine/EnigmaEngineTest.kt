package com.enigma.engine

import com.enigma.engine.catalog.ReflectorCatalog
import com.enigma.engine.catalog.RotorCatalog
import com.enigma.engine.model.Alphabet
import com.enigma.engine.model.EnigmaModel
import com.enigma.engine.model.Plugboard
import com.enigma.engine.model.PlugboardPair
import com.enigma.engine.model.Reflector
import com.enigma.engine.model.Rotor
import com.enigma.engine.preset.PresetCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EnigmaEngineTest {

    @Test
    fun testAlphabetUtility() {
        assertEquals(0, Alphabet.toIndex('A'))
        assertEquals(25, Alphabet.toIndex('Z'))
        assertEquals('A', Alphabet.toChar(0))
        assertEquals('Z', Alphabet.toChar(25))
        assertEquals('A', Alphabet.toChar(26))
    }

    @Test
    fun testPlugboardSwapping() {
        val pairs = listOf(
            PlugboardPair('A', 'B'),
            PlugboardPair('C', 'D')
        )
        val plugboard = Plugboard(pairs)

        assertEquals('B', plugboard.process('A'))
        assertEquals('A', plugboard.process('B'))
        assertEquals('D', plugboard.process('C'))
        assertEquals('C', plugboard.process('D'))
        assertEquals('E', plugboard.process('E'))
    }

    @Test
    fun testRotorForwardAndBackward() {
        // Test Rotor I without ring offset at position A
        val rotorI = Rotor(RotorCatalog.ROTOR_I, 'A', 1)
        // Wiring for Rotor I: EKMFLGDQVZNTOWYHXUSPAIBRCJ
        // 'A' (index 0) maps to 'E' (index 4)
        assertEquals(4, rotorI.forward(0))
        // Inverse: 'E' (index 4) backward maps to 'A' (index 0)
        assertEquals(0, rotorI.backward(4))
    }

    @Test
    fun testRotorRingSettingOffset() {
        // Rotor I with ring setting 2 (B=2) and position A
        val rotorWithRing = Rotor(RotorCatalog.ROTOR_I, 'A', 2)
        // Check that forward and backward are inverse functions
        for (i in 0 until 26) {
            val fwd = rotorWithRing.forward(i)
            val bwd = rotorWithRing.backward(fwd)
            assertEquals(i, bwd)
        }
    }

    @Test
    fun testRotorSteppingAndDoubleStepping() {
        // Rotor I notch is at 'Q', Rotor II notch is at 'E', Rotor III notch is at 'V'
        val left = Rotor(RotorCatalog.ROTOR_I, 'A', 1)
        val middle = Rotor(RotorCatalog.ROTOR_II, 'D', 1) // 1 step away from notch 'E'
        val right = Rotor(RotorCatalog.ROTOR_III, 'U', 1)  // 1 step away from notch 'V'

        val machine = EnigmaMachine(
            model = EnigmaModel.M3,
            reflector = Reflector(ReflectorCatalog.REFLECTOR_B),
            leftRotor = left,
            middleRotor = middle,
            rightRotor = right
        )

        // Initial state: A D U
        assertEquals('A', machine.leftRotor.position)
        assertEquals('D', machine.middleRotor.position)
        assertEquals('U', machine.rightRotor.position)

        // Step 1: Right rotor steps U -> V (hits notch V)
        machine.step()
        assertEquals('A', machine.leftRotor.position)
        assertEquals('D', machine.middleRotor.position)
        assertEquals('V', machine.rightRotor.position)

        // Step 2: Right rotor steps V -> W. Since right was at notch V, middle steps D -> E
        machine.step()
        assertEquals('A', machine.leftRotor.position)
        assertEquals('E', machine.middleRotor.position)
        assertEquals('W', machine.rightRotor.position)

        // Step 3: Double-stepping anomaly!
        // Middle rotor is now at notch 'E'. Middle steps E -> F, AND left steps A -> B!
        machine.step()
        assertEquals('B', machine.leftRotor.position)
        assertEquals('F', machine.middleRotor.position)
        assertEquals('X', machine.rightRotor.position)
    }

    @Test
    fun testEnigmaSymmetryDecryption() {
        val originalText = "ENIGMAMACHINEPROJECTIONTEST"

        val machine1 = EnigmaMachine.createDefaultM3()
        val ciphertext = machine1.processText(originalText)

        assertNotEquals(originalText, ciphertext)

        val machine2 = EnigmaMachine.createDefaultM3()
        val decryptedText = machine2.processText(ciphertext)

        assertEquals(originalText, decryptedText)
    }

    @Test
    fun testM4DecryptionSymmetry() {
        val originalText = "SECRETUBOATTRANSMISSION"

        val machine1 = EnigmaMachine.createDefaultM4()
        val ciphertext = machine1.processText(originalText)

        assertNotEquals(originalText, ciphertext)

        val machine2 = EnigmaMachine.createDefaultM4()
        val decryptedText = machine2.processText(ciphertext)

        assertEquals(originalText, decryptedText)
    }

    @Test
    fun testSignalPathTrace() {
        val machine = EnigmaMachine.createDefaultM3()
        val trace = machine.processWithTrace('A')

        assertEquals('A', trace.inputChar)
        assertTrue(trace.steps.isNotEmpty())
        assertEquals(trace.outputChar, trace.steps.last().character)
    }

    @Test
    fun testPresetWehrmachtI() {
        val preset = PresetCatalog.WEHRMACHT_I
        val machine = EnigmaMachine.fromPreset(preset)

        val plaintext = "HELLOWORLD"
        val ciphertext = machine.processText(plaintext)

        val machineDec = EnigmaMachine.fromPreset(preset)
        val decrypted = machineDec.processText(ciphertext)

        assertEquals(plaintext, decrypted)
    }

    @Test
    fun testCatalogWiringsAndReflectorSymmetry() {
        for (rotor in RotorCatalog.allRotors) {
            assertEquals("Rotor ${rotor.id} wiring length", 26, rotor.wiring.length)
            assertEquals("Rotor ${rotor.id} unique letters", 26, rotor.wiring.toSet().size)
        }
        for (reflector in ReflectorCatalog.allReflectors) {
            assertEquals("Reflector ${reflector.id} wiring length", 26, reflector.wiring.length)
            assertEquals("Reflector ${reflector.id} unique letters", 26, reflector.wiring.toSet().size)
            val r = Reflector(reflector)
            for (i in 0 until 26) {
                val out = r.reflect(i)
                assertNotEquals("Reflector ${reflector.id} self-reflection at $i", i, out)
                assertEquals("Reflector ${reflector.id} involution at $i", i, r.reflect(out))
            }
        }
    }

    @Test
    fun testKeyCodecRoundTripM3AndM4() {
        val presetM3 = PresetCatalog.WEHRMACHT_I
        val m3Code = com.enigma.engine.codec.KeyCodec.encode(
            com.enigma.engine.codec.EnigmaKeyConfig(
                model = presetM3.model,
                reflectorSpec = presetM3.reflectorSpec,
                greekRotorSpec = presetM3.greekRotorSpec,
                greekPosition = presetM3.greekRotorPosition,
                greekRing = presetM3.greekRotorRing,
                rotorSpecs = presetM3.rotorSpecs,
                positions = presetM3.positions,
                ringSettings = presetM3.ringSettings,
                plugboardPairs = presetM3.plugboardPairs
            )
        )
        val decodedM3 = com.enigma.engine.codec.KeyCodec.decode(m3Code).getOrThrow()
        assertEquals(presetM3.model, decodedM3.model)
        assertEquals(presetM3.reflectorSpec.id, decodedM3.reflectorSpec.id)
        assertEquals(presetM3.positions, decodedM3.positions)
        assertEquals(presetM3.plugboardPairs.size, decodedM3.plugboardPairs.size)

        val presetM4 = PresetCatalog.KRIEGSMARINE_M4
        val m4Code = com.enigma.engine.codec.KeyCodec.encode(
            com.enigma.engine.codec.EnigmaKeyConfig(
                model = presetM4.model,
                reflectorSpec = presetM4.reflectorSpec,
                greekRotorSpec = presetM4.greekRotorSpec,
                greekPosition = presetM4.greekRotorPosition,
                greekRing = presetM4.greekRotorRing,
                rotorSpecs = presetM4.rotorSpecs,
                positions = presetM4.positions,
                ringSettings = presetM4.ringSettings,
                plugboardPairs = presetM4.plugboardPairs
            )
        )
        val decodedM4 = com.enigma.engine.codec.KeyCodec.decode(m4Code).getOrThrow()
        assertEquals(EnigmaModel.M4, decodedM4.model)
        assertEquals("BETA", decodedM4.greekRotorSpec?.id)
        assertEquals('V', decodedM4.greekPosition)
    }

    @Test
    fun testPersianFullTextEnigmaRoundTrip() {
        val persianMessage = "سلام! امشب ساعت ۲۱ قرار داریم 🔐"
        val encodedLetters = com.enigma.engine.codec.EnigmaTextCodec.encodeToLetters(persianMessage)

        val sender = EnigmaMachine.fromPreset(PresetCatalog.KRIEGSMARINE_M4)
        val ciphertext = sender.processText(encodedLetters).chunked(5).joinToString(" ")

        val receiver = EnigmaMachine.fromPreset(PresetCatalog.KRIEGSMARINE_M4)
        val decryptedLetters = receiver.processText(ciphertext.filter { !it.isWhitespace() })
        val decodedPersian = com.enigma.engine.codec.EnigmaTextCodec.decodeFromLetters(decryptedLetters).getOrThrow()

        assertEquals(persianMessage, decodedPersian)
    }

    @Test
    fun testAutoMessageKeyWithPersianAndM4() {
        val preset = PresetCatalog.KRIEGSMARINE_M4
        val baseConfig = com.enigma.engine.codec.EnigmaKeyConfig(
            model = preset.model,
            reflectorSpec = preset.reflectorSpec,
            greekRotorSpec = preset.greekRotorSpec,
            greekPosition = preset.greekRotorPosition,
            greekRing = preset.greekRotorRing,
            rotorSpecs = preset.rotorSpecs,
            positions = preset.positions,
            ringSettings = preset.ringSettings,
            plugboardPairs = preset.plugboardPairs
        )

        val message = "گزارش محرمانه ۲۱۰۰"
        val encodedLetters = com.enigma.engine.codec.EnigmaTextCodec.encodeToLetters(message)
        val enc = com.enigma.engine.codec.AutoMessageKeyCodec.encrypt(baseConfig, encodedLetters)

        val dec = com.enigma.engine.codec.AutoMessageKeyCodec.decrypt(baseConfig, enc.fullCipherLetters).getOrThrow()
        assertEquals(enc.messagePositions, dec.recoveredPositions)
        assertEquals(enc.messageGreekPosition, dec.recoveredGreekPosition)

        val restored = com.enigma.engine.codec.EnigmaTextCodec.decodeFromLetters(dec.plainLetters).getOrThrow()
        assertEquals(message, restored)
    }

    @Test
    fun testStealthCipherAes256Gcm() {
        val preset = PresetCatalog.WEHRMACHT_I
        val keyConfig = com.enigma.engine.codec.EnigmaKeyConfig(
            model = preset.model,
            reflectorSpec = preset.reflectorSpec,
            greekRotorSpec = preset.greekRotorSpec,
            greekPosition = preset.greekRotorPosition,
            greekRing = preset.greekRotorRing,
            rotorSpecs = preset.rotorSpecs,
            positions = preset.positions,
            ringSettings = preset.ringSettings,
            plugboardPairs = preset.plugboardPairs
        )

        val message = "سلام! این پیام با امنیت واقعی رمز شده است 🔐"
        val pass = "mySecretPass2026"

        val enc1 = com.enigma.engine.codec.StealthCipher.encrypt(message, keyConfig, pass).getOrThrow()
        val enc2 = com.enigma.engine.codec.StealthCipher.encrypt(message, keyConfig, pass).getOrThrow()
        assertTrue(enc1.startsWith("ENX1:"))
        // Non-deterministic: same plaintext must produce different ciphertext each time
        assertNotEquals(enc1, enc2)

        val dec1 = com.enigma.engine.codec.StealthCipher.decrypt(enc1, keyConfig, pass).getOrThrow()
        val dec2 = com.enigma.engine.codec.StealthCipher.decrypt(enc2, keyConfig, pass).getOrThrow()
        assertEquals(message, dec1)
        assertEquals(message, dec2)

        // Wrong passphrase must fail cleanly
        assertTrue(com.enigma.engine.codec.StealthCipher.decrypt(enc1, keyConfig, "wrongPass").isFailure)

        // Different Enigma key must fail cleanly
        val otherConfig = keyConfig.copy(positions = listOf('B', 'A', 'A'))
        assertTrue(com.enigma.engine.codec.StealthCipher.decrypt(enc1, otherConfig, pass).isFailure)
    }
}
