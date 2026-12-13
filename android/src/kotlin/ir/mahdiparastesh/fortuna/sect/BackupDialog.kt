package ir.mahdiparastesh.fortuna.sect

import android.annotation.SuppressLint
import android.app.Dialog
import android.content.res.ColorStateList
import android.graphics.drawable.RippleDrawable
import android.os.Bundle
import android.view.View
import android.widget.Toast
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.shape.CornerFamily
import com.google.android.material.shape.MaterialShapeDrawable
import com.google.android.material.shape.ShapeAppearanceModel
import ir.mahdiparastesh.fortuna.Fortuna
import ir.mahdiparastesh.fortuna.R
import ir.mahdiparastesh.fortuna.ctrl.Dropbox
import ir.mahdiparastesh.fortuna.data.Vita
import ir.mahdiparastesh.fortuna.databinding.BackupDialogBinding
import ir.mahdiparastesh.fortuna.util.AndroidUtils
import ir.mahdiparastesh.fortuna.util.BaseDialogue
import ir.mahdiparastesh.fortuna.util.NumberUtils.z
import ir.mahdiparastesh.fortuna.util.UiTools.color
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.FileInputStream
import java.time.temporal.ChronoField

/**
 * A dialog box which shows statuses of the automatic daily backed-up file
 * and lets the user control it with 3 primary action buttons:
 *
 * - Backup: manually backs up the data.
 * - Restore: overwrites the backup file on the main file.
 * - Export: exports the backup file.
 *
 * Plus a switch button for enabling/disabling automatic [Dropbox] backups
 */
class BackupDialog : BaseDialogue() {

    companion object {
        const val TAG = "backup"
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val b = BackupDialogBinding.inflate(layoutInflater)

        b.updateStatus()
        b.backup.setOnClickListener {
            if (c.dropbox!!.isAuthenticated()) CoroutineScope(Dispatchers.IO).launch {
                val res = c.dropbox!!.backup()
                withContext(Dispatchers.Main) {
                    b.updateStatus()
                    Toast.makeText(
                        c, if (res) R.string.dropboxSuccess
                        else R.string.dropboxFailure,
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
        b.restore.setOnClickListener {
            MaterialAlertDialogBuilder(c).apply {
                setTitle(R.string.restore)
                setMessage(
                    c.resources.getString(R.string.backupRestoreSure, lastBackup())
                )
                setPositiveButton(R.string.yes) { _, _ ->
                    c.c.db.insertVita(
                        Vita.load(FileInputStream(c.c.vitaCache).use { it.readBytes() }
                            .toString(Charsets.UTF_8), c.c.chronology)
                    )
                    c.updateGrid()
                    Toast.makeText(c, R.string.done, Toast.LENGTH_LONG).show()
                }
                setNegativeButton(R.string.no, null)
            }.show()
        }
        b.export.setOnClickListener {
            /*if (!c.c.vitaCache.exists()) return@setOnClickListener
            c.sendFile(
                FileInputStream(c.c.vitaCache).use { it.readBytes() },
                R.string.backup_file
            )*/
            c.sendFile(c.c.db.getVita().dumpAndEncode(), R.string.backup_file)
        }

        if (c.dropbox == null) c.dropbox = Dropbox(c.c)
        b.updateDropbox()
        b.dropbox.background = RippleDrawable(
            ColorStateList.valueOf(
                c.color(com.google.android.material.R.attr.colorPrimaryVariant)
            ), null, MaterialShapeDrawable(
                ShapeAppearanceModel.Builder().apply {
                    val dim = resources.getDimension(R.dimen.mediumCornerSize)
                    setBottomLeftCorner(CornerFamily.CUT, dim)
                    setBottomRightCorner(CornerFamily.CUT, dim)
                }.build()
            )
        )

        return MaterialAlertDialogBuilder(c).apply {
            setIcon(R.drawable.backup)
            setTitle(R.string.backup)
            setMessage(R.string.backupDesc)
            setView(b.root)
        }.create()
    }

    override fun isCancelable(): Boolean = true

    /** @return the human-readable modification date of the backup. */
    private fun lastBackup(): String {
        val time = c.c.sp.getLong(Fortuna.SP_LAST_BACKUP_TIME, -1L)
        if (time == -1L) return getString(R.string.never)
        val dt = c.c.dateTimeFromTimestamp(time)
        val d = dt.first
        val t = dt.second
        return "${z(d[ChronoField.YEAR], 4)}.${z(d[ChronoField.MONTH_OF_YEAR])}." +
                "${z(d[ChronoField.DAY_OF_MONTH])} - ${z(t[ChronoField.HOUR_OF_DAY])}:" +
                "${z(t[ChronoField.MINUTE_OF_HOUR])}:${z(t[ChronoField.SECOND_OF_MINUTE])}"
    }

    /** Updates the modification date of the backup file. */
    private fun BackupDialogBinding.updateStatus() {
        status.text = getString(
            R.string.backupStatus, lastBackup(),
            AndroidUtils.showBytes(c, c.c.vitaCache.length())
        )
    }

    /** Checks whether the user has logged in to Dropbox and update the UI accordingly. */
    @SuppressLint("SetTextI18n")
    private fun BackupDialogBinding.updateDropbox() {
        val auth = c.dropbox!!.isAuthenticated()

        dropbox.text = getString(R.string.dropbox) +
                (getString(if (auth) R.string.cloudOn else R.string.cloudOff))
        dropbox.setOnClickListener(
            if (!auth) View.OnClickListener {
                c.dropbox!!.login(c) { updateDropbox() }
            } else View.OnClickListener {
                MaterialAlertDialogBuilder(c).apply {
                    setTitle(R.string.logout)
                    setMessage(R.string.dropboxLogoutSure)
                    setPositiveButton(R.string.yes) { _, _ ->
                        CoroutineScope(Dispatchers.IO).launch {
                            c.dropbox!!.logout()
                            withContext(Dispatchers.Main) { updateDropbox() }
                        }
                    }
                    setNegativeButton(R.string.no, null)
                }.show()
            }
        )
    }
}
