package com.example.ai

import com.example.data.ChatMessage
import com.example.data.local.PreferencesStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/**
 * Honest on-device offline assistant engine.
 * Performs real local computations, device diagnostics, text analysis, and time/unit helpers
 * without requiring internet, while clearly indicating when a full on-device LLM weight file
 * (.task / .gguf) is not yet installed.
 */
class OnDeviceLocalEngine(
    private val readinessChecker: DeviceReadinessChecker,
    private val preferencesStore: PreferencesStore
) : AiEngine {

    private val numberFormat = DecimalFormat("#,##0.####")

    override fun generateReply(
        prompt: String,
        history: List<ChatMessage>
    ): Flow<AiStreamEvent> = flow {
        val modelRef = preferencesStore.getLocalModelRef()
        val modelTag = if (modelRef != null) {
            "محلي • ${modelRef.displayName.take(18)}"
        } else {
            "معالج محلي • بدون إنترنت"
        }

        val reply = buildLocalResponse(prompt, history, modelRef != null)
        val chunks = reply.chunked(26)
        val accumulated = StringBuilder()

        for (chunk in chunks) {
            accumulated.append(chunk)
            emit(AiStreamEvent.Delta(accumulated.toString(), modelTag))
            delay(18L)
        }
        emit(AiStreamEvent.Completed(reply, modelTag))
    }

    private fun buildLocalResponse(
        rawPrompt: String,
        history: List<ChatMessage>,
        hasModelRef: Boolean
    ): String {
        val prompt = rawPrompt.trim()
        val lower = prompt.lowercase(Locale.ROOT)

        // 1. Hardware & Offline Model Readiness Check
        if (containsAny(lower, "جاهزية", "جهازي", "محلي", "offline", "ذاكرة", "رام", "تخزين", "نموذج", "model", "status")) {
            val info = readinessChecker.inspect(preferencesStore.getLocalModelRef())
            val ramTotal = String.format(Locale.US, "%.1f", info.totalRamGb)
            val ramAvail = String.format(Locale.US, "%.1f", info.availableRamGb)
            val storageFree = String.format(Locale.US, "%.1f", info.freeStorageGb)
            val recommendation = if (info.isRecommendedForLocalLlm) {
                "مناسب لتشغيل نماذج محلية مضغوطة (مثل Gemma LiteRT بحجم 2B)."
            } else {
                "الموارد محدودة نسبياً؛ يُنصح باستخدام نموذج فائق الخفة أو الاعتماد على Gemini السحابي."
            }
            val modelLine = info.localModelRef?.let {
                "ملف النموذج المرتبط: `${it.displayName}` (${formatBytes(it.sizeBytes)})"
            } ?: "لا يوجد ملف أوزان LLM (`.task` / `.gguf`) محمّل داخل التطبيق حالياً."

            return """
### تقرير جاهزية الجهاز للوضع المحلي

- **الذاكرة العشوائية (RAM):** `$ramAvail GB` متاح من أصل `$ramTotal GB`
- **المساحة الحرة:** `$storageFree GB`
- **المعمارية (ABI):** `${info.primaryAbi}`
- **إصدار Android SDK:** `${info.androidSdk}`
- **حالة النموذج:** $modelLine

**التقييم:** $recommendation

لربط ملف نموذج محلي لاحقاً، افتح **إعدادات المحرك** واختر **تحديد ملف نموذج محلي (.task / .gguf)**.
            """.trimIndent()
        }

        // 2. Date & Time utility
        if (containsAny(lower, "الوقت", "الساعة", "التاريخ", "اليوم", "time", "date")) {
            val now = Date()
            val timeStr = SimpleDateFormat("hh:mm a", Locale("ar")).format(now)
            val dateStr = SimpleDateFormat("EEEE، d MMMM yyyy", Locale("ar")).format(now)
            return """
### الوقت والتاريخ الحالي (من الجهاز)

- **الساعة:** `$timeStr`
- **التاريخ:** $dateStr

_تمت القراءة محلياً دون الحاجة للإنترنت._
            """.trimIndent()
        }

        // 3. Direct arithmetic expression evaluation
        val mathResult = tryEvaluateArithmetic(prompt)
        if (mathResult != null) {
            return """
### نتيجة الحساب المحلي

```text
$mathResult
```

_حُسبت محلياً داخل المعالج دون اتصال بالشبكة._
            """.trimIndent()
        }

        // 4. Unit conversion helper (km/mi, c/f, kg/lb)
        val unitResult = tryConvertUnits(prompt)
        if (unitResult != null) {
            return unitResult
        }

        // 5. Greeting
        if (containsAny(lower, "مرحبا", "مرحباً", "اهلا", "أهلاً", "السلام", "هلا", "hello", "hi")) {
            return """
أهلاً بك في **JOUD AI 2050** — **الوضع المحلي نشط** الآن.

أعمل حالياً على جهازك مباشرة بدون إنترنت. يمكنني مساعدتك فوراً في:
- **العمليات الحسابية** (مثال: `245 * 18 + 60`)
- **التحويل بين الوحدات** (مثال: `100 km إلى mile` أو `30 c إلى f`)
- **معرفة الوقت والتاريخ** من ساعة الجهاز
- **فحص جاهزية جهازك** لتشغيل نموذج ذكاء اصطناعي محلي
- **تحليل النص المحلي** (اكتب: `حلل: ...` لحساب الكلمات والأحرف)

للمحادثات الحرة والبرمجة المتقدمة، بدّل إلى وضع **أونلاين (Gemini)** من الشريط العلوي.
            """.trimIndent()
        }

        // 6. Local text stats / analysis
        if (prompt.startsWith("حلل:") || prompt.startsWith("تحليل:")) {
            val target = prompt.substringAfter(":").trim()
            if (target.isNotEmpty()) {
                val words = target.split(Regex("\\s+")).filter { it.isNotBlank() }
                val charsNoSpaces = target.count { !it.isWhitespace() }
                val readSeconds = ((words.size / 3.0).coerceAtLeast(1.0)).toInt()
                return """
### تحليل النص محلياً

- **عدد الكلمات:** `${words.size}` كلمة
- **عدد الأحرف (مع المسافات):** `${target.length}` حرفاً
- **عدد الأحرف (بدون مسافات):** `$charsNoSpaces` حرفاً
- **زمن القراءة التقديري:** `~$readSeconds` ثانية

_تم التحليل محلياً بسرعة فورية ودون إرسال نصك لأي خادم._
                """.trimIndent()
            }
        }

        // 7. Honest notice when full LLM generation is requested offline
        val statusDetail = if (hasModelRef) {
            "تم تسجيل مرجع ملف النموذج المحلي في الإعدادات، لكن محرك الاستدلال العصبي (LiteRT / MediaPipe GenAI Runtime) غير مدمج في هذه النسخة التجريبية بعد."
        } else {
            "لا يوجد حالياً نموذج لغوي محلي (`.task` / `.gguf`) محمّل داخل الجهاز لتوليد إجابات حرة دون إنترنت."
        }

        val savedTurns = history.count { !it.isError }
        return """
**الوضع المحلي (بدون إنترنت):**
$statusDetail

- **تم حفظ رسالتك محلياً** ضمن المحادثة (`$savedTurns` رسالة سابقة).
- **للحصول على إجابة ذكاء اصطناعي كاملة:** بدّل إلى وضع **أونلاين (Gemini)** من الزر العلوي عند توفر الإنترنت.
- **ما أستطيع تنفيذه الآن محلياً:** الحسابات الرياضية، الوقت والتاريخ، تحويل الوحدات، تحليل النصوص (`حلل: ...`)، وتقرير جاهزية الجهاز.
        """.trimIndent()
    }

    private fun containsAny(text: String, vararg tokens: String): Boolean {
        return tokens.any { text.contains(it, ignoreCase = true) }
    }

    private fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "غير محدد"
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1024.0) {
            String.format(Locale.US, "%.2f GB", mb / 1024.0)
        } else {
            String.format(Locale.US, "%.1f MB", mb)
        }
    }

    private fun tryConvertUnits(input: String): String? {
        val normalized = input.replace(",", ".").lowercase(Locale.ROOT)
        val match = Regex("(-?\\d+(?:\\.\\d+)?)\\s*(km|كم|mi|mile|ميل|c|°c|مئوي|f|°f|فهرنهايت|kg|كجم|كغ|lb|رطل)").find(normalized)
            ?: return null
        val value = match.groupValues[1].toDoubleOrNull() ?: return null
        val unit = match.groupValues[2]

        if (!containsAny(normalized, "إلى", "الى", "to", "convert", "حول", "حوّل")) return null

        val converted = when (unit) {
            "km", "كم" -> "${numberFormat.format(value)} كم = `${numberFormat.format(value * 0.621371)} ميل`"
            "mi", "mile", "ميل" -> "${numberFormat.format(value)} ميل = `${numberFormat.format(value * 1.60934)} كم`"
            "c", "°c", "مئوي" -> "${numberFormat.format(value)} °C = `${numberFormat.format(value * 9.0 / 5.0 + 32.0)} °F`"
            "f", "°f", "فهرنهايت" -> "${numberFormat.format(value)} °F = `${numberFormat.format((value - 32.0) * 5.0 / 9.0)} °C`"
            "kg", "كجم", "كغ" -> "${numberFormat.format(value)} كجم = `${numberFormat.format(value * 2.20462)} رطل`"
            "lb", "رطل" -> "${numberFormat.format(value)} رطل = `${numberFormat.format(value * 0.453592)} كجم`"
            else -> return null
        }

        return """
### تحويل الوحدات محلياً

$converted
        """.trimIndent()
    }

    private fun tryEvaluateArithmetic(input: String): String? {
        val cleaned = input
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace("احسب", "")
            .replace("كم يساوي", "")
            .replace("=", "")
            .trim()
        if (cleaned.isEmpty() || !Regex("^[0-9+\\-*/().\\s]+$").matches(cleaned)) return null
        if (!cleaned.any { it in "+-*/" }) return null

        return runCatching {
            val result = ArithmeticParser(cleaned).parse()
            if (result.isNaN() || result.isInfinite()) return null
            val formatted = if (abs(result) > 1e12) result.toString() else numberFormat.format(result)
            "$cleaned = $formatted"
        }.getOrNull()
    }

    private class ArithmeticParser(private val expr: String) {
        private var pos = 0

        fun parse(): Double {
            val value = parseExpression()
            skipWhitespace()
            if (pos != expr.length) error("Unexpected trailing token")
            return value
        }

        private fun parseExpression(): Double {
            var value = parseTerm()
            while (true) {
                skipWhitespace()
                value = when {
                    match('+') -> value + parseTerm()
                    match('-') -> value - parseTerm()
                    else -> return value
                }
            }
        }

        private fun parseTerm(): Double {
            var value = parseFactor()
            while (true) {
                skipWhitespace()
                value = when {
                    match('*') -> value * parseFactor()
                    match('/') -> {
                        val divisor = parseFactor()
                        if (divisor == 0.0) error("Division by zero")
                        value / divisor
                    }
                    else -> return value
                }
            }
        }

        private fun parseFactor(): Double {
            skipWhitespace()
            if (match('+')) return parseFactor()
            if (match('-')) return -parseFactor()
            if (match('(')) {
                val value = parseExpression()
                if (!match(')')) error("Missing closing parenthesis")
                return value
            }
            val start = pos
            while (pos < expr.length && (expr[pos].isDigit() || expr[pos] == '.')) {
                pos++
            }
            if (start == pos) error("Expected number")
            return expr.substring(start, pos).toDouble()
        }

        private fun match(ch: Char): Boolean {
            if (pos < expr.length && expr[pos] == ch) {
                pos++
                return true
            }
            return false
        }

        private fun skipWhitespace() {
            while (pos < expr.length && expr[pos].isWhitespace()) pos++
        }
    }
}
