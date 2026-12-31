package com.enigma.android.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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

private data class GuideSection(
    val id: String,
    val icon: ImageVector,
    val titleFa: String,
    val titleEn: String,
    val bodyFa: String,
    val bodyEn: String
)

private val guideSections = listOf(
    GuideSection(
        id = "overview",
        icon = Icons.AutoMirrored.Filled.MenuBook,
        titleFa = "۱. آشنایی با انیگما و روش ارسال پیام محرمانه",
        titleEn = "1. How Enigma Works & Sending Secret Messages",
        bodyFa = """
انیگما یک دستگاه رمزنگاری متقارن (دوطرفه) است؛ یعنی دقیقاً با همان تنظیماتی که پیام را رمزنگاری می‌کنید، با همان تنظیمات هم رمزگشایی می‌شود.

قوانین کلیدی مکانیک انیگما:
• با فشردن هر کلید، ابتدا روتورها یک قدم می‌چرخند و سپس حرف رمزنگاری می‌شود؛ بنابراین تکرار یک حرف (مثلاً AAA) به حروف متفاوتی تبدیل می‌شود.
• هیچ حرفی هرگز به خودش رمزنگاری نمی‌شود (مثلاً A هیچ‌وقت A نمی‌شود).
• فقط حروف انگلیسی (A تا Z) رمزنگاری می‌شوند؛ فاصله‌ها و علامت‌ها بدون چرخش روتور عبور می‌کنند.

روش کار برای ارسال پیام بین دو نفر:
۱. فرستنده و گیرنده باید روی «کلید روزانه» توافق کنند: مدل (M3 یا M4)، رفلکتور، ترتیب روتورها، Ring Setting، اتصالات Plugboard و موقعیت شروع روتورها.
۲. فرستنده متن انگلیسی را تایپ می‌کند و متن خروجی (Output Tape) را ارسال می‌کند.
۳. گیرنده دقیقاً همان تنظیمات و «موقعیت شروع» را وارد بخش Decrypt می‌کند تا پیام اصلی برگردد.
        """.trimIndent(),
        bodyEn = """
Enigma is a reciprocal (symmetric) cipher machine: the exact same machine configuration used to encrypt a message will decrypt it back to plaintext.

Core Enigma Mechanical Rules:
• On every keypress, the rotors step BEFORE the electrical signal passes through, so typing the same letter repeatedly (e.g. AAA) produces different output letters.
• A letter can NEVER encrypt to itself (A will never output A).
• Only English letters (A–Z) are transformed; spaces and punctuation pass through without stepping the rotors.

How Two People Exchange Secret Messages:
1. Sender and receiver must share the same Key: Model (M3/M4), Reflector, Rotor order, Ring Settings, Plugboard pairs, and Starting Rotor Positions.
2. The sender types their English message and shares the ciphertext from Output Tape (or Decrypt/Translate).
3. The receiver enters the exact same settings and Starting Rotor Positions in the Decrypt tab to recover the original message.
        """.trimIndent()
    ),
    GuideSection(
        id = "topbar",
        icon = Icons.Default.Tune,
        titleFa = "۲. نوار بالا: انتخاب مدل (M3 / M4) و پریست‌ها",
        titleEn = "2. Top Bar: Model Switcher (M3 / M4) & Presets",
        bodyFa = """
• مدل M3 (ارتش و نیروی دریایی): دارای ۳ روتور چرخان (Left، Middle، Right) و یک رفلکتور استاندارد (A، B یا C).
• مدل M4 (زیردریایی‌های U-Boat): دارای ۴ روتور است؛ علاوه بر ۳ روتور اصلی، یک روتور چهارم نازک به نام Greek Rotor (Beta یا Gamma) بین روتور چپ و رفلکتور باریک (B Thin یا C Thin) قرار می‌گیرد. روتور Greek هنگام تایپ نمی‌چرخد و فقط به‌صورت دستی تنظیم می‌شود.
• منوی Preset: تنظیمات آماده تاریخی (مثل Wehrmacht Standard 1939، Kriegsmarine M3/M4، Operation Barbarossa و U-505) را با یک لمس بارگذاری می‌کند. هر تغییری که خودتان بدهید، عنوان به «Custom Configuration» تغییر می‌کند.
        """.trimIndent(),
        bodyEn = """
• M3 Model (Army/Air Force/Naval): Uses 3 stepping rotors (Left, Middle, Right) and a standard reflector (A, B, or C).
• M4 Model (U-Boat): Adds a 4th stationary thin Greek rotor (Beta or Gamma) paired with a thin reflector (B Thin or C Thin). The Greek rotor does not step during typing and is positioned manually.
• Preset Menu: Loads historical configurations (Wehrmacht Standard 1939, Kriegsmarine M3/M4, Operation Barbarossa, U-505) in one tap. Modifying any setting switches the label to "Custom Configuration".
        """.trimIndent()
    ),
    GuideSection(
        id = "machine",
        icon = Icons.Default.Keyboard,
        titleFa = "۳. تب دستگاه (Machine): پنجره روتور، چراغ‌ها، کیبورد و نوار خروجی",
        titleEn = "3. Machine Tab: Rotor Window, Lampboard, Keyboard & Output Tape",
        bodyFa = """
• ROTOR WINDOW (پنجره روتورها): حروف فعلی روتورها را به‌صورت زنده نمایش می‌دهد. با هر بار فشردن کلید، حرکت روتور را می‌بینید و با دکمه Refresh (↻) می‌توانید روتورها را به موقعیت شروع برگردانید.
• LAMPBOARD (صفحه چراغ‌ها): هنگام نگه داشتن هر کلید، چراغ حرف رمزنگاری‌شده با نور طلایی روشن می‌شود.
• ENIGMA KEYBOARD: کیبورد تاریخی QWERTZ آلمانی است. هر کلید را فشار دهید تا چراغ روشن شود و حرف در نوار ثبت گردد.
• OUTPUT TAPE (نوار کاغذی خروجی): تمام حروف خروجی را در دسته‌های ۵ حرفی (استاندارد مخابراتی انیگما) ذخیره می‌کند. می‌توانید متن را کپی (Copy) یا پاک (Clear) کنید.
        """.trimIndent(),
        bodyEn = """
• ROTOR WINDOW: Displays the live letters visible on each rotor. Watch them advance on every keypress, and tap the Refresh (↻) icon to reset rotors back to the starting position.
• LAMPBOARD: Illuminates the resulting encrypted letter in gold while a key is pressed.
• ENIGMA KEYBOARD: Historical German QWERTZ layout. Press and hold any key to light its output lamp and record the character.
• OUTPUT TAPE: Records generated letters in historical 5-letter groups with one-tap Copy and Clear actions.
        """.trimIndent()
    ),
    GuideSection(
        id = "trace",
        icon = Icons.Default.ElectricBolt,
        titleFa = "۴. ردیابی مسیر سیگنال (Signal Path Trace) و چرخش دوگانه",
        titleEn = "4. Electrical Signal Path Trace & Double-Stepping",
        bodyFa = """
در پایین تب Machine بخش «ELECTRICAL SIGNAL PATH TRACE» قرار دارد که با لمس آن، مسیر دقیق جریان الکتریکی آخرین کلید فشرده‌شده نمایش داده می‌شود:
۱. Rotor Stepping: چرخش روتورها قبل از رمزنگاری (شامل پدیده تاریخی Double-Stepping: وقتی روتور وسط روی دندانه یا Notch خود باشد، با کلید بعدی هم روتور وسط و هم روتور چپ با هم می‌چرخند).
۲. Plugboard (In): جابه‌جایی اولیه حرف در پلاگ‌برد.
۳. مسیر رفت روتورها: عبور از Right → Middle → Left (و Greek در M4).
۴. Reflector: بازتاب سیگنال به مسیر برگشت روی یک سیم متفاوت.
۵. مسیر برگشت روتورها: عبور معکوس از (Greek →) Left → Middle → Right.
۶. Plugboard (Out): جابه‌جایی نهایی و روشن شدن چراغ خروجی.
        """.trimIndent(),
        bodyEn = """
Tap "ELECTRICAL SIGNAL PATH TRACE" at the bottom of the Machine tab to inspect every electrical stage of the last pressed key:
1. Rotor Stepping: Advances rotors before encryption (including the historical Double-Stepping Anomaly when the middle rotor sits at its turnover notch, causing both middle and left rotors to step together).
2. Plugboard (In): Initial letter swap at the Steckerbrett.
3. Forward Pass: Signal travels through Right → Middle → Left (→ Greek in M4).
4. Reflector: Bounces the current back onto a different contact wire.
5. Backward Pass: Signal returns through (Greek →) Left → Middle → Right.
6. Plugboard (Out): Final swap before lighting the output lamp.
        """.trimIndent()
    ),
    GuideSection(
        id = "decrypt",
        icon = Icons.Default.LockOpen,
        titleFa = "۵. تب رمزگشایی (Decrypt): ترجمه پیام‌های رمزنگاری‌شده",
        titleEn = "5. Decrypt Tab: Translating Encrypted Messages",
        bodyFa = """
چرا روی کیبورد معمولی نمی‌شود پیام را بلافاصله رمزگشایی کرد؟ چون در پایان تایپ پیام، روتورها جلو رفته‌اند! تب Decrypt دقیقاً برای رمزگشایی (و رمزنگاری) کامل پیام طراحی شده است:

مراحل رمزگشایی یک پیام:
۱. در تب Settings مطمئن شوید مدل، رفلکتور، ترتیب روتورها، Ring Setting و Plugboard دقیقاً مطابق کلید فرستنده است.
۲. در بخش «STARTING ROTOR POSITIONS» حروف شروع روتورها (کلید شروع پیام) را تنظیم کنید:
   • «Preset Start»: روتورها را روی نقطه شروع پریست فعلی (یا A-A-A) می‌گذارد.
   • «Use Live Rotors»: موقعیت فعلی روتورهای تب Machine را کپی می‌کند.
۳. متن رمزشده را در کادر ورودی Paste کنید، یا برای آزمایش پیام خودتان دکمه «Load Output Tape» را بزنید.
۴. خروجی رمزگشایی‌شده بلافاصله روی نوار نمایش داده می‌شود (بدون اینکه موقعیت روتورهای تب Machine تغییر کند).
• گزینه «Keep Spaces» فاصله‌ها را حفظ می‌کند و «Letters A-Z Only» فقط حروف خالص انگلیسی را پردازش می‌کند.
        """.trimIndent(),
        bodyEn = """
Why can't you just type ciphertext on the keyboard right after encrypting? Because the rotors have already stepped forward! The Decrypt tab solves this cleanly:

How to Decrypt a Message:
1. Ensure Model, Reflector, Rotors, Ring Settings, and Plugboard in Settings match the sender's key.
2. Under "STARTING ROTOR POSITIONS", set the starting rotor letters used BEFORE the first letter was encrypted:
   • "Preset Start": Sets the start key to the active preset's initial positions (or A-A-A).
   • "Use Live Rotors": Copies the current rotor positions from the Machine tab.
3. Paste the ciphertext into the input box (or tap "Load Output Tape" to decrypt your own typed tape).
4. The translated message appears immediately on the output strip without altering your live Machine rotors, along with the letter count and final rotor position.
        """.trimIndent()
    ),
    GuideSection(
        id = "settings",
        icon = Icons.Default.Settings,
        titleFa = "۶. تب تنظیمات: رفلکتور، روتورها و تنظیم حلقه (Ring Setting)",
        titleEn = "6. Settings Tab: Reflector, Rotors & Ring Settings",
        bodyFa = """
• Reflector (رفلکتور): جهت بازگشت سیگنال را مشخص می‌کند. در M3 بین A، B، C و در M4 بین B Thin و C Thin انتخاب کنید.
• انتخاب روتورها (I تا VIII): هر روتور سیم‌کشی و نقطه چرخش (Notch) متفاوتی دارد:
  - روتور I: چرخش در Q | روتور II: در E | روتور III: در V | روتور IV: در J | روتور V: در Z
  - روتورهای دریایی VI، VII و VIII: دارای دو نقطه چرخش در Z و M هستند (دو برابر سریع‌تر روتور بعدی را می‌چرخانند).
• حروف بزرگ (▲ / ▼): موقعیت ظاهری روتور (Position / Grundstellung) از A تا Z است.
• Ring Setting (عدد R: 01 تا 26): «تنظیم حلقه» سیم‌کشی داخلی روتور را نسبت به حلقه حروف بیرونی و دندانه چرخش جابه‌جا می‌کند و یک لایه امنیتی اضافه ایجاد می‌کند.
        """.trimIndent(),
        bodyEn = """
• Reflector (UKW): Determines how signals loop back. Standard M3 uses A, B, or C; M4 uses B Thin or C Thin.
• Rotor Selection (I–VIII): Each rotor has unique internal wiring and turnover notch(es):
  - I: Notch at Q | II: at E | III: at V | IV: at J | V: at Z
  - Naval rotors VI, VII, VIII: Dual notches at Z and M (triggering the next rotor twice per revolution).
• Position Dials (▲ / ▼): Sets the visible window letter (Grundstellung, A–Z).
• Ring Setting (R: 01–26 / Ringstellung): Shifts the internal wiring core relative to the outer alphabet ring and turnover notch.
        """.trimIndent()
    ),
    GuideSection(
        id = "plugboard",
        icon = Icons.Default.SwapHoriz,
        titleFa = "۷. پلاگ‌برد (Steckerbrett / Plugboard) و نکات امنیتی",
        titleEn = "7. Steckerbrett (Plugboard) & Security Tips",
        bodyFa = """
پلاگ‌برد قوی‌ترین بخش امنیتی انیگما است که قبل از ورود به روتورها و بعد از خروج از آن‌ها، دو حرف را با هم جابه‌جا می‌کند:
• مثلاً اگر جفت A ↔ V را وصل کنید، هر حرف A به V و هر V به A تبدیل می‌شود.
• نحوه افزودن: حرف اول (Letter 1) و حرف دوم (Letter 2) را وارد کرده و «Connect» را بزنید.
• محدودیت‌ها: هیچ حرفی نمی‌تواند به خودش وصل شود و هر حرف فقط در یک جفت قابل استفاده است (حداکثر ۱۳ جفت، و در عمل معمولاً ۱۰ جفت در تاریخ استفاده می‌شد).
• برای حذف یک جفت، روی علامت × کنار آن بزنید یا با آیکون سطل زباله همه را پاک کنید.
        """.trimIndent(),
        bodyEn = """
The Plugboard (Steckerbrett) dramatically increases security by swapping letter pairs both before entering and after exiting the rotors:
• Example: Connecting A ↔ V swaps A into V and V into A symmetrically.
• How to add: Enter Letter 1 and Letter 2 (A–Z) and tap "Connect".
• Rules: A letter cannot connect to itself, and each letter can only belong to one pair at a time (up to 13 pairs; 10 was standard historically).
• Tap × on any chip to remove a cable, or tap the trash icon to clear all cables.
        """.trimIndent()
    )
)

