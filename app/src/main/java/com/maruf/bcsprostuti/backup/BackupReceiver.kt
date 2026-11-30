package com.maruf.bcsprostuti.backup

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.maruf.bcsprostuti.BcsApp
import kotlinx.coroutines.launch
import java.io.File

/**
 * adb-only (guarded by android.permission.DUMP):
 *   BACKUP  -> writes files/backups/latest.json
 *   RESTORE -> restores from files/restore.json (put there by scripts/restore.sh)
 * Result data is "OK <path>" or "ERR <message>", visible in `am broadcast` output.
 */
class BackupReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val container = (context.applicationContext as BcsApp).container
        val pending = goAsync()
        container.scope.launch {
            try {
                when (intent.action) {
                    ACTION_BACKUP -> {
                        val f = container.backup.writeInternal()
                        pending.setResult(Activity.RESULT_OK, "OK ${f.name}", null)
                    }
                    ACTION_RESET -> {
                        container.plan.resetProgress()
                        container.routineTick()
                        pending.setResult(Activity.RESULT_OK, "OK reset", null)
                    }
                    ACTION_RESTORE -> {
                        val src = File(context.filesDir, "restore.json")
                        container.backup.restore(src.readText())
                        src.delete()
                        container.routineTick()
                        pending.setResult(Activity.RESULT_OK, "OK restored", null)
                    }
                }
            } catch (e: Exception) {
                pending.setResult(Activity.RESULT_CANCELED, "ERR ${e.message}", null)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_BACKUP = "com.maruf.bcsprostuti.action.BACKUP"
        const val ACTION_RESTORE = "com.maruf.bcsprostuti.action.RESTORE"
        const val ACTION_RESET = "com.maruf.bcsprostuti.action.RESET_PROGRESS"
    }
}
