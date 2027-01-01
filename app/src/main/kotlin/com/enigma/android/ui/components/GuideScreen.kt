package com.enigma.android.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enigma.android.ui.theme.BrassAccent
import com.enigma.android.ui.tr
import com.enigma.engine.codec.EnigmaKeyConfig
import com.enigma.engine.codec.StealthCipher
import com.enigma.engine.preset.PresetCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class GuideCategory(val labelFa: String, val labelEn: String) {
    ALL("همه", "All"),
    QUICK_START("شروع سریع", "Quick Start"),
    STEALTH("امنیت واقعی", "Stealth AES"),
    KEYBOARD("کیبورد تلگرام", "Keyboard"),
    CLASSIC("انیگمای تاریخی", "Classic Enigma"),
    TROUBLESHOOT("رفع خطاها", "Troubleshooting")
}

private data class GuideSection(
    val id: String,
    val category: GuideCategory,
    val icon: ImageVector,
    val titleFa: String,
    val titleEn: String,
    val bodyFa: String,
    val bodyEn: String
)

private val guideSections = listOf(
    GuideSection(
        id = "scenario_telegram",
        category = GuideCategory.QUICK_START,
        icon = Icons.Default.Lock,
        titleFa = "۱. سناریوی طلایی: چت محرمانه در تلگرام و واتساپ (قدم‌به‌قدم)",
        titleEn = "1. Golden Workflow: Secret Chat in Telegram & WhatsApp",
        bodyFa = """
برای اینکه همیشه بدون حتی یک اشتباه پیام‌هایتان را رمزنگاری و رمزگشایی کنید، این ۴ قدم را فقط بار اول با دوستتان انجام دهید:

قدم ۱ — هماهنگی کلید (فقط یک‌بار):
• نفر اول به تب «تنظیمات» می‌رود، تنظیمات دلخواه انیگما (یا یک Preset) را می‌گذارد و در بخش «کد کلید اشتراکی» کد ENIGMA1:... را برای نفر دوم می‌فرستد.
• همچنین یک «رمز شخصی» (Passphrase) قوی مثلاً از تب پیام با دکمه 🎲 می‌سازد و از یک مسیر جدا (یا تلفنی / حضوری) به دوستش می‌دهد.

قدم ۲ — ذخیره در دفترچه کلید (هر دو نفر):
• نفر دوم کد ENIGMA1:... را در بخش «اعمال کد کلید» وارد می‌کند، در تب پیام حالت «امنیت واقعی (Stealth AES)» را انتخاب کرده و رمز شخصی مشترک را می‌نویسد.
• سپس هر دو نفر در «دفترچه کلید مخاطبین (Keybook)» نام یکدیگر را می‌نویسند و «ذخیره» را می‌زنند (با تیک ذخیره رمز شخصی).

قدم ۳ — ارسال پیام در تلگرام/واتساپ:
• پیام فارسی یا انگلیسی خود را مثل همیشه با کیبورد معمولی گوشی تایپ کنید.
• روی آیکون کیبورد (🌐) بزنید، «Enigma Crypto Keyboard» را انتخاب کنید، از نوار بالا اسم دوستتان را بزنید و دکمه «🔒 رمز چت» را لمس کنید! کل متن به ENX1:... تبدیل می‌شود؛ دکمه Send را بزنید.

قدم ۴ — خواندن پیام دریافتی:
• در چت تلگرام روی پیام ENX1:... دوستتان نگه دارید و Copy را بزنید.
• کیبورد انیگما را باز کنید (خودکار دکمه «پیام محرمانه پیدا شد» ظاهر می‌شود یا «🔓 خواندن رمز» را بزنید). متن اصلی فقط در کادر خصوصی بالای کیبورد نمایش داده می‌شود و بعد از ۳۰ ثانیه پاک می‌شود!
        """.trimIndent(),
        bodyEn = """
Follow this 4-step workflow once with your friend to encrypt & decrypt without mistakes:

Step 1 — Share Two Separate Keys (One Time):
• Person A opens Settings, shares their ENIGMA1:... key code, and agrees on a Secret Passphrase (tap the 🎲 button in Message tab to generate one) via a separate channel (voice/in-person).

Step 2 — Save Contact in Keybook (Both Sides):
• Person B pastes ENIGMA1:... in Settings → Import & Apply Key, selects "Stealth AES-256" in Message tab, enters the Secret Passphrase, and saves Person A in the Contact Keybook (keep the Keystore passphrase checkbox ticked).

Step 3 — Encrypt Inside Telegram / WhatsApp:
• Type your normal Persian/English message with your regular keyboard.
• Switch to Enigma Crypto Keyboard (🌐), tap your friend's name chip at the top, and tap "🔒 Encrypt Chat". The chat box turns into ENX1:... — hit Send!

Step 4 — Read Received Messages Privately:
• Copy your friend's ENX1:... message in chat and switch to Enigma Keyboard. Tap the detected banner (or "🔓 Decrypt Clip"). Plaintext appears ONLY in the private box above the keyboard and auto-wipes in 30 seconds!
        """.trimIndent()
    ),
    GuideSection(
        id = "scenario_inapp",
        category = GuideCategory.QUICK_START,
        icon = Icons.Default.LockOpen,
        titleFa = "۲. روش سریع داخل خود اپلیکیشن (بدون نیاز به کیبورد)",
        titleEn = "2. Quick In-App Workflow (Without System Keyboard)",
        bodyFa = """
اگر نمی‌خواهید کیبورد گوشی را عوض کنید، تمام کارها در تب «پیام (Message)» انجام می‌شود:

• برای رمزنگاری:
  ۱. بالای صفحه مخاطب مورد نظر را انتخاب کنید (یا کد کلید و رمز شخصی را ست کنید).
  ۲. چیپ «رمزنگاری (Encrypt)» و مود «امنیت واقعی (Stealth AES)» را بزنید.
  ۳. پیامتان را بنویسید، «کپی خروجی» یا «ارسال در پیام‌رسان» را بزنید.

• برای رمزگشایی:
  ۱. متن دریافتی را از پیام‌رسان Copy کنید.
  ۲. در تب پیام دکمه «چسباندن (Paste)» را بزنید (برنامه خودکار نوع ENX1: را تشخیص می‌دهد و به حالت رمزگشایی می‌رود!).
  ۳. پیام اصلی بلافاصله در کادر کرم‌رنگ پایین ظاهر می‌شود.
        """.trimIndent(),
        bodyEn = """
If you prefer staying inside the Enigma app without enabling the system keyboard:

• To Encrypt:
  1. Pick your contact chip at the top of the Message tab (or configure your key & passphrase).
  2. Choose "Encrypt" + "Stealth AES-256".
  3. Type your message and tap "Copy Output" or "Share".

• To Decrypt:
  1. Copy the received ciphertext from any messaging app.
  2. Tap "Paste" in the Message tab (ENX1: automatically switches direction to Decrypt + Stealth AES-256!).
  3. Read the original message immediately in the paper box below.
        """.trimIndent()
    ),
    GuideSection(
        id = "stealth_mode",
        category = GuideCategory.STEALTH,
        icon = Icons.Default.Security,
        titleFa = "۳. چرا مود «امنیت واقعی (Stealth AES-256)» غیرقابل شکستن است؟",
        titleEn = "3. Why Stealth AES-256 Cannot Be Cracked Like WWII Enigma",
        bodyFa = """
دستگاه تاریخی انیگما حدود ۸۰ سال پیش توسط آلن تورینگ و تیم بلچلی‌پارک شکسته شد، چون متقارن بود و هیچ حرفی به خودش تبدیل نمی‌شد. بنابراین از مودهای کلاسیک فقط برای سرگرمی و یادگیری تاریخ استفاده کنید.

برای امنیت واقعی چه تغییری داده‌ایم؟
• ترکیب دو قفل (Dual-Factor): کلید تنظیمات انیگمای شما (ENIGMA1:...) + رمز شخصی (Passphrase) با هم ترکیب شده و از ۱۰۰٬۰۰۰ دور تابع PBKDF2-HMAC-SHA256 عبور می‌کنند تا یک کلید ۲۵۶ بیتی بسازند.
• رمزنگاری استاندارد نظامی AES-256-GCM: هر بار برای یک پیام، یک Salt تصادفی ۱۶ بایتی و Nonce تصادفی ۱۲ بایتی ساخته می‌شود؛ یعنی حتی اگر کلمه «سلام» را ۱۰ بار پشت‌سرهم رمز کنید، ۱۰ متن ENX1:... کاملاً متفاوت می‌گیرید!
• حفاظت از دستکاری (Authenticated Tag): اگر حتی یک حرف از متن رمزشده در راه تغییر داده شود، برنامه فوراً متوجه می‌شود و اجازه رمزگشایی نمی‌دهد.
• ۱۰۰٪ آفلاین و قفل سخت‌افزاری: اپلیکیشن هیچ مجوز اینترنتی (INTERNET) ندارد و رمزهای ذخیره‌شده در Keybook با چیپ امنیتی Android Keystore رمزنگاری می‌شوند.
        """.trimIndent(),
        bodyEn = """
WWII Enigma was broken 80 years ago due to mechanical symmetry and no-self-encryption flaws. Classic Enigma modes are authentic historical simulations—use Stealth AES-256 for real confidentiality.

How Stealth AES-256 Protects Your Messages:
• Dual-Factor Key Derivation: Combines your full Enigma key (ENIGMA1:...) + Secret Passphrase through 100,000 rounds of PBKDF2-HMAC-SHA256 to derive a 256-bit key.
• Authenticated AES-256-GCM: Generates a fresh random 16-byte Salt and 12-byte Nonce per message—encrypting "Hello" twice produces completely different ENX1:... outputs.
• Tamper Detection: Any modified character fails GCM tag verification immediately.
• 100% Offline & Hardware-Backed: Zero INTERNET permission in the manifest; saved passphrases are encrypted inside Android Keystore.
        """.trimIndent()
    ),
    GuideSection(
        id = "companion_keyboard",
        category = GuideCategory.KEYBOARD,
        icon = Icons.Default.Keyboard,
        titleFa = "۴. آموزش کامل کیبورد پیام‌رسان انیگما (Telegram / WhatsApp)",
        titleEn = "4. Complete Companion Keyboard Guide",
        bodyFa = """
• فعال‌سازی (فقط یک‌بار):
  ۱. در تب تنظیمات دکمه «۱. فعال‌سازی در تنظیمات گوشی» را بزنید و Enigma Crypto Keyboard را روشن کنید.
  ۲. وقتی داخل چت هستید، پیام را با کیبورد فارسی/عادی بنویسید و بعد با آیکون 🌐 کیبورد را عوض کنید.

• توضیح تمام دکمه‌های کیبورد:
  • نوار مخاطبین (بالا): تغییر سریع کلید بین افراد مختلف بدون خروج از تلگرام.
  • نشانگر مود (کنار نام ENIGMA): با لمس آن می‌توانید بین «امنیت واقعی AES»، «فارسی / متن کامل» و «کلاسیک A-Z» جابه‌جا شوید.
  • بنر پیام محرمانه در کلیپ‌بورد: اگر پیام ENX1: را کپی کرده باشید، به‌محض باز کردن کیبورد این بنر ظاهر می‌شود تا با یک لمس بازش کنید.
  • 🔒 رمز چت: کل متن تایپ‌شده در باکس چت را می‌خواند، رمز می‌کند و جایگزینش می‌کند.
  • 📋 رمز کلیپ: متنی که کپی کرده‌اید را رمز کرده و داخل باکس چت می‌گذارد.
  • 🔓 خواندن رمز: پیام رمزشده کلیپ‌بورد را باز کرده و فقط در کادر خصوصی بالای کیبورد (با شمارش‌معکوس ۳۰ ثانیه‌ای) نشان می‌دهد.
  • 🌐 کیبورد عادی: بازگشت فوری به Gboard یا کیبورد قبلی گوشی.
        """.trimIndent(),
        bodyEn = """
• One-Time Setup:
  1. In Settings, tap "1. Enable Keyboard" and toggle on Enigma Crypto Keyboard.
  2. Type messages normally using Gboard, then switch via the 🌐 icon to encrypt/decrypt.

• Keyboard Controls Explained:
  • Contact Bar (Top): Switch between Active Key and any saved Keybook contact in one tap.
  • Mode Pill (Next to ENIGMA): Tap to cycle Stealth AES-256 / Full Text / Classic A-Z.
  • Clipboard Auto-Detect Banner: Appears automatically when an ENX1: ciphertext is in your clipboard.
  • 🔒 Encrypt Chat: Encrypts the current chat box text in place, ready to hit Send.
  • 📋 Encrypt Clip: Encrypts clipboard text and inserts ciphertext at the cursor.
  • 🔓 Decrypt Clip: Decrypts clipboard ciphertext into the private preview card ONLY (auto-wipes in 30s, never pasted to chat).
  • 🌐 Gboard: Switches immediately back to your regular keyboard.
        """.trimIndent()
    ),
    GuideSection(
        id = "troubleshoot_errors",
        category = GuideCategory.TROUBLESHOOT,
        icon = Icons.Default.ErrorOutline,
        titleFa = "۵. رفع خطاها: ۵ اشتباه رایج و چرا پیام باز نمی‌شود؟",
        titleEn = "5. Troubleshooting: 5 Common Mistakes & Fixes",
        bodyFa = """
اگر پیام دوستتان رمزگشایی نمی‌شود، ۹۹٪ مواقع یکی از این ۵ مورد است:

۱. قفل پایه انیگما یا کد ENIGMA1 با فرستنده یکی نیست:
   حتی اگر یک روتور، رینگ، رفلکتور یا جفت پلاگ‌برد فرق کند، پیام باز نمی‌شود. بهترین راه این است که هر دو نفر دقیقاً همان کد ENIGMA1:... را در «دفترچه کلید (Keybook)» ذخیره کنید.

۲. اشتباه گرفتن «موقعیت شروع» با «موقعیت پایان» (در مودهای کلاسیک):
   وقتی در تب دستگاه (Machine) حروف را تایپ می‌کنید، روتورها می‌چرخند! برای رمزگشایی باید موقعیت «شروع» قبل از حرف اول را وارد کنید (نه حروفی که آخر کار روی پنجره روتور مانده‌اند).

۳. تفاوت در رمز شخصی (Passphrase) یا فاصله اضافه:
   در مود Stealth AES، حروف بزرگ و کوچک و فاصله‌ها در رمز شخصی مهم هستند (مثلاً Abc با abc فرق دارد). از دکمه چشم 👁 استفاده کنید تا املای رمز را چک کنید.

۴. کپی ناقص کد ENX1: در تلگرام/واتساپ:
   مطمئن شوید کل متن از حرف اول ENX1: تا آخرین حرف کپی شده و کلمه یا ایموجی اضافی کنارش نچسبیده است.

۵. وارد کردن کد کلید (ENIGMA1:) به جای پیام:
   اگر اشتباهی کد کلید دوستتان را در باکس پیام Paste کنید، برنامه خودش با بنر طلایی به شما اطلاع می‌دهد؛ کافیست دکمه «اعمال کلید» را بزنید!
        """.trimIndent(),
        bodyEn = """
If decryption fails, it is almost always one of these 5 reasons:

1. Mismatched ENIGMA1 Key Code:
   Even a single different rotor, ring, reflector, or plugboard pair breaks decryption. Save the exact shared ENIGMA1:... in your Contact Keybook.

2. Using End Positions Instead of Start Positions (Classic / Full-Text modes):
   Typing steps the rotors forward. Both sides must decrypt from the STARTING rotor position used before the first letter.

3. Passphrase Typo or Case Difference (Stealth AES):
   Passphrases are case-sensitive and include spaces. Tap the eye icon (👁) to verify exact spelling.

4. Truncated Ciphertext Copy:
   Ensure you copied the entire ENX1:... string from start to finish without extra chat timestamps.

5. Pasting an ENIGMA1 Key Code Into the Message Box:
   If you accidentally paste a key code into the Message box, the app detects it automatically and offers a one-tap "Apply Key" button!
        """.trimIndent()
    ),
    GuideSection(
        id = "keycode_and_keybook",
        category = GuideCategory.STEALTH,
        icon = Icons.Default.Key,
        titleFa = "۶. کد کلید اشتراکی (ENIGMA1) و دفترچه کلید (Keybook)",
        titleEn = "6. Shareable Key Code (ENIGMA1) & Contact Keybook",
        bodyFa = """
• کد ENIGMA1:... تمام تنظیمات دستگاه (مدل M3/M4، رفلکتور، ترتیب روتورها، موقعیت شروع، Ring Setting و اتصالات پلاگ‌برد) را در یک خط کوتاه ذخیره می‌کند تا نیازی به تنظیم دستی ده‌تا گزینه نباشد.
• رمز شخصی (Passphrase) عمداً داخل کد ENIGMA1:... قرار نمی‌گیرد تا اگر کسی کد کلید را در چت دید، باز هم بدون رمز شخصی نتواند پیام‌های Stealth را بخواند.
• در بخش Keybook می‌توانید برای هر مخاطب یک پروفایل جدا بسازید؛ رمزهای شخصی روی گوشی شما با کلید سخت‌افزاری Android Keystore محافظت می‌شوند.
        """.trimIndent(),
        bodyEn = """
• ENIGMA1:... packs your Model, Reflector, Rotors, Start Positions, Ring Settings, and Plugboard pairs into one compact string.
• Your Secret Passphrase is intentionally NOT included inside ENIGMA1:... for dual-factor security.
• Saving a contact in Keybook stores both the Enigma setup and (optionally) their Android-Keystore-encrypted Stealth passphrase for 1-tap switching in the app and keyboard.
        """.trimIndent()
    ),
    GuideSection(
        id = "persian_and_classic",
        category = GuideCategory.CLASSIC,
        icon = Icons.Default.Translate,
        titleFa = "۷. تفاوت مود «فارسی / متن کامل» با «کلاسیک A-Z» و کلید تصادفی",
        titleEn = "7. Persian Full-Text vs Classic A-Z & Auto Random Start Key",
        bodyFa = """
• فارسی / متن کامل (Persian / Full Text): متن فارسی، عدد و ایموجی را به حروف A-P تبدیل کرده، از روتورهای واقعی انیگما عبور می‌دهد و خروجی ۵ حرفی می‌سازد.
• کلاسیک A-Z: فقط ۲۶ حرف انگلیسی را طبق منطق دقیق انیگمای جنگ جهانی دوم رمز می‌کند (متقارن است: همان کلید هم رمز می‌کند و هم برمی‌گرداند).
• کلید شروع تصادفی خودکار (Auto Random Start Key): در مودهای کلاسیک و فارسی، به‌جای ثابت ماندن روی یک موقعیت شروع، برای هر پیام یک کلید شروع تصادفی می‌سازد و آن را رمزگذاری‌شده در ابتدای پیام می‌گذارد.
        """.trimIndent(),
        bodyEn = """
• Persian / Full Text: Encodes UTF-8 Persian, digits, and emojis into A–P letters, runs them through real Enigma rotors, and outputs 5-letter groups.
• Classic A-Z: Pure reciprocal WWII Enigma transformation on A–Z letters.
• Auto Random Start Key: Generates a fresh random rotor start key per message, encrypts that indicator with your Base Key, and prepends it automatically.
        """.trimIndent()
    ),
    GuideSection(
        id = "machine_hardware",
        category = GuideCategory.CLASSIC,
        icon = Icons.Default.Tune,
        titleFa = "۸. راهنمای تب دستگاه (Machine)، مدل M3/M4 و چرخش دوگانه",
        titleEn = "8. Machine Tab, M3 vs M4, & Double-Stepping",
        bodyFa = """
• مدل M3: دارای ۳ روتور چرخان (Left، Middle، Right) و رفلکتور A، B یا C.
• مدل M4 (زیردریایی‌های U-Boat): یک روتور چهارم ثابت به نام Greek (Beta یا Gamma) + رفلکتور باریک (B Thin / C Thin) اضافه می‌کند.
• پنجره روتور تعاملی: بالای تب دستگاه با ▲ و ▼ می‌توانید هر روتور را مستقیم بچرخانید یا با ↻ به موقعیت شروع برگردید.
• چراغ‌ها و کیبورد QWERTZ: با نگه داشتن هر کلید، لامپ خروجی با نور طلایی روشن می‌شود و مسیر دقیق جریان الکتریکی در بخش «ردیابی مسیر سیگنال» ثبت می‌گردد.
• نوار خروجی (Output Tape): حروف را در دسته‌های ۵تایی ذخیره می‌کند و دکمه 🔓 برای ارسال مستقیم به تب پیام جهت رمزگشایی دارد.
        """.trimIndent(),
        bodyEn = """
• M3 Model: 3 stepping rotors (Left, Middle, Right) + standard reflector (A, B, or C).
• M4 U-Boat Model: Adds a 4th stationary thin Greek rotor (Beta or Gamma) + thin reflector (B Thin / C Thin).
• Interactive Rotor Window: Tap ▲ / ▼ right on the Machine tab to step rotors, or ↻ to reset.
• Lampboard & QWERTZ Keyboard: Holding any key lights the encrypted lamp and logs the exact electrical path (including the Double-Stepping anomaly) under Signal Path Trace.
• Output Tape: Groups output in 5-letter blocks with one-tap Copy, Share, or Send to Message tab.
        """.trimIndent()
    ),
    GuideSection(
        id = "rotors_and_plugboard",
        category = GuideCategory.CLASSIC,
        icon = Icons.Default.Settings,
        titleFa = "۹. تنظیمات مکانیکی: روتورها، Ring Setting و پلاگ‌برد لمسی",
        titleEn = "9. Rotors, Ring Settings (Ringstellung) & Visual Plugboard",
        bodyFa = """
• روتورها (I تا VIII): هر روتور سیم‌کشی داخلی و نقطه چرخش (Notch) خاص خود را دارد (روتورهای دریایی VI، VII و VIII دو نقطه چرخش در Z و M دارند).
• عدد R (Ring Setting 01–26): سیم‌کشی داخلی روتور را نسبت به حلقه حروف بیرونی جابه‌جا می‌کند.
• پلاگ‌برد لمسی (Steckerbrett): در تب تنظیمات، کافیست روی حرف اول و سپس حرف دوم بزنید تا سیم طلایی بینشان وصل شود. برای قطع اتصال، روی یکی از حروف متصل بزنید.
        """.trimIndent(),
        bodyEn = """
• Rotors I–VIII: Each has unique internal wiring and turnover notch(es) (naval VI–VIII have dual notches at Z and M).
• Ring Setting (R: 01–26): Shifts internal core wiring relative to the outer alphabet ring.
• Visual Plugboard: Tap any two letters on the 26-letter board to connect a swap cable; tap a connected letter to unplug it.
        """.trimIndent()
    )
)

