package com.maruf.bcsprostuti.settings

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.maruf.bcsprostuti.notify.AlarmScheduler
import com.maruf.bcsprostuti.ui.components.StitchCard
import com.maruf.bcsprostuti.ui.theme.BcsTheme

data class SetupStatus(val notifications: Boolean, val exactAlarms: Boolean, val battery: Boolean) {
    val allGood: Boolean get() = notifications && exactAlarms && battery
}

fun setupStatus(context: Context): SetupStatus {
    val notif = (Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
        NotificationManagerCompat.from(context).areNotificationsEnabled()
    val exact = AlarmScheduler(context).canScheduleExact()
    val pm = context.getSystemService(PowerManager::class.java)
    val battery = pm.isIgnoringBatteryOptimizations(context.packageName)
    return SetupStatus(notif, exact, battery)
}

/**
 * The 3 things that keep reminders alive on Xiaomi/Samsung/Realme. Compact mode (Today screen) only
 * appears while something is missing.
 */
@SuppressLint("BatteryLife")
@Composable
fun SetupChecklist(compact: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        tick++
        onPauseOrDispose { }
    }
    val status = remember(tick) { setupStatus(context) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }
    if (compact && status.allGood) return

    StitchCard(modifier.padding(horizontal = if (compact) 16.dp else 0.dp, vertical = 8.dp)) {
        Text(
            if (compact) "রিমাইন্ডার চালু রাখতে ঠিক করুন" else "সেটআপ চেকলিস্ট",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.width(4.dp))
        SetupLine("নোটিফিকেশন অনুমতি", status.notifications) {
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                context.startActivity(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                )
            }
        }
        SetupLine("সঠিক সময়ে অ্যালার্ম", status.exactAlarms) {
            if (Build.VERSION.SDK_INT >= 31) {
                context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")))
            }
        }
        SetupLine("ব্যাটারি অপ্টিমাইজেশন বন্ধ", status.battery) {
            context.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${context.packageName}")))
        }
        if (!compact) {
            Text(
                "Xiaomi/Redmi/Realme/Oppo: অ্যাপ ইনফো → Autostart চালু করুন, আর ব্যাটারি → \"No restrictions\" দিন। " +
                    "Samsung: সেটিংস → ব্যাটারি → Background usage limits → \"Never sleeping apps\"-এ এই অ্যাপ যোগ করুন।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun SetupLine(label: String, ok: Boolean, onFix: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            if (ok) "✓" else "✗",
            color = if (ok) BcsTheme.colors.success else BcsTheme.colors.red,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.width(28.dp),
        )
        Column(Modifier.weight(1f)) { Text(label, style = MaterialTheme.typography.bodyLarge) }
        if (!ok) FilledTonalButton(onClick = onFix) { Text("ঠিক করুন") }
    }
}
