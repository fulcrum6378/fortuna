package ir.mahdiparastesh.fortuna.ctrl

import android.database.sqlite.SQLiteDatabase
import androidx.annotation.WorkerThread
import ir.mahdiparastesh.fortuna.Fortuna
import java.io.File

class Database(private val c: Fortuna) {

    companion object {
        const val TABLE_VARIABILIS = "variabilis"
    }

    private var db: SQLiteDatabase? = null
    var path: String? = null

    @WorkerThread
    private fun getDB(): SQLiteDatabase {
        if (db != null) return db!!

        val dirPath = "${c.dataDir}/databases/"
        val dir = File(dirPath)
        if (!dir.exists()) dir.mkdirs()
        if (path == null) path = "$dirPath/fortuna.db"
        val file = File(path!!)
        val isCreated = !file.exists()
        db = SQLiteDatabase.openDatabase(
            path!!, null, SQLiteDatabase.CREATE_IF_NECESSARY, null
        )

        if (isCreated) {
            db!!.execSQL(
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
            db!!.execSQL(
                "CREATE INDEX index_${TABLE_VARIABILIS}_date ON $TABLE_VARIABILIS (`date`)"
            )
        }
        return db!!
    }

    @WorkerThread
    fun releaseDB() {
        db?.close()
        db = null
    }


    @WorkerThread
    fun insertVar(luna: String, dies: Int, score: Float, emoji: String?, verbum: String?) {
        getDB().execSQL(
            "INSERT OR REPLACE INTO $TABLE_VARIABILIS VALUES (?, ?, ?, ?)",
            arrayOf<Any?>(getVarId(luna, dies), score, emoji, verbum)
        )
        //releaseDB()
    }

    @WorkerThread
    fun deleteVar(luna: String, dies: Int) {
        getDB().execSQL(
            "DELETE FROM $TABLE_VARIABILIS WHERE date = ?",
            arrayOf<Any>(getVarId(luna, dies))
        )
        //releaseDB()
    }

    fun getVarId(luna: String, dies: Int): Int =
        "${luna.replace(".", "")}$dies".toInt()

    fun insertAll() {
        getDB().beginTransaction()
        for ((key, luna) in c.vita) {
            if (luna.default != null)
                insertVar(key, 0, luna.default!!, luna.emoji, luna.verbum)
            for (i in luna.diebus.indices) {
                if (luna[i] != null) insertVar(
                    key, i + 1, luna[i]!!,
                    luna.emojis[i], luna.verba[i]
                )
            }
        }
        getDB().setTransactionSuccessful()
        getDB().endTransaction()
        releaseDB()
    }
}
