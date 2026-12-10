package ir.mahdiparastesh.fortuna.data

import ir.mahdiparastesh.fortuna.Fortuna
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.StringReader

/**
 * Representation of the VITA file type as [HashMap]<String, [Luna]>
 *
 * We need the whole Vita loaded on startup for search and statistics;
 * so we put the whole data in a single file.
 */
class Vita(
    private val c: Fortuna,
    file: File? = null,
    text: String? = null,
) : HashMap<String, Luna>() {

    init {
        if (text != null) load(text)
        else {
            val f: File = file ?: c.stored
            if (f.exists())
                load(String(FileInputStream(f).use { it.readBytes() }))
        }
    }

    /**
     * Loads Vita data from a given string.
     *
     * Takes 100~140 milliseconds to load 286 KBs.
     */
    private fun load(text: String) {
        var key: String? = null
        var dies = 0
        for (ln in StringReader(text).readLines()) try {
            if (key == null) {
                if (!ln.startsWith('@')) continue
                val sn = ln.split(";", limit = 3)
                val s = sn[0].split("~")
                key = s[0].substring(1)
                val splitKey = key.split(".")
                this[key] = Luna(
                    c.chronology.date(
                        splitKey[0].toInt(),
                        splitKey[1].toInt(),
                        1
                    ).lengthOfMonth(),
                    s.getOrNull(1)?.toFloat(),
                    sn.getOrNull(1)?.ifBlank { null },
                    sn.getOrNull(2)?.loadVitaText(),
                    ln.length + 1L
                )
                dies = 0
            } else {
                if (ln.isEmpty()) {
                    key = null
                    continue; }
                val sn = ln.split(";", limit = 3)
                val s = sn[0].split(":")
                if (s.size == 2) dies = s[0].toInt() - 1
                this[key].diebus[dies] = (s.getOrNull(1) ?: s[0]).toFloat()
                this[key].emojis[dies] = sn.getOrNull(1)?.ifBlank { null }
                this[key].verba[dies] = sn.getOrNull(2)?.loadVitaText()
                this[key].size += ln.length + 1L
                dies++
            }
        } catch (e: Exception) {
            throw IOException(
                "Luna $key Dies $dies threw ${e.javaClass.simpleName}\n${e.stackTraceToString()}"
            )
        }
    }

    /** Dumps Vita data into a string to be written in a *.vita file. */
    private fun dump(): String = StringBuilder().apply {
        var hasVerbum: Boolean
        this@Vita.toSortedMap().forEach { [k, luna] ->
            append("@$k")
            luna.default?.also { score ->
                append("~${score.writeScore()}")
                hasVerbum = luna.verbum?.isNotBlank() == true
                if (luna.emoji?.isNotBlank() == true)
                    append(";${luna.emoji!!}")
                else if (hasVerbum)
                    append(";")
                if (hasVerbum)
                    append(";${luna.verbum!!.saveVitaText()}")
            }
            append("\n")

            var skipped = false
            for (d in luna.diebus.indices) {
                if (luna.diebus[d] == null) {
                    skipped = true
                    continue; }
                if (skipped) {
                    append("${d + 1}:")
                    skipped = false
                }
                append(luna.diebus[d]!!.writeScore())
                hasVerbum = luna.verba[d]?.isNotBlank() == true
                if (luna.emojis[d]?.isNotBlank() == true)
                    append(";${luna.emojis[d]!!}")
                else if (hasVerbum)
                    append(";")
                if (hasVerbum)
                    append(";${luna.verba[d]!!.saveVitaText()}")
                append("\n")
            }
            append("\n")
        }
    }.toString()

    override operator fun get(key: String): Luna {
        if (!containsKey(key))
            this[key] = Luna(c.lunaToDate(key).lengthOfMonth())
        return super.get(key)!!
    }

    fun save() {
        reform()
        FileOutputStream(c.stored).use { fos ->
            fos.write(dump().encodeToByteArray())
        }
    }

    /** Reforms the Vita data and dumps it to be exported. */
    fun export(): ByteArray {
        reform()
        return dump().encodeToByteArray()
    }

    /** Removes all empty entries. */
    fun reform() {
        val removal = arrayListOf<String>()
        for ([key, luna] in this) {
            if (luna.isEmpty() && key != c.luna)
                removal.add(key)
        }
        for (r in removal) remove(r)
    }

    /** Checks it there are any valuable data in the Vita. */
    fun hasData(): Boolean {
        for ([_, luna] in this)
            if (!luna.isEmpty())
                return true
        return false
    }


    companion object {
        const val MAX_RANGE = 3f

        private fun String.loadVitaText() =
            replace("\\n", "\n")

        private fun String.saveVitaText() =
            replace("\n", "\\n")

        private fun Float.writeScore(): String =
            if (this % 1f == 0f) toInt().toString() else toString()
    }
}


