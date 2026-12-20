package ir.mahdiparastesh.fortuna.ctrl

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import androidx.core.database.getFloatOrNull
import androidx.core.database.getStringOrNull
import androidx.core.database.sqlite.transaction
import ir.mahdiparastesh.fortuna.Fortuna
import ir.mahdiparastesh.fortuna.R
import ir.mahdiparastesh.fortuna.data.Dies
import ir.mahdiparastesh.fortuna.data.Luna
import ir.mahdiparastesh.fortuna.data.Vita
import ir.mahdiparastesh.fortuna.util.AndroidUtils.iterate
import ir.mahdiparastesh.fortuna.util.NumberUtils.dbVariabilisId
import ir.mahdiparastesh.fortuna.util.NumberUtils.toKey
import java.io.File
import java.io.FileInputStream
import java.time.chrono.ChronoLocalDate

/**
 * Controls the primary SQLite database of Fortuna.
 *
 * Note: SQLite databases are not required to be closed.
 */
class Database(private val c: Fortuna) {

    companion object {
        private const val TBL_VARIABILIS = "variabilis"
        private const val TBL_MUTABILIS = "mutabilis"
    }

    private val file: File by lazy { c.getDatabasePath("fortuna.db") }
    private val db: SQLiteDatabase by lazy {
        val isCreated = !file.exists()
        val theDB = SQLiteDatabase.openOrCreateDatabase(file, null)
        if (isCreated) install(theDB)
        theDB
    }

    fun install(theDB: SQLiteDatabase) {
        theDB.execSQL(
            """
                CREATE TABLE $TBL_VARIABILIS (
                    date INTEGER NOT NULL UNIQUE PRIMARY KEY,
                    score REAL NOT NULL DEFAULT 0,
                    emoji TEXT,
                    verbum TEXT
                )
            """.trimIndent()
        )
        theDB.execSQL(
            "CREATE INDEX index_${TBL_VARIABILIS}_date ON $TBL_VARIABILIS (`date`)"
        )
        theDB.execSQL(
            """
                CREATE TABLE $TBL_MUTABILIS (
                    time INTEGER NOT NULL UNIQUE PRIMARY KEY,
                    date INTEGER NOT NULL,
                    from_score REAL,
                    to_score REAL,
                    from_emoji TEXT,
                    to_emoji TEXT,
                    from_verbum TEXT,
                    to_verbum TEXT
                )
            """.trimIndent()
        )

        insertVita(
            Vita.load(
                String(
                    FileInputStream(
                        File(c.filesDir, c.getString(R.string.export_file))
                    ).use { it.readBytes() }), c.chronology
            )
        )
    }


    /************************** VARIABILIS **************************/

    fun getVariabilis(date: Int): Dies {
        val isDefault = (date % 100) == 0
        val cur1 = db.rawQuery(
            "SELECT score, emoji, verbum FROM $TBL_VARIABILIS WHERE date = $date LIMIT 1",
            null
        )
        val cur2: Cursor? = if (isDefault) null else {
            val defDate = (date / 100) * 100
            db.rawQuery(
                "SELECT score, emoji, verbum FROM $TBL_VARIABILIS WHERE date = $defDate LIMIT 1",
                null
            )
        }
        val has1 = cur1.moveToNext()
        val has2 = cur2?.moveToNext() == true
        val dies = Dies(
            if (has1) cur1.getFloatOrNull(0) else null,
            if (has1) cur1.getStringOrNull(1) else null,
            if (has1) cur1.getStringOrNull(2) else null,
            if (has2) cur2.getFloatOrNull(0) else null,
            if (has2) cur2.getStringOrNull(1) else null,
        )
        cur1.close()
        cur2?.close()
        return dies
    }

    fun getLuna(key: String): Luna {
        val min = dbVariabilisId(key, 0)
        val max = min + 100
        val splitKey = key.split(".")
        val luna = Luna(
            c.chronology.date(
                splitKey[0].toInt(), splitKey[1].toInt(), 1
            ).lengthOfMonth()
        )

        db.rawQuery(
            "SELECT * FROM $TBL_VARIABILIS WHERE date >= $min AND date < $max", null
        ).iterate {
            populateLuna(luna, (getInt(0) - min) - 1)
        }
        return luna
    }

    fun getVita(): Vita {
        val vita = Vita()
        db.rawQuery("SELECT * FROM $TBL_VARIABILIS", null).iterate {
            val date = getInt(0)
            val localDate = dateFromVariabilisId(date)
            val lunaKey = localDate.toKey()
            if (lunaKey !in vita)
                vita[lunaKey] = Luna(localDate.lengthOfMonth())
            populateLuna(vita[lunaKey]!!, (date % 100) - 1)
        }
        return vita
    }

    fun Cursor.populateLuna(luna: Luna, dies: Int) {
        val score = getFloat(1)
        val emoji = getStringOrNull(2)
        val verbum = getStringOrNull(3)

        if (dies == -1) {
            luna.default = score
            luna.emoji = emoji
            luna.verbum = verbum
        } else {
            luna.diebus[dies] = score
            luna.emojis[dies] = emoji
            luna.verba[dies] = verbum
        }
    }

    fun insertVariabilis(date: Int, score: Float, emoji: String?, verbum: String?) {
        db.execSQL(
            "INSERT OR REPLACE INTO $TBL_VARIABILIS VALUES (?, ?, ?, ?)",
            arrayOf<Any?>(date, score, emoji, verbum)
        )
    }

    fun insertVita(vita: Vita) {
        db.transaction {
            for ([key, luna] in vita) {
                if (luna.default != null)
                    insertVariabilis(
                        dbVariabilisId(key, 0),
                        luna.default!!, luna.emoji, luna.verbum
                    )
                for (i in luna.diebus.indices) {
                    if (luna[i] != null) insertVariabilis(
                        dbVariabilisId(key, i + 1), luna[i]!!,
                        luna.emojis[i], luna.verba[i]
                    )
                }
            }
        }
    }

    fun deleteVariabilis(date: Int) {
        db.execSQL("DELETE FROM $TBL_VARIABILIS WHERE date = ?", arrayOf<Any>(date))
    }

    fun deleteVita() {
        db.execSQL("DELETE FROM $TBL_VARIABILIS")
    }

    fun saveVariabilis(date: Int, score: Float?, emoji: String?, verbum: String?) {
        if (score != null)
            c.db.insertVariabilis(date, score, emoji, verbum)
        else
            c.db.deleteVariabilis(date)
    }

    fun checkVariabilisExists(date: Int): Boolean =
        db.rawQuery(
            "SELECT score FROM $TBL_VARIABILIS WHERE date = $date", null
        ).use { it.count > 0 }

    fun areThereAnyVariabiles(): Boolean =
        db.rawQuery("SELECT date FROM $TBL_VARIABILIS LIMIT 1", null)
            .use { it.moveToNext() }

    fun dateFromVariabilisId(date: Int): ChronoLocalDate =
        c.chronology.date(
            date / 10000,
            (date / 100) % 100,
            if (date % 100 > 0) date % 100 else 1
        )


    /************************** MUTABILIS ***************************/
}
