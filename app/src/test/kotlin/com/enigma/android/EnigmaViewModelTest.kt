package com.enigma.android

import com.enigma.android.viewmodel.EnigmaViewModel
import com.enigma.android.viewmodel.MessageDirection
import com.enigma.android.viewmodel.MessageTextMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EnigmaViewModelTest {

    @Test
    fun testViewModelInitAndPersianRoundTrip() {
        val vm = EnigmaViewModel()
        val initial = vm.uiState.value
        assertEquals(listOf('A', 'A', 'A'), initial.positions)

        val keyCode = vm.getShareableKeyCode()
        assertTrue(keyCode.startsWith("ENIGMA1:"))

        vm.setMessageTextMode(MessageTextMode.FULL_TEXT)
        vm.setMessageDirection(MessageDirection.ENCRYPT)
        vm.updateDecryptInput("سلام دنیا")
        val encrypted = vm.uiState.value.decryptOutputText
        assertTrue(encrypted.isNotBlank())

        vm.swapOutputToDecrypt()
        assertEquals("سلام دنیا", vm.uiState.value.decryptOutputText)
    }

    @Test
    fun testKeybookAutoKeyAndQuickType() {
        val vm = EnigmaViewModel()

        // Test Quick Type on live machine
        vm.onQuickTypeText("HELLO")
        assertEquals(5, vm.uiState.value.outputTapeText.length)
        assertNotEquals(listOf('A', 'A', 'A'), vm.uiState.value.positions)

        // Test Keybook save, load, delete
        assertTrue(vm.saveCurrentKeyToKeybook("Ali"))
        assertEquals(1, vm.uiState.value.savedKeys.size)
        val savedEntry = vm.uiState.value.savedKeys.first()
        vm.resetMachinePositions()
        vm.applySavedKey(savedEntry)
        assertTrue(vm.uiState.value.keyCodeStatusMessage?.contains("Ali") == true)
        vm.deleteSavedKey(savedEntry)
        assertTrue(vm.uiState.value.savedKeys.isEmpty())

        // Test Auto Random Start Key with Persian Full-Text
        vm.setMessageTextMode(MessageTextMode.FULL_TEXT)
        vm.setAutoMessageKeyEnabled(true)
        vm.setMessageDirection(MessageDirection.ENCRYPT)
        vm.updateDecryptInput("پیام تست خودکار")
        val cipher = vm.uiState.value.decryptOutputText
        assertTrue(cipher.isNotBlank())
        assertTrue(vm.uiState.value.lastAutoIndicatorText != null)

        vm.swapOutputToDecrypt()
        assertEquals("پیام تست خودکار", vm.uiState.value.decryptOutputText)
    }

    @Test
    fun testStealthAesViewModelRoundTripAndKeybookPassphrase() {
        val vm = EnigmaViewModel()
        vm.setMessageTextMode(MessageTextMode.STEALTH_AES)
        vm.setMessageDirection(MessageDirection.ENCRYPT)
        vm.updateStealthPassphrase("SecretPass2026!")
        vm.updateDecryptInput("پیام فوق محرمانه تست")

        // Wait briefly for Dispatchers.Default PBKDF2 + AES-GCM computation
        var cipher = ""
        for (i in 0 until 40) {
            cipher = vm.uiState.value.decryptOutputText
            if (cipher.startsWith("ENX1:")) break
            Thread.sleep(50)
        }
        assertTrue("Expected ENX1: ciphertext but got: $cipher", cipher.startsWith("ENX1:"))

        // Save to Keybook with passphrase and mode
        assertTrue(vm.saveCurrentKeyToKeybook("Reza", savePassphrase = true))
        val saved = vm.uiState.value.savedKeys.first { it.name == "Reza" }
        assertEquals("SecretPass2026!", saved.passphrase)
        assertEquals("STEALTH_AES", saved.preferredMode)

        // Decrypt via swapOutputToDecrypt
        vm.swapOutputToDecrypt()
        var plain = ""
        for (i in 0 until 40) {
            plain = vm.uiState.value.decryptOutputText
            if (plain == "پیام فوق محرمانه تست") break
            Thread.sleep(50)
        }
        assertEquals("پیام فوق محرمانه تست", plain)
    }

    @Test
    fun testUxHelpersLanguageRotorStepAndKeyDetection() {
        val vm = EnigmaViewModel()
        assertEquals("FA", vm.uiState.value.appLanguage)
        vm.setAppLanguage("EN")
        assertEquals("EN", vm.uiState.value.appLanguage)

        // Interactive live rotor stepping
        vm.stepLiveRotor(2, +1)
        assertEquals(listOf('A', 'A', 'B'), vm.uiState.value.positions)
        vm.stepLiveRotor(2, -1)
        assertEquals(listOf('A', 'A', 'A'), vm.uiState.value.positions)

        // Strong passphrase generator
        val generated = vm.generateStrongPassphrase()
        assertTrue(generated.length >= 10)
        assertEquals(generated, vm.uiState.value.stealthPassphrase)

        // Auto-detect ENIGMA1 key pasted into message input
        val friendKey = vm.getShareableKeyCode()
        vm.updateDecryptInput(friendKey)
        assertEquals(friendKey, vm.uiState.value.detectedKeyPromptCode)
        assertTrue(vm.applyDetectedKeyFromInput())
        assertEquals(null, vm.uiState.value.detectedKeyPromptCode)
        assertEquals("", vm.uiState.value.decryptInputText)
    }
}
