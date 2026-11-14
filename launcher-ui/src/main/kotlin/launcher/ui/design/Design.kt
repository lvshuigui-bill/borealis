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
    // v4“白昼”色系：灰画布 + 白卡片 + 单一钴蓝。蓝色只承担“可点 / 当前 / 进行中”。
    val bg = Color(0xFFF5F6F8)
    val bgDeep = Color(0xFFEEF0F4)
    val panel = Color(0xFFFFFFFF)
    val panelSoft = Color(0xFFFAFBFC)
    val elev = Color(0xFFFFFFFF)
    val elevHi = Color(0xFFFFFFFF)
    val inset = Color(0xFFF2F4F7)
    val stroke = Color(0xFFE9ECF1)
    val strokeSoft = Color(0xFFF0F2F5)
    val strokeStrong = Color(0xFFDFE3EA)
    val strokeInput = Color(0xFFDFE3EA)
    val hover = Color(0xFFF2F4F7)

    val tx1 = Color(0xFF161A22)
    val tx2 = Color(0xFF555D6E)
    val tx3 = Color(0xFF8A91A1)
    val tx4 = Color(0xFFA9B0BE)

    val acc = Color(0xFF2F6BFF)
    val accSoft = Color(0xFF1B49BE)
    val accStrong = Color(0xFF1F58E6)
    val accLight = Color(0xFF5B86FF)
    val accBg = Color(0xFFEEF3FF)
    val accBgStrong = Color(0xFFDDE8FF)
    val cyan = Color(0xFF2F6BFF)
    val cyanSoft = Color(0xFFDDE8FF)
    val violet = Color(0xFF55607A)

    val ok = Color(0xFF0F855C)
    val warn = Color(0xFF96590A)
    val err = Color(0xFFC23B3B)
    val info = Color(0xFF1B49BE)

    val okBg = Color(0xFFE7F6EF)
    val warnBg = Color(0xFFFFF4DF)
    val errBg = Color(0xFFFDECEC)
    val infoBg = Color(0xFFEEF3FF)
    val dimBg = Color(0xFFF2F4F7)

    // 渐变令牌保留但统一为纯色：v4 不再使用渐变。
    val gradStart = Color(0xFF2F6BFF)
    val gradEnd = Color(0xFF2F6BFF)
    val gradCyan = Color(0xFF2F6BFF)
    val errGradStart = Color(0xFFC23B3B)
    val errGradEnd = Color(0xFFB03030)

    // v4 语义别名
    val surface = panel
    val surface2 = panelSoft
    val surface3 = inset
    val line = stroke
    val line2 = strokeInput
    val line3 = Color(0xFFCBD2DD)
    val blue = acc
    val blue50 = accBg
    val blue100 = accBgStrong
    val blueLine = Color(0xFFC8D8FF)
}

object D {
    val r8 = 8.dp
    val r10 = 10.dp
    val r12 = 11.dp
    val r14 = 12.dp
    val r16 = 14.dp
    val r20 = 16.dp
    val r24 = 18.dp
    val r28 = 20.dp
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
    val page = 24.sp
    val hero = 34.sp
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
