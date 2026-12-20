package com.mamustique

import android.app.Application
import com.mamustique.data.local.MusicDatabase
import com.mamustique.data.repository.CoverArtLoader
import com.mamustique.data.repository.MusicRepository
import com.mamustique.data.repository.SettingsRepository

class AppContainer(context: android.content.Context) {
    val database: MusicDatabase = MusicDatabase.build(context)
    val musicRepository: MusicRepository = MusicRepository(context, database)
    val settingsRepository: SettingsRepository = SettingsRepository(context)
    val coverArtLoader: CoverArtLoader = CoverArtLoader(context)
}

class MaMusiqueApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
