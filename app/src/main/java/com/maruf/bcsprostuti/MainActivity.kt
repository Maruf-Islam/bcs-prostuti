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

/** Always opens on আজ. */
class MainActivity : ComponentActivity() {
    private val openToday = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val container = (application as BcsApp).container
        setContent {
            val knobs by container.settings.knobs.collectAsStateWithLifecycle()
            BcsTheme(themeSetting = knobs.theme) {
                AppRoot(container, openToday)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openToday.tryEmit(Unit)
    }

    override fun onResume() {
        super.onResume()
        val container = (application as BcsApp).container
        lifecycleScope.launch(Dispatchers.IO) { container.routineTick() }
    }

    companion object {
        const val EXTRA_OPEN_TODAY = "open_today"
    }
}
