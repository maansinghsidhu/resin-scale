package com.northfield.resinscale

import android.app.Application
import com.google.firebase.FirebaseApp
import com.northfield.resinscale.data.ai.SlabVoidAnalyzerRepository
import com.northfield.resinscale.data.billing.PlayBillingManager
import com.northfield.resinscale.data.local.PreferencesRepository
import com.northfield.resinscale.data.local.ResinDatabase
import com.northfield.resinscale.data.remote.CloudSyncRepository
import com.northfield.resinscale.service.PotLifeTimerController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ResinScaleApp : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: ResinDatabase
        private set
    lateinit var preferencesRepository: PreferencesRepository
        private set
    lateinit var billingManager: PlayBillingManager
        private set
    lateinit var slabAnalyzerRepository: SlabVoidAnalyzerRepository
        private set
    lateinit var cloudSyncRepository: CloudSyncRepository
        private set
    lateinit var timerController: PotLifeTimerController
        private set

    override fun onCreate() {
        super.onCreate()
        runCatching {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
        }
        database = ResinDatabase.getInstance(this)
        preferencesRepository = PreferencesRepository(this)
        billingManager = PlayBillingManager(this)
        slabAnalyzerRepository = SlabVoidAnalyzerRepository(this)
        cloudSyncRepository = CloudSyncRepository(this, database, preferencesRepository)
        timerController = PotLifeTimerController(this, preferencesRepository)

        appScope.launch {
            database.ensureSeedData()
            val prefs = preferencesRepository.getSnapshot()
            if (BuildConfig.DEBUG) {
                billingManager.setPreviewPro(prefs.previewProEnabled)
            }
            timerController.restoreFromSaved(
                batchName = prefs.activeTimerBatchName,
                totalSeconds = prefs.activeTimerTotalSeconds,
                targetEpochMs = prefs.activeTimerTargetEpochMs,
            )
            cloudSyncRepository.refreshState()
        }
    }
}
