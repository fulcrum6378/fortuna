package ir.mahdiparastesh.fortuna.data

/**
 * Subset of [Vita] for managing months.
 *
 * We shall never re-design [diebus], [emojis] and [verba] as data classes
 * in exchange for high performance.
 */
class Luna(
    length: Int,
    var default: Float? = null,
    var emoji: String? = null,
    var verbum: String? = null,
) {
    val diebus: Array<Float?> = Array(length) { null }
    val emojis: Array<String?> = Array(length) { null }
    val verba: Array<String?> = Array(length) { null }

    operator fun get(index: Int): Float? = diebus[index]

    fun set(i: Int, score: Float?, emoji: String?, verbum: String?) {
        if (i != -1) {
            diebus[i] = score
            verba[i] = verbum?.ifBlank { null }
            emojis[i] = emoji?.ifBlank { null }
        } else {
            default = score
            this.verbum = verbum?.ifBlank { null }
            this.emoji = emoji?.ifBlank { null }
        }
    }

    fun isEmpty() = diebus.all { it == null } && default == null

    fun statScores(maxDays: Int): ArrayList<Float>? {
        if (maxDays == 0) return null
        val scores = arrayListOf<Float>()
        for (v in 0 until maxDays)
            (this[v] ?: default)?.let { scores.add(it) }
        return scores
    }

    fun sum(maxDays: Int): Float? {
        val scores = statScores(maxDays) ?: return null
        return if (scores.isEmpty()) 0f else scores.sum()
    }

    fun mean(maxDays: Int): Float? {
        val scores = statScores(maxDays) ?: return null
        return if (scores.isEmpty()) 0f else scores.sum() / scores.size
    }

    fun mode(maxDays: Int): Float? {
        val scores = statScores(maxDays) ?: return null
        val scoreRepetitions = hashMapOf<Float, Int>()
        for (score in scores) {
            if (score !in scoreRepetitions)
                scoreRepetitions[score] = 1
            else
                scoreRepetitions[score] = scoreRepetitions[score]!! + 1
        }
        return scoreRepetitions.toSortedMap { _, v -> v.toInt() }.toList().getOrNull(0)?.first
    }
}
