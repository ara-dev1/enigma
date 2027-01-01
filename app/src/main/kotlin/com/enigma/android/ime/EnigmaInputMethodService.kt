package com.enigma.android.ime

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.ExtractedTextRequest
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import com.enigma.android.MainActivity
import com.enigma.android.data.ActiveImeConfig
import com.enigma.android.data.SavedKeyEntry
import com.enigma.android.data.SharedPrefsKeybookStorage
import com.enigma.engine.EnigmaMachine
import com.enigma.engine.codec.EnigmaKeyConfig
import com.enigma.engine.codec.EnigmaTextCodec
import com.enigma.engine.codec.KeyCodec
import com.enigma.engine.codec.StealthCipher
import com.enigma.engine.model.EnigmaModel
import com.enigma.engine.model.Plugboard
import com.enigma.engine.model.Reflector
import com.enigma.engine.model.Rotor
import com.enigma.engine.preset.PresetCatalog
import java.util.concurrent.Executors

/**
 * Companion system keyboard (IME) allowing users in Telegram, WhatsApp, or SMS
 * to encrypt chat messages in place, encrypt clipboard text, and privately decrypt
 * copied ciphertexts in an auto-clearing countdown preview panel without pasting plaintext to chat.
 */
class EnigmaInputMethodService : InputMethodService() {

    private lateinit var storage: SharedPrefsKeybookStorage
    private val cryptoExecutor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var countdownRunnable: Runnable? = null
    private var remainingWipeSeconds: Int = 0

    private var savedEntries: List<SavedKeyEntry> = emptyList()
    private var activeConfig: ActiveImeConfig = defaultFallbackConfig()
    private var selectedContactId: String? = null
    private var currentModeName: String = MODE_STEALTH_AES
    private var isFa: Boolean = true

    private lateinit var modeBadgeButton: TextView
    private lateinit var switchImeButton: Button
    private lateinit var contactRowLayout: LinearLayout
    private lateinit var clipDetectedBanner: Button
    private lateinit var previewCard: LinearLayout
    private lateinit var previewLabel: TextView
    private lateinit var previewTextView: TextView
    private lateinit var copyPreviewBtn: TextView
    private lateinit var clearPreviewBtn: TextView
    private lateinit var statusLineView: TextView
    private lateinit var encryptChatBtn: Button
    private lateinit var encryptClipBtn: Button
    private lateinit var decryptClipBtn: Button
    private lateinit var openAppBtn: Button
    private lateinit var spaceBtn: Button
    private lateinit var enterBtn: Button

    private var lastDecryptedPlaintext: String = ""

    override fun onCreate() {
        super.onCreate()
        storage = SharedPrefsKeybookStorage(applicationContext)
        reloadFromStorage()
    }

    override fun onDestroy() {
        cancelAutoWipe()
        cryptoExecutor.shutdownNow()
        super.onDestroy()
    }

    override fun onCreateInputView(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(COLOR_OAK_DARK)
            setPadding(dp(10), dp(10), dp(10), dp(12))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        // 1. Header Bar
        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val titleView = TextView(this).apply {
            text = "ENIGMA"
            setTextColor(COLOR_BRASS)
            textSize = 14f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setPadding(dp(4), 0, dp(8), 0)
        }
        headerRow.addView(titleView)

        modeBadgeButton = TextView(this).apply {
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.BLACK)
            background = pillDrawable(COLOR_BRASS, 6)
            setPadding(dp(10), dp(8), dp(10), dp(8))
            minHeight = dp(36)
            gravity = Gravity.CENTER
            contentDescription = "Cycle Encryption Mode"
            setOnClickListener {
                it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                cycleMode()
            }
        }
        headerRow.addView(modeBadgeButton)

