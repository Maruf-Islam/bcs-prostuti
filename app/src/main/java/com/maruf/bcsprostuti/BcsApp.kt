package com.maruf.bcsprostuti

import android.app.Application
import com.maruf.bcsprostuti.notify.SafetyNetWorker
import kotlinx.coroutines.launch

class BcsApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.notifier.createChannels()
        container.scope.launch { container.routineTick() }
        SafetyNetWorker.enqueue(this)
    }
}
