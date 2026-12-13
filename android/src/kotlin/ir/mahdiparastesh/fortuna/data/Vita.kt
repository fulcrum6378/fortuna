package ir.mahdiparastesh.fortuna.data

import java.io.IOException
import java.io.StringReader
import java.time.chrono.Chronology

/** Representation of the VITA file type as [HashMap]<String, [Luna]> */
class Vita : HashMap<String, Luna>() {

    fun dumpAndEncode() = dump(this).encodeToByteArray()

    companion object {
        const val MAX_RANGE = 3f

        fun load(text: String, chronology: Chronology): Vita {
            val vita = Vita()
            var key: String? = null
            var dies = 0
            for (ln in StringReader(text).readLines()) try {
                if (key == null) {
                    if (!ln.startsWith('@')) continue
                    val sn = ln.split(";", limit = 3)
                    val s = sn[0].split("~")
                    key = s[0].substring(1)
                    val splitKey = key.split(".")
                    vita[key] = Luna(
                        chronology.date(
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
                    vita[key]!!.apply {
                        diebus[dies] = (s.getOrNull(1) ?: s[0]).toFloat()
                        emojis[dies] = sn.getOrNull(1)?.ifBlank { null }
                        verba[dies] = sn.getOrNull(2)?.loadVitaText()
                        size += ln.length + 1L
                    }
                    dies++
                }
            } catch (e: Exception) {
                throw IOException(
                    "Luna $key Dies $dies threw ${e.javaClass.simpleName}\n${e.stackTraceToString()}"
                )
            }
            return vita
        }

        /** Dumps Vita data into a string to be written in a *.vita file. */
        fun dump(vita: Vita): String = StringBuilder().apply {
            var hasVerbum: Boolean
            vita.toSortedMap().forEach { [k, luna] ->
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

        private fun String.loadVitaText() =
            replace("\\n", "\n")

        private fun String.saveVitaText() =
            replace("\n", "\\n")

        private fun Float.writeScore(): String =
            if (this % 1f == 0f) toInt().toString() else toString()
    }
}


