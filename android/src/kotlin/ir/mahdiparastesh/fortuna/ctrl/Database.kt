package ir.mahdiparastesh.fortuna.ctrl

import android.database.sqlite.SQLiteDatabase
import androidx.core.database.getStringOrNull
import androidx.core.database.sqlite.transaction
import ir.mahdiparastesh.fortuna.Fortuna
import ir.mahdiparastesh.fortuna.R
import ir.mahdiparastesh.fortuna.data.Luna
import ir.mahdiparastesh.fortuna.data.Vita
import ir.mahdiparastesh.fortuna.util.AndroidUtils.iterate
import ir.mahdiparastesh.fortuna.util.NumberUtils.dbVariabilisId
import java.io.File
import java.io.FileInputStream

/**
 * Manages a SQLite database.
 *
 * SQLite databases are not required to be closed.
 */
class Database(private val c: Fortuna) {

    companion object {
        const val VARIABILIS = "variabilis"
        const val CHANGE = "change"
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
                    date INTEGER NOT NULL UNIQUE PRIMARY KEY,
                    score REAL NOT NULL DEFAULT 0,
                    emoji TEXT,
                    verbum TEXT
                )
            """.trimIndent()
        )
        theDB.execSQL(
            "CREATE INDEX index_${VARIABILIS}_date ON $VARIABILIS (`date`)"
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

    fun getVita(): Vita {
        val vita = Vita()
        // TODO
        return vita
    }

    fun insertVariabilis(luna: String, dies: Int, score: Float, emoji: String?, verbum: String?) {
        db.execSQL(
            "INSERT OR REPLACE INTO $VARIABILIS VALUES (?, ?, ?, ?)",
            arrayOf<Any?>(dbVariabilisId(luna, dies), score, emoji, verbum)
        )
    }

    fun insertVita(vita: Vita) {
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

    fun deleteVariabilis(luna: String, dies: Int) {
        db.execSQL(
            "DELETE FROM $VARIABILIS WHERE date = ?",
            arrayOf<Any>(dbVariabilisId(luna, dies))
        )
    }

    fun deleteVita() {
        db.execSQL("DELETE FROM $VARIABILIS")
    }

    fun saveVariabilis(luna: String, dies: Int, score: Float?, emoji: String?, verbum: String?) {
        if (score != null)
            c.db.insertVariabilis(luna, dies, score, emoji, verbum)
        else
            c.db.deleteVariabilis(luna, dies)
    }

    fun areThereAnyVariabiles(): Boolean =
        db.rawQuery("SELECT COUNT(date) FROM $VARIABILIS", null)
            .use { it.getLong(0) } > 0
}
