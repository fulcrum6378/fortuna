package ir.mahdiparastesh.fortuna.ctrl

import android.database.sqlite.SQLiteDatabase
import androidx.core.database.getStringOrNull
import androidx.core.database.sqlite.transaction
import ir.mahdiparastesh.fortuna.Fortuna
import ir.mahdiparastesh.fortuna.Luna
import ir.mahdiparastesh.fortuna.Vita
import ir.mahdiparastesh.fortuna.util.AndroidUtils.iterate
import ir.mahdiparastesh.fortuna.util.NumberUtils
import java.io.File

class Database(private val c: Fortuna) {

    companion object {
        const val VARIABILIS = "variabilis"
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
                CREATE TABLE $VARIABILIS (
                    date INTEGER NOT NULL,
                    score REAL NOT NULL DEFAULT 0,
                    emoji TEXT,
                    verbum TEXT,
                    PRIMARY KEY(date)
                )
            """.trimIndent()
        )
        theDB.execSQL(
            "CREATE INDEX index_${VARIABILIS}_date ON $VARIABILIS (`date`)"
        )
    }

    fun getLuna(key: String): Luna {
        val min = getVarId(key, 0)
        val max = min + 100
        val splitKey = key.split(".")
        val luna = Luna(
            c.chronology.date(
                splitKey[0].toInt(), splitKey[1].toInt(), 1
            ).lengthOfMonth()
        )

        db.rawQuery(
            "SELECT * FROM $VARIABILIS WHERE date >= $min AND date < $max",
            null
        ).iterate {
            val dies = (getInt(0) - min) - 1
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
        return luna
    }

    fun insertVariabilis(luna: String, dies: Int, score: Float, emoji: String?, verbum: String?) {
        db.execSQL(
            "INSERT OR REPLACE INTO $VARIABILIS VALUES (?, ?, ?, ?)",
            arrayOf<Any?>(getVarId(luna, dies), score, emoji, verbum)
        )
    }

    fun deleteVariabilis(luna: String, dies: Int) {
        db.execSQL(
            "DELETE FROM $VARIABILIS WHERE date = ?",
            arrayOf<Any>(getVarId(luna, dies))
        )
    }

    fun getVarId(luna: String, dies: Int): Int =
        "${luna.replace(".", "")}${NumberUtils.z(dies)}".toInt()

    fun insertAll(vita: Vita) {
        db.transaction {
            for ([key, luna] in vita) {
                if (luna.default != null)
                    insertVariabilis(key, 0, luna.default!!, luna.emoji, luna.verbum)
                for (i in luna.diebus.indices) {
                    if (luna[i] != null) insertVariabilis(
                        key, i + 1, luna[i]!!,
                        luna.emojis[i], luna.verba[i]
                    )
                }
            }
        }
    }

    fun close() {
        db.close()
    }
}
