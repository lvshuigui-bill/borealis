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
 * v4 设计令牌：灰画布 + 白卡片 + 单一钴蓝。
 * 蓝色只承担「可点 / 当前 / 进行中」三种语义。
 */
object C {
    val canvas = Color(0xFFF5F6F8)
    val surface = Color(0xFFFFFFFF)
    val surface2 = Color(0xFFFAFBFC)
    val surface3 = Color(0xFFF2F4F7)

    val line = Color(0xFFE9ECF1)
    val line2 = Color(0xFFDFE3EA)
    val line3 = Color(0xFFCBD2DD)

    val tx1 = Color(0xFF161A22)
    val tx2 = Color(0xFF555D6E)
    val tx3 = Color(0xFF8A91A1)
    val tx4 = Color(0xFFA9B0BE)

    val blue = Color(0xFF2F6BFF)
    val blue600 = Color(0xFF1F58E6)
    val blue700 = Color(0xFF1B49BE)
    val blue50 = Color(0xFFEEF3FF)
    val blue100 = Color(0xFFDDE8FF)
    val blueLine = Color(0xFFC8D8FF)

    val ok = Color(0xFF0F855C)
    val okBg = Color(0xFFE7F6EF)
    val warn = Color(0xFF96590A)
    val warnBg = Color(0xFFFFF4DF)
    val err = Color(0xFFC23B3B)
    val errBg = Color(0xFFFDECEC)
    val dark = Color(0xFF20242E)

    /** 卡片阴影：去描边后靠极轻投影分层（8% / 16% 不透明度）。 */
    val shadow = Color(0x14161A22)
    val shadowPop = Color(0x29161A22)
}

object D {
    val r7 = 7.dp
    val r9 = 9.dp
    val r11 = 11.dp
    val r14 = 14.dp
    val r18 = 18.dp

    // 兼容旧调用的圆角命名
    val r6 = 6.dp
    val r8 = 8.dp
    val r10 = 10.dp
    val r12 = 12.dp
    val r16 = 14.dp
    val r20 = 18.dp

    val pageH = 24.dp
    val gap = 16.dp
    val titlebar = 28.dp
    val header = 44.dp
    val topbar = 52.dp
    val sidebar = 212.dp
    val dock = 68.dp
}

object T {
    val s10 = 10.sp
    val s105 = 10.5.sp
    val s11 = 11.sp
    val s115 = 11.5.sp
    val s12 = 12.sp
    val s125 = 12.5.sp
    val s13 = 13.sp
    val s135 = 13.5.sp
    val s14 = 14.sp
    val s15 = 15.sp
    val s16 = 16.sp
    val s17 = 17.sp
    val s18 = 18.sp
    val s19 = 19.sp
    val s20 = 20.sp
    val s22 = 22.sp
    val s26 = 26.sp
    val page = 15.sp
    val hero = 26.sp
}

fun fmtBytes(bytes: Long): String = when {
    bytes >= 1L shl 30 -> "%.1f GB".format(bytes / 1073741824.0)
    bytes >= 1L shl 20 -> "%.1f MB".format(bytes / 1048576.0)
    bytes >= 1024 -> "%.0f KB".format(bytes / 1024.0)
    else -> bytes.toString() + " B"
}

fun fmtDate(epochMs: Long?): String {
    if (epochMs == null || epochMs <= 0) return "从未游玩"
    val time = Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault())
    val d = time.toLocalDate()
    val today = LocalDate.now()
    val days = ChronoUnit.DAYS.between(d, today)
    return when {
        d == today -> "今天 " + time.format(DateTimeFormatter.ofPattern("HH:mm"))
        d == today.minusDays(1) -> "昨天 " + time.format(DateTimeFormatter.ofPattern("HH:mm"))
        days < 7 -> days.toString() + " 天前"
        else -> d.format(DateTimeFormatter.ofPattern("MM 月 dd 日"))
    }
}

fun fmtTime(): String = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"))

fun fmtElapsed(startedAtMs: Long?): String {
    if (startedAtMs == null) return "00:00"
    val sec = ((System.currentTimeMillis() - startedAtMs) / 1000).coerceAtLeast(0)
    return "%02d:%02d".format(sec / 60, sec % 60)
}

fun fmtElapsedLong(startedAtMs: Long?): String {
    if (startedAtMs == null) return "00:00:00"
    val sec = ((System.currentTimeMillis() - startedAtMs) / 1000).coerceAtLeast(0)
    return "%02d:%02d:%02d".format(sec / 3600, (sec % 3600) / 60, sec % 60)
}

fun fmtPlayTime(seconds: Long): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    return when {
        h > 0 -> h.toString() + "h " + m.toString() + "m"
        m > 0 -> m.toString() + "m"
        else -> seconds.toString() + "s"
    }
}

fun relativeFromIso(iso: String?): String {
    if (iso.isNullOrBlank()) return "—"
    return runCatching {
        val instant = Instant.parse(iso)
        val days = ChronoUnit.DAYS.between(instant, Instant.now())
        when {
            days <= 0 -> "今天更新"
            days == 1L -> "昨天更新"
            days < 30 -> days.toString() + " 天前更新"
            days < 365 -> (days / 30).toString() + " 个月前更新"
            else -> (days / 365).toString() + " 年前更新"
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
        .replace(Regex("[^a-z0-9\u4e00-\u9fa5]+"), "-")
        .trim('-')
    return ascii.ifBlank { fallback }.take(40)
}
