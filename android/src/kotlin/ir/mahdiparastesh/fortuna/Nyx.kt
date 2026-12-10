package ir.mahdiparastesh.fortuna

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Context.NOTIFICATION_SERVICE
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import ir.mahdiparastesh.fortuna.ctrl.Dropbox
import ir.mahdiparastesh.fortuna.ctrl.Sexbook
import ir.mahdiparastesh.fortuna.data.Vita
import ir.mahdiparastesh.fortuna.sect.TodayWidget
import ir.mahdiparastesh.fortuna.util.AndroidUtils
import ir.mahdiparastesh.fortuna.util.NumberUtils
import ir.mahdiparastesh.fortuna.util.NumberUtils.toKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.chrono.ChronoLocalDate
import java.time.temporal.ChronoField
import java.time.temporal.ChronoUnit

/** Awakens every night at 12 AM and performs various actions. */
class Nyx : BroadcastReceiver() {

    companion object {
        /** Implicit broadcasts were restricted since Android 8,
         * therefore we need to explicitly call targets. */
        private const val MAIN_BROADCAST = "ir.mahdiparastesh.fortuna.NYX"
        private const val NTF_CHANNEL_ID = "remind"
        private const val NTF_ID = 378

        fun alarm(c: Context) {
            (c.getSystemService(Context.ALARM_SERVICE) as? AlarmManager)?.setInexactRepeating(
                AlarmManager.RTC,
                LocalDate
                    .now()
                    .plus(1, ChronoUnit.DAYS)
                    .atTime(0, 0, 0)
                    .toInstant(OffsetDateTime.now().offset)
                    .toEpochMilli(),
                NumberUtils.A_DAY, broadcast(c)
            )
        }

        private fun broadcast(c: Context): PendingIntent = PendingIntent.getBroadcast(
            c, 0,
            Intent(c, Nyx::class.java).setAction(MAIN_BROADCAST),
            PendingIntent.FLAG_IMMUTABLE
        )

        @Suppress("unused")
        fun test(c: Context) {
            broadcast(c).send()
        }

        fun cancelNotification(c: Context) {
            (c.getSystemService(NOTIFICATION_SERVICE) as NotificationManager)
                .cancel(NTF_ID)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != MAIN_BROADCAST) {
            when (intent.action) {
                Intent.ACTION_BOOT_COMPLETED -> alarm(context)
            }
            return
        }

        val c = context.applicationContext as Fortuna

        // today
        TodayWidget.externalUpdate(c)
        Main.handler?.obtainMessage(Main.HANDLE_NEW_DAY)?.sendToTarget()

        // remind the user to score the recent day if already has not
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
            == PackageManager.PERMISSION_GRANTED
        ) {
            val date = c.chronology.dateNow().minus(1, ChronoUnit.DAYS)
            val score = Vita(c).getOrDefault(date.toKey(), null)
                ?.get(date[ChronoField.DAY_OF_MONTH] - 1)
            if (score == null) howWasYourDay(c, date)
        }

        // backup
        c.backupVita()
        val dropbox = Dropbox(c)
        if (dropbox.isAuthenticated())
            CoroutineScope(Dispatchers.IO).launch { dropbox.backup() }

        // Sexbook
        if (Sexbook.isInstalled(c)) c.sendBroadcast(
            Intent(MAIN_BROADCAST).setComponent(
                ComponentName(Sexbook.PACKAGE, Sexbook.NOTIFICATION_ACTIONS_RECEIVER)
            )
        )
    }

    private fun howWasYourDay(c: Fortuna, date: ChronoLocalDate) {
        val nm = c.getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(
                NTF_CHANNEL_ID, c.getString(R.string.ntfReminderTitle),
                NotificationManager.IMPORTANCE_LOW
            ).apply { description = c.getString(R.string.ntfReminderDesc) }
        )
        nm.notify(
            NTF_ID, Notification.Builder(c, NTF_CHANNEL_ID)
                .setSmallIcon(R.drawable.logo_monochrome)
                .setColor(c.resources.getColor(R.color.CP, c.theme))
                .setContentTitle(c.getString(R.string.ntfReminder))
                .setContentIntent(AndroidUtils.openInDate(c, date, 0))
                .setAutoCancel(true)
                .setShowWhen(false)
                .build()
        )
    }
}
