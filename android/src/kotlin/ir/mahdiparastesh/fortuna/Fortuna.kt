package ir.mahdiparastesh.fortuna

import android.app.Application
import android.content.SharedPreferences
import android.content.res.Configuration
import ir.mahdiparastesh.chrono.IranianChronology
import ir.mahdiparastesh.fortuna.ctrl.Database
import ir.mahdiparastesh.fortuna.sect.TodayWidget
import ir.mahdiparastesh.fortuna.util.NumberUtils.toKey
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.chrono.ChronoLocalDate
import java.time.chrono.Chronology
import java.time.chrono.HijrahChronology
import java.time.chrono.IsoChronology
import java.time.temporal.ChronoField

class Fortuna : Application() {

    /** Main [ir.mahdiparastesh.fortuna.Vita] object used across a Fortuna application */
    lateinit var vita: Vita

    /** Default Vita file */
    val stored: File by lazy { File(filesDir, getString(R.string.export_file)) }

    /** A copy of [stored] as a backup */
    val backup: File by lazy { File(filesDir, getString(R.string.backup_file)) }

    /** Default calendar type used across a Fortuna application */
    @Suppress("KotlinConstantConditions")
    val chronology: Chronology = when (BuildConfig.FLAVOR) {
        "iranian" -> IranianChronology.INSTANCE
        "gregorian" -> IsoChronology.INSTANCE
        else -> throw IllegalStateException("Unknown chronology type!")
    }

    /** A calendar used for navigating at main pages */
    lateinit var date: ChronoLocalDate

    /** A [ir.mahdiparastesh.fortuna.Luna] key for navigating at main pages */
    lateinit var luna: String

    /** A calendar that indicates today */
    lateinit var todayDate: ChronoLocalDate

    /** A [ir.mahdiparastesh.fortuna.Luna] key that indicates this month */
    lateinit var todayLuna: String

    /** Main settings of this application (<code>settings.xml</code>) */
    val sp: SharedPreferences by lazy { getSharedPreferences("settings", MODE_PRIVATE) }

    val db: Database by lazy { Database(this) }


    override fun onCreate() {
        super.onCreate()
        date = chronology.dateNow()
        luna = date.toKey()
        vita = Vita(this)
        updateToday()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        TodayWidget.externalUpdate(this)
    }

    fun isLandscape() =
        resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    /** Updates [todayDate] and [todayLuna]. */
    fun updateToday() {
        todayDate = chronology.dateNow()
        todayLuna = todayDate.toKey()
    }

    /** Creates a ChronoLocalDate out of a [ir.mahdiparastesh.fortuna.Luna] key. */
    fun lunaToDate(luna: String): ChronoLocalDate {
        val spl = luna.split(".")
        return chronology.date(spl[0].toInt(), spl[1].toInt(), 1)
    }

    /**
     * Calculates the maximum date for getting a mean value for statistics, ignores the future.
     * @return null if the given month is the future
     */
    fun maximaForStats(date: ChronoLocalDate, key: String): Int? =
        if (key == todayLuna)  // this month
            todayDate[ChronoField.DAY_OF_MONTH]
        else if (date.isBefore(todayDate))  // past months
            date.lengthOfMonth()
        else  // future months
            null

    /** Copies data from [stored] into [backup]. */
    fun backupVita() {
        FileOutputStream(backup).use { fos ->
            fos.write(FileInputStream(stored).use { it.readBytes() })
        }
    }

    /**
     * Other calendar types used for elaboration
     *
     * All supported calendar types are:
     * - Humanist Iranian calendar ([IranianChronology])
     * - Gregorian calendar ([IsoChronology])
     * - Islamic Hijri calendar ([HijrahChronology])
     *
     * JapaneseChronology is apparently faulty!
     * MinguoChronology and ThaiBuddhistChronology are the same as Gregorian;
     * except that their year numbering is different.
     * Anyway Buddha was ascetic and an opponent of Hedonism; so he has no place in Fortuna!
     * Islam and Arabs are more hedonistic than the Indian philosophers and Christianity!
     *
     * @return a list of the supported chronology instances except the one being used ([chronology])
     */
    fun otherChronologies(): List<Chronology> = arrayOf(
        IranianChronology.INSTANCE,
        IsoChronology.INSTANCE,
        HijrahChronology.INSTANCE,
    ).filter { it != chronology }

    fun dateTimeFromTimestamp(millis: Long): Pair<ChronoLocalDate, LocalTime> {
        val dateTime = Instant
            .ofEpochMilli(millis)
            .atZone(ZoneId.systemDefault())
        val date = chronology.date(dateTime)
        return Pair(date, dateTime.toLocalTime())
    }

    /** Returns a visible name for this Chronology. */
    fun chronologyName(chronology: Chronology): String = getString(
        when (chronology) {
            is IranianChronology -> R.string.calIranian
            is IsoChronology -> R.string.calGregorian
            is HijrahChronology -> R.string.calIslamic
            else -> throw IllegalStateException(
                "Please add a string resource for this new Chronology."
            )
        }
    )


    companion object {
        const val VITA_MIME_TYPE = "application/octet-stream"

        /* ----- keys of all shared preferences ----- */
        const val SP_NUMERAL_TYPE = "numeral_type"
        const val SP_NUMERAL_TYPE_DEF = "0"  // defaults to Arabic
        const val SP_VARIABILIS_LUNA = "variabilis_luna"
        const val SP_VARIABILIS_DIES = "variabilis_dies"
        const val SP_VARIABILIS_SCORE = "variabilis_score"
        const val SP_VARIABILIS_EMOJI = "variabilis_emoji"
        const val SP_VARIABILIS_VERBUM = "variabilis_verbum"
        const val SP_SEARCH_INCLUSIVE = "search_inclusive"
        const val SP_DROPBOX_CREDENTIAL = "dropbox_credential"
    }
}
