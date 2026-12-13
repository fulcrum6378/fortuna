package ir.mahdiparastesh.fortuna.data

data class Dies(
    val score: Float?,
    val emoji: String?,
    val verbum: String?,
    val defaultScore: Float?,
    val defaultEmoji: String?,
) {
    fun score() = score ?: defaultScore
}
