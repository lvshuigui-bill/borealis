package launcher.ui.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/**
 * v3 设计令牌（docs/prototypes/v3/prototype-v3.html 文件头）。
 *
 * 三档正文亮度：#EEF2F8（≈17:1）/ #B9C3D4（≈10:1）/ #8D99AE（≈6.8:1），
 * 全部 ≥ WCAG AA。状态一律“符号 + 颜色 + 文字”三重编码，不只靠颜色。
 */
object C {
    // “极光钴蓝”色系：比 PCL 的天蓝更深、更偏靛，靠青与紫做极光层次。
    val bg = Color(0xFF05070E)
    val bgDeep = Color(0xFF03050A)
    val panel = Color(0xFF0B1020)
    val panelSoft = Color(0xFF0E1528)
    val elev = Color(0xFF121B31)
    val elevHi = Color(0xFF172241)
    val inset = Color(0xFF080D19)
    val stroke = Color(0xFF1A2540)
    val strokeSoft = Color(0xFF131C31)
    val strokeStrong = Color(0xFF293B65)
    val strokeInput = Color(0xFF202F50)
    val hover = Color(0xFF18233D)

    val tx1 = Color(0xFFF4F7FF)
    val tx2 = Color(0xFFB6C3DE)
    val tx3 = Color(0xFF8392B1)
    val tx4 = Color(0xFF62708D)

    val acc = Color(0xFF5F7DFF)
    val accSoft = Color(0xFFA8B9FF)
    val accStrong = Color(0xFF3D5BFF)
    val accLight = Color(0xFF8CA4FF)
    val accBg = Color(0x1F5F7DFF) // 12%
    val accBgStrong = Color(0x335F7DFF) // 20%
    val cyan = Color(0xFF5CE1FF)
    val cyanSoft = Color(0xFFA9F1FF)
    val violet = Color(0xFFA08CFF)

    val ok = Color(0xFF45E0B2)
    val warn = Color(0xFFFFC46B)
    val err = Color(0xFFFF7485)
    val info = Color(0xFF72D5FF)

    val okBg = Color(0x1F45E0B2)
    val warnBg = Color(0x1FFFC46B)
    val errBg = Color(0x1FFF7485)
    val infoBg = Color(0x1F72D5FF)
    val dimBg = Color(0xFF141D33)

    val gradStart = Color(0xFF8CA6FF)
    val gradEnd = Color(0xFF3F5BFF)
    val gradCyan = Color(0xFF5CE1FF)
    val errGradStart = Color(0xFFFF9AA5)
    val errGradEnd = Color(0xFFE84E68)
}

object D {
    val r8 = 8.dp
    val r10 = 10.dp
    val r12 = 12.dp
    val r14 = 14.dp
    val r16 = 16.dp
    val r20 = 20.dp
    val r24 = 24.dp
    val r28 = 28.dp
}

object T {
    val s10 = 10.5.sp
    val s11 = 11.5.sp
    val s115 = 12.sp
    val s12 = 12.5.sp
    val s125 = 13.sp
    val s13 = 13.5.sp
    val s135 = 14.sp
    val s14 = 15.sp
    val s15 = 18.sp
    val s18 = 20.sp
    val s22 = 24.sp
    val page = 27.sp
    val hero = 40.sp
}

fun fmtBytes(bytes: Long): String = when {
    bytes >= 1L shl 30 -> "%.1f GB".format(bytes / 1073741824.0)
    bytes >= 1L shl 20 -> "%.1f MB".format(bytes / 1048576.0)
    bytes >= 1024 -> "%.0f KB".format(bytes / 1024.0)
    else -> "$bytes B"
}

fun fmtDate(epochMs: Long?): String {
    if (epochMs == null || epochMs <= 0) return "从未游玩"
    val d = Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).toLocalDate()
    val today = LocalDate.now()
    return when {
        d == today -> "今天 " + Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("HH:mm"))
        d == today.minusDays(1) -> "昨天 " + Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("HH:mm"))
        ChronoUnit.DAYS.between(d, today) < 7 -> "${ChronoUnit.DAYS.between(d, today)} 天前"
        else -> d.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
    }
}

fun fmtTime(): String = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"))

fun fmtElapsed(startedAtMs: Long?): String {
    if (startedAtMs == null) return "00:00"
    val sec = ((System.currentTimeMillis() - startedAtMs) / 1000).coerceAtLeast(0)
    return "%02d:%02d".format(sec / 60, sec % 60)
}

fun relativeFromIso(iso: String?): String {
    if (iso.isNullOrBlank()) return "—"
    return runCatching {
        val instant = Instant.parse(iso)
        val days = ChronoUnit.DAYS.between(instant, Instant.now())
        when {
            days <= 0 -> "今天更新"
            days == 1L -> "昨天更新"
            days < 30 -> "$days 天前更新"
            days < 365 -> "${days / 30} 个月前更新"
            else -> "${days / 365} 年前更新"
        }
    }.getOrDefault("—")
}

fun fmtDownloads(n: Long): String = when {
    n >= 1_000_000 -> "%.1fM".format(n / 1_000_000.0)
    n >= 1_000 -> "%.1fK".format(n / 1_000.0)
    else -> n.toString()
}

fun slugify(name: String, fallback: String): String {
    val ascii = name.lowercase()
        .replace(Regex("[^a-z0-9\\u4e00-\\u9fa5]+"), "-")
        .trim('-')
    return ascii.ifBlank { fallback }.take(40)
}
