package ir.mahdiparastesh.fortuna.sect

import android.annotation.SuppressLint
import android.app.Dialog
import android.content.res.ColorStateList
import android.graphics.Paint
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.RippleDrawable
import android.graphics.drawable.ShapeDrawable
import android.graphics.drawable.shapes.RectShape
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
import ir.mahdiparastesh.fortuna.databinding.BackupDialogBinding
import ir.mahdiparastesh.fortuna.util.AndroidUtils
import ir.mahdiparastesh.fortuna.util.BaseDialogue
import ir.mahdiparastesh.fortuna.util.NumberUtils.z
import ir.mahdiparastesh.fortuna.util.UiTools.color
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.temporal.ChronoField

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

        if (c.dropbox == null) c.dropbox = Dropbox(c.c)
        b.updateDropbox()
        val buttonCornerSize = resources.getDimension(R.dimen.mediumCornerSize)
        b.backup.background = createButtonDrawable(
            ShapeAppearanceModel.Builder()
                .setBottomLeftCorner(CornerFamily.CUT, buttonCornerSize)
                .build()
        )
        b.dropbox.background = createButtonDrawable(
            ShapeAppearanceModel.Builder()
                .setBottomRightCorner(CornerFamily.CUT, buttonCornerSize)
                .build()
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

    private fun createButtonDrawable(shapeAppearanceModel: ShapeAppearanceModel) = LayerDrawable(
        arrayOf(
            RippleDrawable(
                ColorStateList.valueOf(
                    c.color(com.google.android.material.R.attr.colorPrimaryVariant)
                ), null, MaterialShapeDrawable(shapeAppearanceModel)
            ),
            ShapeDrawable(RectShape()).apply {
                paint.style = Paint.Style.STROKE
                paint.color = resources.getColor(R.color.backupButtonStroke, c.theme)
                paint.strokeWidth = resources.getDimension(R.dimen.backupButtonStrokeWidth)
                // I could not apply the mask above on this stroke so it appear where it should not
                // but is hardly visible.
            },
        )
    )
}
