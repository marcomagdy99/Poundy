package com.masarifi.app

import android.app.Application
import com.masarifi.app.data.AppPrefs
import com.masarifi.app.data.MasarifiRepository
import com.masarifi.app.data.db.MasarifiDatabase
import com.masarifi.app.receiver.CommitmentReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MasarifiApp : Application() {
    lateinit var database: MasarifiDatabase
        private set
    lateinit var prefs: AppPrefs
        private set
    lateinit var repository: MasarifiRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = MasarifiDatabase.get(this)
        prefs = AppPrefs(this)
        repository = MasarifiRepository(this, database, prefs)
        CoroutineScope(Dispatchers.IO).launch {
            repository.seedDefaultsIfNeeded()
        }
        CommitmentReminderScheduler.scheduleDaily(this)
    }
}
