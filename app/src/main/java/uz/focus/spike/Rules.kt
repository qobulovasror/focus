package uz.focus.spike

import java.util.Locale

const val DEFAULT_LIMIT_MIN = 30
const val EXTRA_MIN = 5

fun clock(sec: Long): String {
    val s = maxOf(sec, 0)
    return if (s >= 3600) String.format(Locale.ROOT, "%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60)
    else String.format(Locale.ROOT, "%02d:%02d", s / 60, s % 60)
}

// Qo'shimcha vaqt kuniga bir marta, faqat uni olgan ilovaga qo'shiladi.
fun leftSec(spentMs: Long, limitMin: Int, hasExtra: Boolean): Long =
    (limitMin + if (hasExtra) EXTRA_MIN else 0) * 60L - spentMs / 1000

fun duration(ms: Long): String {
    val min = ms / 60_000
    return if (min >= 60) "${min / 60} soat ${min % 60} daqiqa" else "$min daqiqa"
}
