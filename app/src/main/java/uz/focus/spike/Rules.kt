package uz.focus.spike

import java.util.Locale

const val DEFAULT_LIMIT_MIN = 30
const val EXTRA_MIN = 5
const val PAUSE_SEC = 5

fun clock(sec: Long): String {
    val s = maxOf(sec, 0)
    return if (s >= 3600) String.format(Locale.ROOT, "%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60)
    else String.format(Locale.ROOT, "%02d:%02d", s / 60, s % 60)
}

// Qo'shimcha vaqt kuniga bir marta, faqat uni olgan ilovaga qo'shiladi.
fun leftSec(spentMs: Long, limitMin: Int, hasExtra: Boolean): Long =
    (limitMin + if (hasExtra) EXTRA_MIN else 0) * 60L - spentMs / 1000

// Kutilayotgan limit "2026-12-25:45" ko'rinishida saqlanadi, 0 = kuzatmaslik. Kuni kelmaguncha eskisi amal qiladi.
fun limitOn(day: String, limitMin: Int, pending: String?): Int =
    if (pending != null && day >= pending.substringBefore(':')) pending.substringAfter(':').toInt() else limitMin

fun duration(ms: Long): String {
    val min = ms / 60_000
    return if (min >= 60) "${min / 60} soat ${min % 60} daqiqa" else "$min daqiqa"
}

const val DAY_MS = 86_400_000L
private const val LIFE_YEARS = 40

// Shu tezlik saqlansa: bir yilda necha to'liq sutka va 40 yilda umrning necha yili ketadi.
class LifeCost(totalMs: Long, days: Long) {
    val perDayMs = totalMs / maxOf(days, 1)
    private val share = perDayMs.toDouble() / DAY_MS
    val daysPerYear = share * 365
    val yearsOfLife = share * LIFE_YEARS
    val text = String.format(
        Locale.ROOT, "Shu tezlikda har yili %.1f sutka, %d yilda umringdan %.1f yil ketadi.",
        daysPerYear, LIFE_YEARS, yearsOfLife,
    )
}
