package uz.focus.spike

import android.content.Context
import android.content.SharedPreferences
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.time.LocalDate

const val INSTAGRAM = "com.instagram.android"
const val YOUTUBE = "com.google.android.youtube"

// Kuzatiladigan ilovalar: paket -> kunlik limit (daqiqa).
class Apps(context: Context) {
    val prefs: SharedPreferences = context.getSharedPreferences("apps", Context.MODE_PRIVATE)

    init {
        if (!prefs.contains(SEEDED)) {
            prefs.edit().putBoolean(SEEDED, true)
                .putInt(INSTAGRAM, DEFAULT_LIMIT_MIN).putInt(YOUTUBE, DEFAULT_LIMIT_MIN).apply()
        }
    }

    fun limits(day: String = today()): Map<String, Int> =
        prefs.all.mapNotNull { (pkg, v) -> (v as? Int)?.let { pkg to limitOn(day, it, prefs.getString(NEXT + pkg, null)) } }
            .filter { it.second > 0 }.toMap()

    // Ertadan kuchga kiradigan limit, 0 = kuzatmaslik. O'zgarish kutilmayotgan bo'lsa null.
    fun pending(pkg: String): Int? =
        prefs.getString(NEXT + pkg, null)?.takeIf { it.substringBefore(':') > today() }?.substringAfter(':')?.toInt()

    // Yangi ilova va kamaytirish darhol, oshirish va olib tashlash (0) ertadan: cheklovni shu zahoti chetlab o'tib bo'lmasin.
    fun set(pkg: String, limitMin: Int) {
        val now = limits()[pkg]
        val edit = prefs.edit()
        if (now == null || limitMin in 1..now) edit.putInt(pkg, limitMin).remove(NEXT + pkg)
        else edit.putInt(pkg, now).putString(NEXT + pkg, "${LocalDate.now().plusDays(1)}:$limitMin")
        edit.apply()
    }

    fun remove(pkg: String) = set(pkg, 0)

    private companion object {
        const val SEEDED = "_seeded"
        const val NEXT = "next:"
    }
}

class Store private constructor(context: Context) : SQLiteOpenHelper(context, "focus.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE usage(day TEXT NOT NULL, pkg TEXT NOT NULL, ms INTEGER NOT NULL, PRIMARY KEY(day, pkg))")
        db.execSQL("CREATE TABLE event(ts INTEGER NOT NULL, day TEXT NOT NULL, pkg TEXT NOT NULL, kind TEXT NOT NULL)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}

    fun addUsage(day: String, pkg: String, ms: Long) = writableDatabase.run {
        beginTransaction()
        try {
            execSQL("INSERT OR IGNORE INTO usage VALUES(?, ?, 0)", arrayOf(day, pkg))
            execSQL("UPDATE usage SET ms = ms + ? WHERE day = ? AND pkg = ?", arrayOf(ms, day, pkg))
            setTransactionSuccessful()
        } finally {
            endTransaction()
        }
    }

    fun spentMs(day: String, pkg: String): Long =
        number("SELECT COALESCE(SUM(ms), 0) FROM usage WHERE day = ? AND pkg = ?", day, pkg)

    fun addEvent(day: String, pkg: String, kind: String) =
        writableDatabase.execSQL("INSERT INTO event VALUES(?, ?, ?, ?)", arrayOf(System.currentTimeMillis(), day, pkg, kind))

    fun extraPkg(day: String): String? =
        readableDatabase.rawQuery("SELECT pkg FROM event WHERE day = ? AND kind = ? LIMIT 1", arrayOf(day, EXTRA))
            .use { if (it.moveToFirst()) it.getString(0) else null }

    fun firstDay(): String? =
        readableDatabase.rawQuery("SELECT MIN(day) FROM usage", null).use { it.moveToFirst(); it.getString(0) }

    fun byApp(fromDay: String): Map<String, Long> =
        sums("SELECT pkg, SUM(ms) FROM usage WHERE day >= ? GROUP BY pkg ORDER BY SUM(ms) DESC", fromDay)

    fun byDay(fromDay: String): Map<String, Long> =
        sums("SELECT day, SUM(ms) FROM usage WHERE day >= ? GROUP BY day", fromDay)

    fun countEvents(kind: String): Long = number("SELECT COUNT(*) FROM event WHERE kind = ?", kind)

    private fun sums(sql: String, vararg args: String): Map<String, Long> =
        readableDatabase.rawQuery(sql, args).use { c -> buildMap { while (c.moveToNext()) put(c.getString(0), c.getLong(1)) } }

    private fun number(sql: String, vararg args: String): Long =
        readableDatabase.rawQuery(sql, args).use { it.moveToFirst(); it.getLong(0) }

    companion object {
        const val SHORT = "short"
        const val EXTRA = "extra"
        const val WHY = "why:"
        const val PAUSE = "pause" // kirishda pauza chiqdi
        const val LEFT = "left" // pauzada fikridan qaytdi

        @Volatile private var instance: Store? = null
        fun get(context: Context): Store = instance ?: synchronized(this) {
            instance ?: Store(context.applicationContext).also { instance = it }
        }
    }
}
