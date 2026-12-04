package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesManager
import com.example.data.lyrics.LyricsRepository
import com.example.data.repository.DuplicateScannerRepository
import com.example.data.repository.MusicLibraryScanner
import com.example.data.repository.MusicRepository
import com.example.player.AudioEffectManager
import com.example.player.PlaybackService
import com.example.player.PlayerController

class HdMusicApplication : Application() {

    lateinit var database: AppDatabase
        private set
    lateinit var preferencesManager: PreferencesManager
        private set
    lateinit var libraryScanner: MusicLibraryScanner
        private set
    lateinit var musicRepository: MusicRepository
        private set
    lateinit var lyricsRepository: LyricsRepository
        private set
    lateinit var duplicateRepository: DuplicateScannerRepository
        private set
    lateinit var audioEffectManager: AudioEffectManager
        private set
    lateinit var playerController: PlayerController
        private set

    override fun onCreate() {
        super.onCreate()
        createPlaybackNotificationChannel()

        database = AppDatabase.getInstance(this)
        preferencesManager = PreferencesManager(this)
        libraryScanner = MusicLibraryScanner(this)
        musicRepository = MusicRepository(this, database, libraryScanner)
        lyricsRepository = LyricsRepository(this, database.lyricsDao())
        duplicateRepository = DuplicateScannerRepository(this, database.duplicateHistoryDao())
        audioEffectManager = AudioEffectManager(this)
        playerController = PlayerController(this)
    }

    private fun createPlaybackNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                PlaybackService.NOTIFICATION_CHANNEL_ID,
                getString(R.string.playback_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Media playback controls for HD Music Player"
                setShowBadge(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }
    }
}
