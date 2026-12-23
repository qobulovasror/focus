package uz.focus.spike

import java.util.Locale

const val LIMIT_SEC = 30L * 60 // IG + YT uchun umumiy kunlik limit

// Limit ichida qolgan vaqt kamayib boradi, limitdan oshsa ortiqcha vaqt "+" bilan sanaladi.
fun pillText(spentSec: Long, limitSec: Long = LIMIT_SEC): String {
    val left = limitSec - spentSec
    return if (left >= 0) clock(left) else "+" + clock(-left)
}

private fun clock(s: Long): String =
    if (s >= 3600) String.format(Locale.ROOT, "%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60)
    else String.format(Locale.ROOT, "%02d:%02d", s / 60, s % 60)
