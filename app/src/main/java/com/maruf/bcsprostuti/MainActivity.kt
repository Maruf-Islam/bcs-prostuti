package com.maruf.bcsprostuti

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.maruf.bcsprostuti.ui.AppRoot
import com.maruf.bcsprostuti.ui.theme.BcsTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch

/** Always opens on আজ (the update notification's "Open app" opens Settings → Updates instead). */
class MainActivity : ComponentActivity() {
    /** Tab to switch to: "today" (any notification) or "settings" (update notification). replay = 1 so onCreate's survives. */
    private val openTab = MutableSharedFlow<String>(replay = 1, extraBufferCapacity = 1)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val container = (application as BcsApp).container
        if (intent?.getBooleanExtra(EXTRA_OPEN_PROMPTS, false) == true) container.openPrompts.value = true
        if (intent?.getBooleanExtra(EXTRA_OPEN_RECALL, false) == true) container.openRecall.value = true
        if (intent?.getBooleanExtra(EXTRA_OPEN_SETTINGS, false) == true) openTab.tryEmit("settings")
        setContent {
            val knobs by container.settings.knobs.collectAsStateWithLifecycle()
            BcsTheme(themeSetting = knobs.theme) { AppRoot(container, openTab) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_PROMPTS, false)) (application as BcsApp).container.openPrompts.value = true
        if (intent.getBooleanExtra(EXTRA_OPEN_RECALL, false)) (application as BcsApp).container.openRecall.value = true
        openTab.tryEmit(if (intent.getBooleanExtra(EXTRA_OPEN_SETTINGS, false)) "settings" else "today")
    }

    override fun onResume() {
        super.onResume()
        val container = (application as BcsApp).container
        lifecycleScope.launch(Dispatchers.IO) {
            container.routineTick()
            // the web version's heatmap: every day the app is opened counts as active
            runCatching { com.maruf.bcsprostuti.core.Activity.recordOpen(container.db.kv(), container.plan.today()) }
        }
    }

    companion object {
        const val EXTRA_OPEN_TODAY = "open_today"
        const val EXTRA_OPEN_PROMPTS = "open_prompts"
        const val EXTRA_OPEN_RECALL = "open_recall"
        const val EXTRA_OPEN_SETTINGS = "open_settings"
    }
}
