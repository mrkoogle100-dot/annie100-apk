package com.example.player

import android.content.ComponentName
import android.content.Context
import android.media.AudioManager
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.model.RepeatModeState
import com.example.model.Song
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class PlayerController(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var progressJob: Job? = null
    private var sleepTimerJob: Job? = null

    private var libraryLookup: Map<Long, Song> = emptyMap()

    private val _queue = MutableStateFlow<List<Song>>(emptyList())
    val queue: StateFlow<List<Song>> = _queue.asStateFlow()

    private val _currentIndex = MutableStateFlow(0)
    val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()

    private val _currentSong = MutableStateFlow<Song?>(null)
    val currentSong: StateFlow<Song?> = _currentSong.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _shuffleEnabled = MutableStateFlow(false)
    val shuffleEnabled: StateFlow<Boolean> = _shuffleEnabled.asStateFlow()

    private val _repeatMode = MutableStateFlow(RepeatModeState.OFF)
    val repeatMode: StateFlow<RepeatModeState> = _repeatMode.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(1.0f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    private val _sleepTimerMinutesLeft = MutableStateFlow<Int?>(null)
    val sleepTimerMinutesLeft: StateFlow<Int?> = _sleepTimerMinutesLeft.asStateFlow()

    private val _volumeFraction = MutableStateFlow(readCurrentMediaVolumeFraction())
    val volumeFraction: StateFlow<Float> = _volumeFraction.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _isPlaying.value = isPlaying
            if (isPlaying) startProgressPolling() else updatePositionOnce()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            syncCurrentItemFromController()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            syncCurrentItemFromController()
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            _repeatMode.value = when (repeatMode) {
                Player.REPEAT_MODE_ALL -> RepeatModeState.ALL
                Player.REPEAT_MODE_ONE -> RepeatModeState.ONE
                else -> RepeatModeState.OFF
            }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _shuffleEnabled.value = shuffleModeEnabled
        }

        override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
            _playbackSpeed.value = playbackParameters.speed
        }
    }

    fun connect() {
        if (controller != null || controllerFuture != null) return
        val sessionToken = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener({
            runCatching {
                val mc = future.get()
                controller = mc
                mc.addListener(playerListener)
                syncStateFromController()
                startProgressPolling()
            }
        }, MoreExecutors.directExecutor())
    }

    fun updateLibraryLookup(songs: List<Song>) {
        libraryLookup = songs.associateBy { it.id }
        if (_currentSong.value == null && controller?.currentMediaItem != null) {
            syncCurrentItemFromController()
        }
    }

    fun playSongs(songs: List<Song>, startIndex: Int = 0, autoPlay: Boolean = true) {
        if (songs.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, songs.lastIndex)
        _queue.value = songs
        _currentIndex.value = safeIndex
        _currentSong.value = songs[safeIndex]
        _durationMs.value = songs[safeIndex].durationMs
        _positionMs.value = 0L

        val mc = controller
        if (mc == null) {
            connect()
            scope.launch {
                repeat(20) {
                    delay(100)
                    controller?.let { readyMc ->
                        setMediaItemsAndPlay(readyMc, songs, safeIndex, autoPlay)
                        return@launch
                    }
                }
            }
            return
        }
        setMediaItemsAndPlay(mc, songs, safeIndex, autoPlay)
    }

    private fun setMediaItemsAndPlay(mc: MediaController, songs: List<Song>, startIndex: Int, autoPlay: Boolean) {
        val items = songs.map { it.toMediaItem() }
        mc.setMediaItems(items, startIndex, 0L)
        mc.prepare()
        if (autoPlay) {
            mc.play()
        }
    }

    fun playNext(song: Song) {
        val mc = controller ?: return
        val currentQueue = _queue.value.toMutableList()
        if (currentQueue.isEmpty() || mc.mediaItemCount == 0) {
            playSongs(listOf(song), 0)
            return
        }
        val insertIdx = (mc.currentMediaItemIndex + 1).coerceAtMost(currentQueue.size)
        currentQueue.add(insertIdx, song)
        _queue.value = currentQueue
        mc.addMediaItem(insertIdx, song.toMediaItem())
    }

    fun addToQueue(song: Song) {
        val mc = controller ?: return
        val currentQueue = _queue.value.toMutableList()
        if (currentQueue.isEmpty() || mc.mediaItemCount == 0) {
            playSongs(listOf(song), 0)
            return
        }
        currentQueue.add(song)
        _queue.value = currentQueue
        mc.addMediaItem(song.toMediaItem())
    }

    fun removeFromQueue(index: Int) {
        val mc = controller ?: return
        val currentQueue = _queue.value.toMutableList()
        if (index !in currentQueue.indices || index >= mc.mediaItemCount) return
        currentQueue.removeAt(index)
        _queue.value = currentQueue
        mc.removeMediaItem(index)
        syncCurrentItemFromController()
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val mc = controller ?: return
        val currentQueue = _queue.value.toMutableList()
        if (fromIndex !in currentQueue.indices || toIndex !in currentQueue.indices) return
        val item = currentQueue.removeAt(fromIndex)
        currentQueue.add(toIndex, item)
        _queue.value = currentQueue
        mc.moveMediaItem(fromIndex, toIndex)
        syncCurrentItemFromController()
    }

    fun skipToQueueIndex(index: Int) {
        val mc = controller ?: return
        if (index in 0 until mc.mediaItemCount) {
            mc.seekTo(index, 0L)
            mc.play()
        }
    }

    fun clearQueue() {
        controller?.clearMediaItems()
        _queue.value = emptyList()
        _currentSong.value = null
        _currentIndex.value = 0
        _isPlaying.value = false
        _positionMs.value = 0L
        _durationMs.value = 0L
    }

    fun togglePlayPause() {
        val mc = controller ?: return
        if (mc.isPlaying) {
            mc.pause()
        } else {
            if (mc.playbackState == Player.STATE_IDLE && mc.mediaItemCount > 0) {
                mc.prepare()
            }
            mc.play()
        }
    }

    fun pause() {
        controller?.pause()
    }

    fun skipNext() {
        val mc = controller ?: return
        if (mc.hasNextMediaItem()) {
            mc.seekToNextMediaItem()
            mc.play()
        } else if (mc.mediaItemCount > 0) {
            mc.seekTo(0, 0L)
            mc.play()
        }
    }

    fun skipPrevious() {
        val mc = controller ?: return
        if (mc.currentPosition > 3500L) {
            mc.seekTo(0L)
        } else if (mc.hasPreviousMediaItem()) {
            mc.seekToPreviousMediaItem()
            mc.play()
        } else if (mc.mediaItemCount > 0) {
            mc.seekTo(mc.mediaItemCount - 1, 0L)
            mc.play()
        }
    }

    fun seekTo(positionMs: Long) {
        val mc = controller ?: return
        val dur = mc.duration.takeIf { it > 0 } ?: _durationMs.value
        val clamped = positionMs.coerceIn(0L, dur.coerceAtLeast(0L))
        mc.seekTo(clamped)
        _positionMs.value = clamped
    }

    fun seekBy(deltaMs: Long) {
        val current = controller?.currentPosition ?: _positionMs.value
        seekTo(current + deltaMs)
    }

    fun toggleShuffle() {
        val mc = controller ?: return
        mc.shuffleModeEnabled = !mc.shuffleModeEnabled
        _shuffleEnabled.value = mc.shuffleModeEnabled
    }

    fun cycleRepeatMode() {
        val mc = controller ?: return
        val next = when (_repeatMode.value) {
            RepeatModeState.OFF -> Player.REPEAT_MODE_ALL
            RepeatModeState.ALL -> Player.REPEAT_MODE_ONE
            RepeatModeState.ONE -> Player.REPEAT_MODE_OFF
        }
        mc.repeatMode = next
    }

    fun setPlaybackSpeed(speed: Float) {
        val safeSpeed = speed.coerceIn(0.5f, 2.0f)
        controller?.setPlaybackSpeed(safeSpeed)
        _playbackSpeed.value = safeSpeed
    }

    fun setMediaVolumeFraction(fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        if (audioManager != null) {
            val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val target = (clamped * max).toInt().coerceIn(0, max)
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        }
        _volumeFraction.value = clamped
    }

    fun refreshVolume() {
        _volumeFraction.value = readCurrentMediaVolumeFraction()
    }

    fun setSleepTimer(minutes: Int?) {
        sleepTimerJob?.cancel()
        if (minutes == null || minutes <= 0) {
            _sleepTimerMinutesLeft.value = null
            return
        }
        sleepTimerJob = scope.launch {
            var remaining = minutes
            while (remaining > 0 && isActive) {
                _sleepTimerMinutesLeft.value = remaining
                delay(60_000L)
                remaining--
            }
            if (isActive) {
                _sleepTimerMinutesLeft.value = null
                controller?.pause()
            }
        }
    }

    private fun readCurrentMediaVolumeFraction(): Float {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 0.7f
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val cur = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        return (cur.toFloat() / max.toFloat()).coerceIn(0f, 1f)
    }

    private fun syncStateFromController() {
        val mc = controller ?: return
        _isPlaying.value = mc.isPlaying
        _shuffleEnabled.value = mc.shuffleModeEnabled
        _repeatMode.value = when (mc.repeatMode) {
            Player.REPEAT_MODE_ALL -> RepeatModeState.ALL
            Player.REPEAT_MODE_ONE -> RepeatModeState.ONE
            else -> RepeatModeState.OFF
        }
        _playbackSpeed.value = mc.playbackParameters.speed
        syncCurrentItemFromController()
    }

    private fun syncCurrentItemFromController() {
        val mc = controller ?: return
        val idx = mc.currentMediaItemIndex
        _currentIndex.value = idx.coerceAtLeast(0)
        val mediaId = mc.currentMediaItem?.mediaId?.toLongOrNull()
        if (mediaId != null) {
            val fromQueue = _queue.value.firstOrNull { it.id == mediaId }
            val resolved = fromQueue ?: libraryLookup[mediaId]
            if (resolved != null) {
                _currentSong.value = resolved
            }
        }
        val dur = mc.duration
        if (dur > 0) {
            _durationMs.value = dur
        } else {
            _durationMs.value = _currentSong.value?.durationMs ?: 0L
        }
        _positionMs.value = mc.currentPosition.coerceAtLeast(0L)
    }

    private fun startProgressPolling() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                updatePositionOnce()
                delay(250L)
            }
        }
    }

    private fun updatePositionOnce() {
        val mc = controller ?: return
        _positionMs.value = mc.currentPosition.coerceAtLeast(0L)
        val dur = mc.duration
        if (dur > 0) _durationMs.value = dur
    }

    private fun Song.toMediaItem(): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setArtworkUri(artworkUri)
            .build()
        return MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(contentUri)
            .setMediaMetadata(metadata)
            .build()
    }

    fun release() {
        progressJob?.cancel()
        sleepTimerJob?.cancel()
        controller?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        controller = null
    }
}
