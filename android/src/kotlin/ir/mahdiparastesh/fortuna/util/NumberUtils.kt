package ir.mahdiparastesh.fortuna.util

import ir.mahdiparastesh.fortuna.ctrl.Database
import java.time.chrono.ChronoLocalDate
import java.time.temporal.ChronoField

object NumberUtils {
    const val A_DAY = 86400000L

    fun Float?.displayScore(isMean: Boolean): String =
        if (this != 0f) (this?.toString() ?: (if (!isMean) "?" else "_")) else "0"

    /**
     * Fills a String with a number and zeroes before it. (e.g. 2 -> "02")
     *
     * @param n number
     * @param ideal the desired length of the returned string
     */
    fun z(n: Any?, ideal: Int = 2): String {
        var s = n.toString()
        var neg = false
        if (s.startsWith("-")) {
            s = s.substring(1)
            neg = true
        }
        while (s.length < ideal) s = "0$s"
        return if (!neg) s else "-$s"
    }

    fun ChronoLocalDate.toKey(): String =
        "${z(get(ChronoField.YEAR), 4)}.${z(get(ChronoField.MONTH_OF_YEAR))}"

    fun Numeral?.write(i: Int) = this?.of(i) ?: i.toString()

    /** Converts a number picker integer into a Fortuna score. */
    fun Int.toScore() = -(toFloat() - 6f) / 2f

    /** Converts a Fortuna score into a number picker integer. */
    fun Float.toVariabilis() = (-(this * 2f) + 6f).toInt()

    /**
     * Groups the digits of a number triply (both integral and fractional ones).
     * e.g. 6401 -> 6,401 or 1234.5678 -> 1,234.567,8
     *
     * @param fractionLimit cut the fraction numbers since this position
     */
    fun Number.groupDigits(fractionLimit: Int = 0): String {
        val i: String
        var f: String? = null
        toString().split(".").also {
            if (it.size == 2) f = it[1]
            i = it[0]
        }
        val ret = StringBuilder()

        // group the integral digits
        var left = 0
        for (ii in i.length - 1 downTo 0) {
            ret.insert(0, i[ii])
            left++
            if (left % 3 == 0 && ii != 0) ret.insert(0, ",")
        }

        // group the fractional digits (if available)
        if (f != null) {
            ret.append(".")
            var right = 0
            for ([ff, element] in f.withIndex()) {
                ret.append(element)
                right++
                if (fractionLimit in 1 downTo right) break
                if (right % 3 == 0 && ff != 0 && ff < f.length - 1) ret.append(",")
            }
        }
        return "$ret"
    }

    /** Explains bytes for humans. */
    fun showBytes(units: Array<String>, length: Long): String {
        var unit = 0
        var nominalSize = length.toDouble()
        while ((nominalSize / 1024.0) > 1.0) {
            nominalSize /= 1024.0
            unit++
            if (unit == units.size - 1) break
        }
        return units[unit].format(nominalSize.toInt())
    }

    /** Converts a luna key and a day number into a Variabilis ID used in [Database]. */
    fun dbVariabilisId(luna: String, dies: Int): Int =
        "${luna.replace(".", "")}${z(dies)}".toInt()

    /** Converts a date into a Variabilis ID used in [Database]. */
    fun dbVariabilisId(date: ChronoLocalDate): Int =
        (date[ChronoField.YEAR] * 10000) +
                (date[ChronoField.MONTH_OF_YEAR] * 100) +
                date[ChronoField.DAY_OF_MONTH]

    /** Converts a date into a Variabilis ID used in [Database]. */
    fun dbVariabilisId(year: Int, month: Int, day: Int): Int =
        (year * 10000) + (month * 100) + day
}