@Composable
fun GuideScreen() {
    var isPersian by remember { mutableStateOf(true) }
    var expandedSectionId by remember { mutableStateOf<String?>("overview") }

    Column(modifier = Modifier.fillMaxWidth()) {
        // Header & Language Switcher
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = BrassAccent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isPersian) "راهنمای کامل اپلیکیشن انیگما" else "COMPLETE ENIGMA USER GUIDE",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = BrassAccent,
                            fontFamily = if (isPersian) FontFamily.Default else FontFamily.Monospace
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = if (isPersian) {
                        "آموزش کامل تمام بخش‌ها، تنظیمات رمزنگاری و نحوه رمزگشایی پیام‌ها:"
                    } else {
                        "Clear documentation for every section, cipher rule, and message decryption:"
                    },
                    fontSize = 12.sp,
                    color = Color.LightGray
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = isPersian,
                        onClick = { isPersian = true },
                        label = { Text("فارسی (Persian)", fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrassAccent,
                            selectedLabelColor = Color.Black
                        ),
                        modifier = Modifier.testTag("guide_lang_fa")
                    )
                    FilterChip(
                        selected = !isPersian,
                        onClick = { isPersian = false },
                        label = { Text("English", fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrassAccent,
                            selectedLabelColor = Color.Black
                        ),
                        modifier = Modifier.testTag("guide_lang_en")
                    )
                }
            }
        }

        val direction = if (isPersian) LayoutDirection.Rtl else LayoutDirection.Ltr
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
            guideSections.forEach { section ->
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
                                    text = if (isPersian) section.titleFa else section.titleEn,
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
                                    text = if (isPersian) section.bodyFa else section.bodyEn,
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
}
