package ir.mahdiparastesh.fortuna.ctrl

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.core.database.sqlite.transaction
import ir.mahdiparastesh.fortuna.Vita
import ir.mahdiparastesh.fortuna.util.NumberUtils
import java.io.File

class Database(private val c: Context) {

    companion object {
        const val TABLE_VARIABILIS = "variabilis"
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
                CREATE TABLE $TABLE_VARIABILIS (
                    date INTEGER NOT NULL,
                    score REAL NOT NULL DEFAULT 0,
                    emoji TEXT,
                    verbum TEXT,
                    PRIMARY KEY(date)
                )
            """.trimIndent()
        )
        theDB.execSQL(
            "CREATE INDEX index_${TABLE_VARIABILIS}_date ON $TABLE_VARIABILIS (`date`)"
        )
    }

    fun insertVariabilis(luna: String, dies: Int, score: Float, emoji: String?, verbum: String?) {
        db.execSQL(
            "INSERT OR REPLACE INTO $TABLE_VARIABILIS VALUES (?, ?, ?, ?)",
            arrayOf<Any?>(getVarId(luna, dies), score, emoji, verbum)
        )
    }

    fun deleteVariabilis(luna: String, dies: Int) {
        db.execSQL(
            "DELETE FROM $TABLE_VARIABILIS WHERE date = ?",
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