@Composable
fun GuideScreen(
    isFa: Boolean,
    onLanguageToggled: (String) -> Unit
) {
    var selectedCategory by remember { mutableStateOf(GuideCategory.ALL) }
    var expandedSectionId by remember { mutableStateOf<String?>("scenario_telegram") }

    val filteredSections = remember(selectedCategory) {
        if (selectedCategory == GuideCategory.ALL) guideSections
        else guideSections.filter { it.category == selectedCategory }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        // Header + Language + Category Filter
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
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = BrassAccent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = tr(isFa, "مرکز آموزش کامل انیگما", "COMPLETE ENIGMA GUIDE"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = BrassAccent,
                            fontFamily = if (isFa) FontFamily.Default else FontFamily.Monospace
                        )
                    }
                    LanguageTogglePill(
                        isFa = isFa,
                        onLanguageToggled = onLanguageToggled
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = tr(
                        isFa,
                        "یادگیری گام‌به‌گام رمزنگاری، رمزگشایی بی‌خطا، امنیت Stealth AES-256 و کیبورد تلگرام:",
                        "Step-by-step workflows, Stealth AES-256, Companion Keyboard, and troubleshooting:"
                    ),
                    fontSize = 12.sp,
                    color = Color.LightGray
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GuideCategory.entries.forEach { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            label = { Text(tr(isFa, category.labelFa, category.labelEn), fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BrassAccent,
                                selectedLabelColor = Color.Black
                            ),
                            modifier = Modifier.testTag("guide_cat_${category.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // Mode Comparison Quick Card (visible in ALL or QUICK_START or STEALTH)
        if (selectedCategory in listOf(GuideCategory.ALL, GuideCategory.QUICK_START, GuideCategory.STEALTH)) {
            ModeComparisonGuideCard(isFa = isFa)
        }

        // Interactive Live Sandbox Card (visible in ALL or QUICK_START or STEALTH)
        if (selectedCategory in listOf(GuideCategory.ALL, GuideCategory.QUICK_START, GuideCategory.STEALTH)) {
            InteractivePracticeSandboxCard(isFa = isFa)
        }

        // Guide Accordion Sections
        filteredSections.forEach { section ->
            val isExpanded = expandedSectionId == section.id
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                expandedSectionId = if (isExpanded) null else section.id
                            }
                            .padding(vertical = 6.dp)
                            .testTag("guide_section_${section.id}"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = section.icon,
                                contentDescription = null,
                                tint = BrassAccent
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = tr(isFa, section.titleFa, section.titleEn),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = BrassAccent
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isExpanded) "▲" else "▼",
                            color = BrassAccent,
                            fontSize = 12.sp
                        )
                    }

                    AnimatedVisibility(visible = isExpanded) {
                        Column(modifier = Modifier.padding(top = 8.dp)) {
                            Text(
                                text = tr(isFa, section.bodyFa, section.bodyEn),
                                fontSize = 13.sp,
                                lineHeight = 20.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeComparisonGuideCard(isFa: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = null, tint = BrassAccent)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = tr(isFa, "کدام مود را انتخاب کنم؟ (مقایسه سریع)", "WHICH MODE SHOULD I USE?"),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = BrassAccent
                )
            }
            Spacer(modifier = Modifier.height(8.dp))

            ModeRowItem(
                badge = "Stealth AES-256",
                badgeColor = Color(0xFF66BB6A),
                title = tr(isFa, "پیشنهادی برای چت واقعی و محرمانه", "Best for Real Privacy & Daily Chat"),
                desc = tr(
                    isFa,
                    "غیرقابل شکستن (AES-256-GCM + کلید انیگما + رمز شخصی) • پشتیبانی کامل از فارسی و ایموجی.",
                    "Unbreakable AES-256-GCM + Enigma Key + Passphrase • Supports all languages & emojis."
                )
            )
            Spacer(modifier = Modifier.height(6.dp))
            ModeRowItem(
                badge = "Persian Full Text",
                badgeColor = BrassAccent,
                title = tr(isFa, "انیگمای واقعی با متن فارسی", "Historical Rotors with Persian Text"),
                desc = tr(
                    isFa,
                    "خروجی ۵ حرفی کلاسیک می‌سازد، ولی امنیت آن در حد مکانیک تاریخی انیگما است (مناسب سرگرمی و آموزش).",
                    "Outputs classic 5-letter groups using historical Enigma mechanics (educational / casual)."
                )
            )
            Spacer(modifier = Modifier.height(6.dp))
            ModeRowItem(
                badge = "Classic A-Z",
                badgeColor = Color(0xFF90CAF9),
                title = tr(isFa, "شبیه‌ساز خالص جنگ جهانی دوم", "Pure WWII Cipher Simulation"),
                desc = tr(
                    isFa,
                    "فقط حروف انگلیسی A-Z را رمز می‌کند؛ دقیقاً هماهنگ با دستگاه مکانیکی تب Machine.",
                    "Only transforms English A–Z letters, identical to the Machine tab hardware."
                )
            )
        }
    }
}

@Composable
private fun ModeRowItem(
    badge: String,
    badgeColor: Color,
    title: String,
    desc: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
            .padding(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = badge,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black,
                modifier = Modifier
                    .background(badgeColor, RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = desc, fontSize = 11.sp, color = Color.LightGray, lineHeight = 16.sp)
    }
}

@Composable
private fun InteractivePracticeSandboxCard(isFa: Boolean) {
    var samplePlain by remember {
        mutableStateOf(if (isFa) "سلام! این یک پیام آزمایشی است" else "Hello! Secret test message")
    }
    var samplePass by remember { mutableStateOf("Atlas-2026") }
    var sampleCipher by remember { mutableStateOf("") }
    var sampleDecrypted by remember { mutableStateOf("") }
    var isWorking by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val demoConfig = remember {
        val p = PresetCatalog.WEHRMACHT_I
        EnigmaKeyConfig(
            model = p.model,
            reflectorSpec = p.reflectorSpec,
            greekRotorSpec = p.greekRotorSpec,
            greekPosition = p.greekRotorPosition,
            greekRing = p.greekRotorRing,
            rotorSpecs = p.rotorSpecs,
            positions = p.positions,
            ringSettings = p.ringSettings,
            plugboardPairs = p.plugboardPairs
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = BrassAccent)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = tr(isFa, "آزمایشگاه زنده: همین الان تمرین کن!", "LIVE SANDBOX: TRY IT NOW"),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = BrassAccent
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = tr(
                    isFa,
                    "متن و رمز دلخواه بنویسید، دکمه رمزنگاری را بزنید تا خروجی ENX1: ساخته شود و بعد برگردانید:",
                    "Type any message & passphrase, tap Encrypt to see ENX1:, then Decrypt it back:"
                ),
                fontSize = 11.sp,
                color = Color.Gray
            )
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = samplePlain,
                onValueChange = { samplePlain = it },
                label = { Text(tr(isFa, "متن آزمایشی", "Sample Message"), fontSize = 11.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("guide_sandbox_plain")
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = samplePass,
                onValueChange = { samplePass = it },
                label = { Text(tr(isFa, "رمز شخصی آزمایشی (حداقل ۴ حرف)", "Sample Passphrase (min 4 chars)"), fontSize = 11.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("guide_sandbox_pass")
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        if (samplePlain.isNotEmpty() && samplePass.length >= 4) {
                            isWorking = true
                            scope.launch {
                                val res = withContext(Dispatchers.Default) {
                                    StealthCipher.encrypt(samplePlain, demoConfig, samplePass)
                                }
                                sampleCipher = res.getOrElse { it.message ?: "Error" }
                                sampleDecrypted = ""
                                isWorking = false
                            }
                        }
                    },
                    enabled = !isWorking && samplePlain.isNotEmpty() && samplePass.length >= 4,
                    colors = ButtonDefaults.buttonColors(containerColor = BrassAccent, contentColor = Color.Black),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("guide_sandbox_encrypt_btn")
                ) {
                    Text(tr(isFa, "۱. رمزنگاری کن", "1. Encrypt"), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                OutlinedButton(
                    onClick = {
                        if (sampleCipher.startsWith("ENX1:") && samplePass.length >= 4) {
                            isWorking = true
                            scope.launch {
                                val res = withContext(Dispatchers.Default) {
                                    StealthCipher.decrypt(sampleCipher, demoConfig, samplePass)
                                }
                                sampleDecrypted = res.getOrElse { it.message ?: "Error" }
                                isWorking = false
                            }
                        }
                    },
                    enabled = !isWorking && sampleCipher.startsWith("ENX1:"),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("guide_sandbox_decrypt_btn")
                ) {
                    Text(tr(isFa, "۲. رمزگشایی کن", "2. Decrypt"), fontSize = 12.sp)
                }
            }

            if (sampleCipher.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFFFFDD0), RoundedCornerShape(6.dp))
                            .padding(8.dp)
                    ) {
                        Text(
                            text = sampleCipher,
                            fontSize = 11.sp,
                            color = Color.Black,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            if (sampleDecrypted.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF1E3A24), RoundedCornerShape(6.dp))
                        .border(1.dp, Color(0xFF66BB6A), RoundedCornerShape(6.dp))
                        .padding(8.dp)
                ) {
                    Text(
                        text = tr(isFa, "نتیجه بازگشتی: $sampleDecrypted", "Decrypted back: $sampleDecrypted"),
                        fontSize = 12.sp,
                        color = Color(0xFFC8E6C9),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