        val headerSpacer = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
        }
        headerRow.addView(headerSpacer)

        val reloadButton = makeCompactButton("↻", COLOR_SURFACE_VARIANT, COLOR_BRASS) {
            reloadFromStorage()
            showStatus(
                if (isFa) "کلیدها از اپلیکیشن انیگما بروزرسانی شدند" else "Keys reloaded from Enigma app",
                isError = false
            )
        }.apply {
            contentDescription = "Reload Keys"
            minWidth = dp(48)
        }
        headerRow.addView(reloadButton, marginParams(end = 6))

        switchImeButton = makeCompactButton("🌐", COLOR_SURFACE_VARIANT, COLOR_TEXT_PRIMARY) {
            switchBackToRegularKeyboard()
        }.apply {
            contentDescription = "Switch Keyboard"
            setOnLongClickListener {
                openKeyboardPicker()
                true
            }
        }
        headerRow.addView(switchImeButton)
        root.addView(headerRow)

        // 2. Contact Keybook Selector Strip
        val contactScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8) }
        }
        contactRowLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        contactScroll.addView(contactRowLayout)
        root.addView(contactScroll)

        // 3. Auto-detected ENX1 clipboard banner
        clipDetectedBanner = makeCompactButton("", COLOR_SURFACE_VARIANT, COLOR_BRASS) {
            clipDetectedBanner.visibility = View.GONE
            decryptClipboardPrivately()
        }.apply {
            background = borderedBoxDrawable(COLOR_SURFACE_VARIANT, COLOR_BRASS, 8)
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(6) }
        }
        root.addView(clipDetectedBanner)

        // 4. Status line
        statusLineView = TextView(this).apply {
            textSize = 11f
            setTextColor(COLOR_TEXT_MUTED)
            setPadding(dp(4), dp(6), dp(4), dp(2))
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
        }
        root.addView(statusLineView)

        // 5. Private Decrypted Preview Card
        previewCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = borderedBoxDrawable(COLOR_PAPER, COLOR_BRASS, 8)
            setPadding(dp(10), dp(8), dp(10), dp(8))
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(6) }
        }

        val previewHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        previewLabel = TextView(this).apply {
            textSize = 10f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#6D4C00"))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        previewHeader.addView(previewLabel)

        val previewActionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        copyPreviewBtn = makeMiniPillButton("Copy", COLOR_OAK_DARK, COLOR_BRASS) {
            if (lastDecryptedPlaintext.isNotEmpty()) {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("Decrypted Enigma Message", lastDecryptedPlaintext))
                showStatus(
                    if (isFa) "متن رمزگشایی‌شده کپی شد" else "Decrypted text copied to clipboard",
                    isError = false
                )
            }
        }
        clearPreviewBtn = makeMiniPillButton("✕", COLOR_ERROR_RED, Color.WHITE) {
            wipePreview()
        }
        previewActionRow.addView(copyPreviewBtn, marginParams(end = 6))
        previewActionRow.addView(clearPreviewBtn)
        previewHeader.addView(previewActionRow)
        previewCard.addView(previewHeader)

        previewTextView = TextView(this).apply {
            textSize = 15f
            setTextColor(Color.BLACK)
            setPadding(0, dp(6), 0, dp(2))
            setTextIsSelectable(true)
        }
        previewCard.addView(previewTextView)
        root.addView(previewCard)

        // 6. Primary Crypto Action Row
        val actionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8) }
        }

        encryptChatBtn = makeActionButton("", COLOR_BRASS, Color.BLACK) {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            encryptChatInputBox()
        }
        encryptClipBtn = makeActionButton("", COLOR_SURFACE, COLOR_BRASS) {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            encryptClipboardIntoChat()
        }
        decryptClipBtn = makeActionButton("", COLOR_SURFACE, COLOR_TEXT_PRIMARY) {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            decryptClipboardPrivately()
        }

        actionRow.addView(encryptChatBtn, weightParams(1f, end = 6))
        actionRow.addView(encryptClipBtn, weightParams(1f, end = 6))
        actionRow.addView(decryptClipBtn, weightParams(1f))
        root.addView(actionRow)

        // 7. Utility Row
        val utilRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8) }
        }

        openAppBtn = makeCompactButton("", COLOR_SURFACE_VARIANT, COLOR_BRASS) {
            val intent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        }
        spaceBtn = makeCompactButton("", COLOR_SURFACE, COLOR_TEXT_PRIMARY) {
            currentInputConnection?.commitText(" ", 1)
        }
        val delBtn = makeCompactButton("⌫", COLOR_SURFACE, COLOR_TEXT_PRIMARY) {
            val ic = currentInputConnection ?: return@makeCompactButton
            val selected = ic.getSelectedText(0)
            if (!selected.isNullOrEmpty()) {
                ic.commitText("", 1)
            } else {
                ic.deleteSurroundingText(1, 0)
            }
        }
        enterBtn = makeCompactButton("", COLOR_SURFACE_VARIANT, COLOR_BRASS) {
            if (!sendDefaultEditorAction(true)) {
                sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
            }
        }

        utilRow.addView(openAppBtn, weightParams(1.1f, end = 6))
        utilRow.addView(spaceBtn, weightParams(1.4f, end = 6))
        utilRow.addView(delBtn, weightParams(0.9f, end = 6))
        utilRow.addView(enterBtn, weightParams(1.2f))
        root.addView(utilRow)

        refreshUiBindings()
        checkClipboardCipherBanner()
        return root
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        reloadFromStorage()
        checkClipboardCipherBanner()
    }

    private fun reloadFromStorage() {
        isFa = storage.loadLanguage() == "FA"
        savedEntries = storage.loadEntries()
        activeConfig = storage.loadActiveConfig() ?: defaultFallbackConfig()
        val selectedEntry = savedEntries.firstOrNull { it.id == selectedContactId }
        if (selectedContactId != null && selectedEntry == null) {
            selectedContactId = null
        }
        currentModeName = selectedEntry?.preferredMode ?: activeConfig.modeName
        if (currentModeName !in listOf(MODE_STEALTH_AES, MODE_FULL_TEXT, MODE_CLASSIC_AZ)) {
            currentModeName = MODE_STEALTH_AES
        }
        if (::modeBadgeButton.isInitialized) {
            refreshUiBindings()
        }
    }

    private fun checkClipboardCipherBanner() {
        if (!::clipDetectedBanner.isInitialized) return
        val clip = readClipboardText()?.trim().orEmpty()
        if (StealthCipher.isStealthCiphertext(clip)) {
            clipDetectedBanner.text = if (isFa) {
                "📩 پیام محرمانه ENX1 در کلیپ‌بورد پیدا شد — نمایش خصوصی"
            } else {
                "📩 ENX1 Stealth message in clipboard — Tap to read privately"
            }
            clipDetectedBanner.visibility = View.VISIBLE
        } else {
            clipDetectedBanner.visibility = View.GONE
        }
    }

    private fun cycleMode() {
        currentModeName = when (currentModeName) {
            MODE_STEALTH_AES -> MODE_FULL_TEXT
            MODE_FULL_TEXT -> MODE_CLASSIC_AZ
            else -> MODE_STEALTH_AES
        }
        refreshUiBindings()
    }

    private fun refreshUiBindings() {
        val selectedEntry = savedEntries.firstOrNull { it.id == selectedContactId }
        val pass = selectedEntry?.passphrase ?: activeConfig.passphrase
        val modeLabel = when (currentModeName) {
            MODE_STEALTH_AES -> if (isFa) "امنیت واقعی AES" else "STEALTH AES-256"
            MODE_FULL_TEXT -> if (isFa) "فارسی / متن کامل" else "FULL TEXT"
            else -> if (isFa) "کلاسیک A-Z" else "CLASSIC A-Z"
        }
        modeBadgeButton.text = modeLabel

        switchImeButton.text = if (isFa) "🌐 کیبورد عادی" else "🌐 Gboard"
        encryptChatBtn.text = if (isFa) "🔒 رمز چت" else "🔒 Encrypt Chat"
        encryptClipBtn.text = if (isFa) "📋 رمز کلیپ" else "📋 Encrypt Clip"
        decryptClipBtn.text = if (isFa) "🔓 خواندن رمز" else "🔓 Decrypt Clip"
        openAppBtn.text = if (isFa) "⚙ اپ" else "⚙ App"
        spaceBtn.text = if (isFa) "فاصله" else "Space"
        enterBtn.text = if (isFa) "↵ ارسال" else "↵ Send"
        copyPreviewBtn.text = if (isFa) "کپی" else "Copy"
        clearPreviewBtn.text = if (isFa) "✕ بستن" else "✕ Clear"

        contactRowLayout.removeAllViews()
        contactRowLayout.addView(
            makeContactChip(
                label = if (isFa) "کلید فعال" else "Active Key",
                isSelected = selectedContactId == null,
                hasLock = activeConfig.passphrase.length >= 4
            ) {
                selectedContactId = null
                currentModeName = activeConfig.modeName
                refreshUiBindings()
            },
            marginParams(end = 6)
        )

        for (entry in savedEntries) {
            contactRowLayout.addView(
                makeContactChip(
                    label = entry.name,
                    isSelected = selectedContactId == entry.id,
                    hasLock = entry.passphrase.length >= 4
                ) {
                    selectedContactId = entry.id
                    currentModeName = entry.preferredMode
                    refreshUiBindings()
                },
                marginParams(end = 6)
            )
        }

        val activeName = selectedEntry?.name ?: if (isFa) "کلید فعال" else "Active Key"
        statusLineView.text = if (currentModeName == MODE_STEALTH_AES && pass.length < 4) {
            if (isFa) {
                "کلید: $activeName • ⚠️ رمز شخصی ست نشده (در اپ انیگما وارد کنید)"
            } else {
                "Key: $activeName • ⚠️ No passphrase set (open Enigma App)"
            }
        } else {
            val lockStatus = if (currentModeName == MODE_STEALTH_AES) {
                if (isFa) " • قفل AES-256 آماده" else " • AES-256 Ready"
            } else ""
            if (isFa) "کلید: $activeName$lockStatus" else "Key: $activeName$lockStatus"
        }
        statusLineView.setTextColor(
            if (currentModeName == MODE_STEALTH_AES && pass.length < 4) COLOR_BRASS else COLOR_TEXT_MUTED
        )
    }

    private fun resolveEffectiveCredentials(): Pair<EnigmaKeyConfig, String>? {
        val selectedEntry = savedEntries.firstOrNull { it.id == selectedContactId }
        val keyCode = selectedEntry?.keyCode ?: activeConfig.keyCode
        val pass = selectedEntry?.passphrase ?: activeConfig.passphrase
        val decoded = KeyCodec.decode(keyCode).getOrNull()
        if (decoded == null) {
            showStatus(
                if (isFa) "تنظیمات کلید نامعتبر است؛ اپ انیگما را باز کنید." else "Invalid Enigma key configuration.",
                isError = true
            )
            return null
        }
        return decoded to pass
    }

    private fun encryptChatInputBox() {
        val ic = currentInputConnection ?: run {
            showStatus(if (isFa) "باکس متنی فعالی پیدا نشد" else "No active text box detected", isError = true)
            return
        }
        val extracted = ic.getExtractedText(ExtractedTextRequest(), 0)?.text?.toString()
        val before = ic.getTextBeforeCursor(20_000, 0)?.toString().orEmpty()
        val after = ic.getTextAfterCursor(20_000, 0)?.toString().orEmpty()
        val combined = extracted ?: (before + after)

        if (combined.isBlank()) {
            showStatus(
                if (isFa) "باکس چت خالی است؛ ابتدا پیام را تایپ کنید." else "Chat box is empty. Type a message first.",
                isError = true
            )
            return
        }

        val creds = resolveEffectiveCredentials() ?: return
        val mode = currentModeName
        if (mode == MODE_STEALTH_AES && creds.second.length < 4) {
            showStatus(
                if (isFa) "ابتدا در اپلیکیشن انیگما رمز شخصی (حداقل ۴ حرف) بگذارید." else "Set a Stealth passphrase (min 4 chars) in Enigma app first.",
                isError = true
            )
            return
        }

        showStatus(if (isFa) "در حال رمزنگاری..." else "Encrypting...", isError = false)
        cryptoExecutor.execute {
            val result = performEncrypt(combined, creds.first, creds.second, mode)
            mainHandler.post {
                result.fold(
                    onSuccess = { cipher ->
                        val activeIc = currentInputConnection ?: return@fold
                        activeIc.beginBatchEdit()
                        val curBefore = activeIc.getTextBeforeCursor(20_000, 0)?.length ?: 0
                        val curAfter = activeIc.getTextAfterCursor(20_000, 0)?.length ?: 0
                        if (curBefore > 0 || curAfter > 0) {
                            activeIc.deleteSurroundingText(curBefore, curAfter)
                        } else {
                            val extLen = activeIc.getExtractedText(ExtractedTextRequest(), 0)?.text?.length ?: 0
                            if (extLen > 0) {
                                activeIc.setSelection(0, extLen)
                            }
                        }
                        activeIc.commitText(cipher, 1)
                        activeIc.endBatchEdit()
                        showStatus(
                            if (isFa) "رمزنگاری شد! آماده ارسال است." else "Encrypted! Ready to send.",
                            isError = false
                        )
                    },
                    onFailure = { err ->
                        showStatus(err.message ?: "Encryption failed", isError = true)
                    }
                )
            }
        }
    }

    private fun encryptClipboardIntoChat() {
        val clip = readClipboardText()
        if (clip.isNullOrBlank()) {
            showStatus(if (isFa) "کلیپ‌بورد خالی است" else "Clipboard is empty", isError = true)
            return
        }
        val creds = resolveEffectiveCredentials() ?: return
        val mode = currentModeName
        if (mode == MODE_STEALTH_AES && creds.second.length < 4) {
            showStatus(
                if (isFa) "ابتدا در اپ انیگما رمز شخصی بگذارید." else "Set a Stealth passphrase in Enigma app first.",
                isError = true
            )
            return
        }

        showStatus(if (isFa) "در حال رمزنگاری کلیپ‌بورد..." else "Encrypting clipboard...", isError = false)
        cryptoExecutor.execute {
            val result = performEncrypt(clip, creds.first, creds.second, mode)
            mainHandler.post {
                result.fold(
                    onSuccess = { cipher ->
                        currentInputConnection?.commitText(cipher, 1)
                        showStatus(
                            if (isFa) "متن رمزشده داخل باکس چت قرار گرفت!" else "Encrypted clipboard inserted!",
                            isError = false
                        )
                    },
                    onFailure = { err ->
                        showStatus(err.message ?: "Encryption failed", isError = true)
                    }
                )
            }
        }
    }

    private fun decryptClipboardPrivately() {
        val clip = readClipboardText()
        if (clip.isNullOrBlank()) {
            showStatus(
                if (isFa) "ابتدا پیام رمزشده را کپی کنید و سپس دکمه خواندن رمز را بزنید." else "Copy an encrypted message first.",
                isError = true
            )
            return
        }
        val creds = resolveEffectiveCredentials() ?: return
        val effectiveMode = if (StealthCipher.isStealthCiphertext(clip)) {
            MODE_STEALTH_AES
        } else if (currentModeName == MODE_STEALTH_AES) {
            MODE_FULL_TEXT
        } else {
            currentModeName
        }

        if (effectiveMode == MODE_STEALTH_AES && creds.second.length < 4) {
            showStatus(
                if (isFa) "برای باز کردن پیام‌های ENX1: ابتدا رمز شخصی را در اپ تنظیم کنید." else "Set Stealth passphrase in Enigma app to open ENX1:.",
                isError = true
            )
            return
        }

        showStatus(if (isFa) "در حال رمزگشایی خصوصی..." else "Decrypting privately...", isError = false)
        cryptoExecutor.execute {
            val result = performDecrypt(clip, creds.first, creds.second, effectiveMode)
            mainHandler.post {
                result.fold(
                    onSuccess = { plain ->
                        clipDetectedBanner.visibility = View.GONE
                        showPrivatePreview(plain)
                        showStatus(
                            if (isFa) "رمزگشایی شد (فقط همین‌جا نمایش داده می‌شود و در چت ارسال نمی‌شود)." else "Decrypted in private preview.",
                            isError = false
                        )
                    },
                    onFailure = {
                        wipePreview()
                        showStatus(
                            if (isFa) "رمزگشایی ناموفق: مطمئن شوید کلید مخاطب و رمز شخصی صحیح انتخاب شده." else "Decryption failed — check contact key/passphrase.",
                            isError = true
                        )
                    }
                )
            }
        }
    }

    private fun performEncrypt(
        plain: String,
        config: EnigmaKeyConfig,
        passphrase: String,
        mode: String
    ): Result<String> = when (mode) {
        MODE_STEALTH_AES -> StealthCipher.encrypt(plain, config, passphrase)
        MODE_FULL_TEXT -> runCatching {
            val machine = buildMachine(config)
            val encodedLetters = EnigmaTextCodec.encodeToLetters(plain)
            machine.processText(encodedLetters).chunked(5).joinToString(" ")
        }
        else -> runCatching {
            val machine = buildMachine(config)
            machine.processText(plain)
        }
    }

    private fun performDecrypt(
        cipherText: String,
        config: EnigmaKeyConfig,
        passphrase: String,
        mode: String
    ): Result<String> = when (mode) {
        MODE_STEALTH_AES -> StealthCipher.decrypt(cipherText, config, passphrase)
        MODE_FULL_TEXT -> runCatching {
            val clean = cipherText.filter { it.uppercaseChar() in 'A'..'Z' }
            require(clean.isNotEmpty()) { "No A–Z ciphertext letters found in clipboard." }
            val machine = buildMachine(config)
            val decryptedLetters = machine.processText(clean)
            EnigmaTextCodec.decodeFromLetters(decryptedLetters).getOrThrow()
        }
        else -> runCatching {
            val machine = buildMachine(config)
            machine.processText(cipherText)
        }
    }

    private fun buildMachine(config: EnigmaKeyConfig): EnigmaMachine {
        val ref = Reflector(config.reflectorSpec)
        val left = Rotor(config.rotorSpecs[0], config.positions[0], config.ringSettings[0])
        val middle = Rotor(config.rotorSpecs[1], config.positions[1], config.ringSettings[1])
        val right = Rotor(config.rotorSpecs[2], config.positions[2], config.ringSettings[2])
        val greekSpec = config.greekRotorSpec
        val greek = if (config.model == EnigmaModel.M4 && greekSpec != null) {
            Rotor(greekSpec, config.greekPosition, config.greekRing)
        } else null
        return EnigmaMachine(
            model = config.model,
            reflector = ref,
            greekRotor = greek,
            leftRotor = left,
            middleRotor = middle,
            rightRotor = right,
            plugboard = Plugboard(config.plugboardPairs)
        )
    }

    private fun readClipboardText(): String? {
        return try {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
            val clip = cm.primaryClip ?: return null
            if (clip.itemCount <= 0) return null
            clip.getItemAt(0).coerceToText(this)?.toString()
        } catch (_: Exception) {
            null
        }
    }

    private fun showPrivatePreview(plain: String) {
        lastDecryptedPlaintext = plain
        previewTextView.text = plain
        previewCard.visibility = View.VISIBLE
        cancelAutoWipe()
        remainingWipeSeconds = AUTO_WIPE_SECONDS
        updateCountdownLabel()
        val ticker = object : Runnable {
            override fun run() {
                remainingWipeSeconds -= 1
                if (remainingWipeSeconds <= 0) {
                    wipePreview()
                    showStatus(
                        if (isFa) "کادر خصوصی برای امنیت شما پاک شد." else "Private preview auto-cleared for security.",
                        isError = false
                    )
                } else {
                    updateCountdownLabel()
                    mainHandler.postDelayed(this, 1_000L)
                }
            }
        }
        countdownRunnable = ticker
        mainHandler.postDelayed(ticker, 1_000L)
    }

    private fun updateCountdownLabel() {
        previewLabel.text = if (isFa) {
            "نمایش خصوصی (پاک‌سازی خودکار: ${remainingWipeSeconds} ثانیه)"
        } else {
            "PRIVATE PREVIEW (AUTO-CLEARS IN ${remainingWipeSeconds}s)"
        }
    }

    private fun wipePreview() {
        cancelAutoWipe()
        lastDecryptedPlaintext = ""
        if (::previewTextView.isInitialized) {
            previewTextView.text = ""
            previewCard.visibility = View.GONE
        }
    }

    private fun cancelAutoWipe() {
        countdownRunnable?.let { mainHandler.removeCallbacks(it) }
        countdownRunnable = null
    }

    private fun showStatus(msg: String, isError: Boolean) {
        if (!::statusLineView.isInitialized) return
        statusLineView.text = msg
        statusLineView.setTextColor(if (isError) COLOR_ERROR_RED else COLOR_SUCCESS_GREEN)
    }

    private fun switchBackToRegularKeyboard() {
        val switched = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                switchToPreviousInputMethod()
            } catch (_: Exception) {
                false
            }
        } else {
            false
        }
        if (!switched) {
            openKeyboardPicker()
        }
    }

    private fun openKeyboardPicker() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showInputMethodPicker()
    }

    private fun makeContactChip(
        label: String,
        isSelected: Boolean,
        hasLock: Boolean,
        onClick: () -> Unit
    ): TextView {
        val display = if (hasLock) "🔒 $label" else label
        return TextView(this).apply {
            text = display
            textSize = 12f
            typeface = if (isSelected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            setTextColor(if (isSelected) Color.BLACK else COLOR_TEXT_PRIMARY)
            background = if (isSelected) {
                pillDrawable(COLOR_BRASS, 16)
            } else {
                borderedBoxDrawable(COLOR_SURFACE, COLOR_BRASS_MUTED, 16)
            }
            setPadding(dp(12), dp(8), dp(12), dp(8))
            minHeight = dp(40)
            gravity = Gravity.CENTER
            setOnClickListener { onClick() }
        }
    }

    private fun makeActionButton(
        label: String,
        bgColor: Int,
        textColor: Int,
        onClick: (View) -> Unit
    ): Button = Button(this).apply {
        text = label
        isAllCaps = false
        textSize = 12f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(textColor)
        background = pillDrawable(bgColor, 10)
        setPadding(dp(8), dp(10), dp(8), dp(10))
        minHeight = dp(48)
        minimumHeight = dp(48)
        stateListAnimator = null
        setOnClickListener(onClick)
    }

    private fun makeCompactButton(
        label: String,
        bgColor: Int,
        textColor: Int,
        onClick: () -> Unit
    ): Button = Button(this).apply {
        text = label
        isAllCaps = false
        textSize = 12f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(textColor)
        background = pillDrawable(bgColor, 8)
        setPadding(dp(10), dp(6), dp(10), dp(6))
        minHeight = dp(48)
        minimumHeight = dp(48)
        stateListAnimator = null
        setOnClickListener { onClick() }
    }

    private fun makeMiniPillButton(
        label: String,
        bgColor: Int,
        textColor: Int,
        onClick: () -> Unit
    ): TextView = TextView(this).apply {
        text = label
        textSize = 11f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(textColor)
        background = pillDrawable(bgColor, 6)
        setPadding(dp(10), dp(6), dp(10), dp(6))
        minHeight = dp(36)
        gravity = Gravity.CENTER
        setOnClickListener { onClick() }
    }

    private fun pillDrawable(color: Int, radiusDp: Int): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(radiusDp).toFloat()
            setColor(color)
        }
    }

    private fun borderedBoxDrawable(bgColor: Int, strokeColor: Int, radiusDp: Int): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(radiusDp).toFloat()
            setColor(bgColor)
            setStroke(dp(1), strokeColor)
        }
    }

    private fun marginParams(end: Int = 0): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { marginEnd = dp(end) }
    }

    private fun weightParams(weight: Float, end: Int = 0): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            0,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            weight
        ).apply { marginEnd = dp(end) }
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()
    }

    private fun defaultFallbackConfig(): ActiveImeConfig {
        val preset = PresetCatalog.WEHRMACHT_I
        val cfg = EnigmaKeyConfig(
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
        return ActiveImeConfig(
            keyCode = KeyCodec.encode(cfg),
            passphrase = "",
            modeName = MODE_STEALTH_AES
        )
    }

    private companion object {
        const val MODE_STEALTH_AES = "STEALTH_AES"
        const val MODE_FULL_TEXT = "FULL_TEXT"
        const val MODE_CLASSIC_AZ = "CLASSIC_AZ"
        const val AUTO_WIPE_SECONDS = 30

        val COLOR_OAK_DARK = Color.parseColor("#1A1A1A")
        val COLOR_SURFACE = Color.parseColor("#242424")
        val COLOR_SURFACE_VARIANT = Color.parseColor("#2E2A23")
        val COLOR_BRASS = Color.parseColor("#D4AF37")
        val COLOR_BRASS_MUTED = Color.parseColor("#6E5C22")
        val COLOR_PAPER = Color.parseColor("#FFFDD0")
        val COLOR_TEXT_PRIMARY = Color.parseColor("#F5EBD6")
        val COLOR_TEXT_MUTED = Color.parseColor("#A89F91")
        val COLOR_ERROR_RED = Color.parseColor("#CF6679")
        val COLOR_SUCCESS_GREEN = Color.parseColor("#66BB6A")
    }
}
