package com.lyricsflow.player.code

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.annotation.OptIn
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Player.REPEAT_MODE_ALL
import androidx.media3.common.Player.REPEAT_MODE_OFF
import androidx.media3.common.Player.REPEAT_MODE_ONE
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaController
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import androidx.media3.session.SessionToken
import cn.lyric.getter.api.API
import cn.lyric.getter.api.data.ExtraData
import cn.lyric.getter.api.tools.Tools
import coil.imageLoader
import coil.request.ImageRequest
import coil.size.Precision
import com.blankj.utilcode.util.ResourceUtils.getDrawable
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.CompletableJob
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.collections.buildList
import com.lyricsflow.player.MainActivity
import com.lyricsflow.player.R
import com.lyricsflow.player.code.MediaController.mediaControl
import com.lyricsflow.player.code.MediaController.mediaSession
import com.lyricsflow.player.code.MediaController.musicPlaying
import com.lyricsflow.player.code.MediaController.onServiceRunning
import com.lyricsflow.player.code.rpc.DiscordRpcManager
import com.lyricsflow.player.code.utils.lrc.LyricsFlowApi
import com.lyricsflow.player.code.utils.lrc.LyricsflowLrcFactory
import com.lyricsflow.player.code.utils.lrc.LyricsflowParsedLyricData
import com.lyricsflow.player.code.utils.lrc.LyricsflowTtmlFactory
import com.lyricsflow.player.code.utils.player.FadeExo
import com.lyricsflow.player.code.utils.player.FadeExo.fadePause
import com.lyricsflow.player.code.utils.player.FadeExo.fadePlay
import com.lyricsflow.player.code.utils.player.AutoMixEngine
import com.lyricsflow.player.code.utils.player.DualExoPlayer
import com.lyricsflow.player.data.libraries.MusicLibrary
import com.lyricsflow.player.data.libraries.MusicLibrary.toMediaItem
import com.lyricsflow.player.data.libraries.MusicLibrary.toLyricsflowMediaItem
import com.lyricsflow.player.data.libraries.PlayListV1
import com.lyricsflow.player.data.libraries.PlayStatus
import com.lyricsflow.player.data.libraries.SettingsLibrary
import com.lyricsflow.player.data.libraries.LyricsflowMediaItem
import com.lyricsflow.player.data.libraries.thumb
import com.lyricsflow.player.data.libraries.uri
import com.lyricsflow.player.data.objects.MainViewModelObject
import com.lyricsflow.player.data.objects.MediaViewModelObject

@Stable
object MediaController {
    @Volatile
    private var controllerInitializationStarted = false

    @Stable
    val mainMusicList: List<LyricsflowMediaItem>
        get() = MusicLibrary.songs

    @Stable
    var playingMusicList = mutableStateOf<List<LyricsflowMediaItem>?>(null)

    @Stable
    var nextInQueueMusicList = mutableStateOf<List<LyricsflowMediaItem>>(emptyList())

    @Stable
    var historyMusicList = mutableStateOf<List<LyricsflowMediaItem>>(emptyList())

    @Stable
    var orderedPlayingMusicList = mutableStateOf<List<LyricsflowMediaItem>>(emptyList())

    @Stable
    var queueShuffleEnabled = mutableStateOf(false)

    @Stable
    var mediaControl: MediaController? = null

    @Stable
    var musicPlaying = mutableStateOf<LyricsflowMediaItem?>(null)

    @Stable
    var mediaSession: MediaSession? = null

    private var statusBarLyricHandler: Handler? = null
    private var checkHookStatusRunnable: Runnable? = null
    private var updateLyricsRunnable: Runnable? = null

    fun ensureInitialized(context: Context) {
        if (mediaControl != null || controllerInitializationStarted) {
            return
        }

        controllerInitializationStarted = true
        val applicationContext = context.applicationContext
        val sessionToken = SessionToken(applicationContext, ComponentName(applicationContext, LyricsflowPlaybackService::class.java))
        val controllerFuture = androidx.media3.session.MediaController.Builder(applicationContext, sessionToken).buildAsync()

        controllerFuture.addListener(
            {
                runCatching {
                    mediaControl = controllerFuture.get()
                    CoroutineScope(Dispatchers.IO).launch {
                        restoreSavedQueueState(play = false)
                    }
                }.onFailure {
                    controllerInitializationStarted = false
                }
            },
            MoreExecutors.directExecutor()
        )
    }

    private suspend fun restoreSavedQueueState(play: Boolean) {
        val playListData = MusicLibrary.loadPlayList()
        val playStatusData = MusicLibrary.loadPlayStatus()
        val songsByUri = MusicLibrary.songs.mapNotNull { song ->
            song.uri?.toString()?.let { uri -> uri to song }
        }.toMap()

        val restoredMusic = playListData.musicPlayingUri
            ?.let { songsByUri[it] }
            ?: playListData.musicPlaying
            ?: playStatusData.music

        if (restoredMusic == null) {
            return
        }

        val restoredPlayingMusicList = playListData.playingMusicUris
            ?.mapNotNull { songsByUri[it] }
            ?: playListData.playingMusicList
            ?: emptyList()

        val restoredNextInQueueMusicList = playListData.nextInQueueMusicUris
            ?.mapNotNull { songsByUri[it] }
            ?: playListData.nextInQueueMusicList
            ?: emptyList()

        val restoredHistoryMusicList = playListData.historyMusicUris
            ?.mapNotNull { songsByUri[it] }
            ?: playListData.historyMusicList
            ?: emptyList()

        restoreQueueState(
            restoredMusic,
            restoredPlayingMusicList,
            restoredNextInQueueMusicList,
            restoredHistoryMusicList,
            playStatusData.position,
            playListData.shuffleModeEnabled || playStatusData.shuffleModeEnabled,
            playStatusData.repeatMode,
            play
        )
    }

    fun onServiceRunning() {
        val handler = Handler(Looper.getMainLooper())
        val lyricAPI by lazy { API() }
        var lastLyric = listOf<Pair<Float, String>>()
        val base64 = Tools.drawableToBase64(getDrawable(R.drawable.lyricsflow_icon_notification)!!)
        var statusBarLyricEnabled: Boolean
        var hooked = false

        statusBarLyricHandler?.let { existingHandler ->
            checkHookStatusRunnable?.let { existingHandler.removeCallbacks(it) }
            updateLyricsRunnable?.let { existingHandler.removeCallbacks(it) }
        }

        statusBarLyricHandler = handler

        checkHookStatusRunnable = object : Runnable {
            override fun run() {
                hooked = lyricAPI.hasEnable
                SettingsLibrary.StatusBarLyricHooked = hooked
                handler.postDelayed(this, 1500)
            }
        }

        updateLyricsRunnable = object : Runnable {
            override fun run() {
                var nextDelay = 500L
                runCatching {
                    var currentLyricIndex: Int
                    var isPlaying: Boolean?
                    var liveTime: Long

                    isPlaying = mediaControl?.isPlaying

                    runCatching {
                        currentLyricIndex = MainViewModelObject.syncLyricIndex.intValue

                        if (isPlaying == true) {
                            liveTime = mediaControl?.currentPosition ?: 0

                            val lrcEntries = MediaViewModelObject.lrcEntries.value

                            val nextIndex = lrcEntries.nextLyricIndex(liveTime)

                            val sendLyric = fun() {
                                try {
                                    MainViewModelObject.syncLyricIndex.intValue = currentLyricIndex
                                    statusBarLyricEnabled = SettingsLibrary.StatusBarLyricEnabled


                                    val line = lrcEntries[currentLyricIndex]
                                    if (line == lastLyric) {
                                        return
                                    }

                                    val lyric = StringBuffer("")
                                    line.forEachIndexed { charIndex, char ->
                                        if (charIndex >= line.size - 1) return@forEachIndexed
                                        lyric.append(char.second)
                                    }

                                    val lyricResult = lyric.toString()

                                    if (statusBarLyricEnabled && hooked) {
                                        lyricAPI.sendLyric(
                                            lyricResult,
                                            extra = ExtraData().apply {
                                                customIcon = true
                                                base64Icon = base64
                                            }
                                        )
                                    }

                                    // LyricsflowPlaybackService().sendLyricTicker(lyricResult)

                                    lastLyric = line
                                } catch (_: Exception) {
                                }
                            }

                            if (nextIndex != -1) {
                                if (nextIndex - 1 != currentLyricIndex) {
                                    currentLyricIndex = nextIndex - 1
                                }
                                if (currentLyricIndex != -1) {
                                    sendLyric()
                                }
                            } else if (currentLyricIndex != lrcEntries.size - 1) {
                                currentLyricIndex = lrcEntries.size - 1
                                if (currentLyricIndex != -1) {
                                    sendLyric()
                                }
                            }

                            val nextLyricTime = lrcEntries.getOrNull(currentLyricIndex + 1)?.firstOrNull()?.first?.toLong()
                            if (nextLyricTime != null) {
                                nextDelay = (nextLyricTime - liveTime).coerceIn(70L, 500L)
                            }
                        }
                    }
                }

                handler.postDelayed(this, nextDelay)
            }
        }

        checkHookStatusRunnable?.let { handler.post(it) }
        updateLyricsRunnable?.let { handler.post(it) }
    }

    private fun List<List<Pair<Float, String>>>.nextLyricIndex(liveTime: Long): Int {
        var low = 0
        var high = lastIndex
        var result = -1

        while (low <= high) {
            val middle = (low + high) ushr 1
            val lineTime = getOrNull(middle)?.firstOrNull()?.first ?: return -1
            if (lineTime >= liveTime) {
                result = middle
                high = middle - 1
            } else {
                low = middle + 1
            }
        }

        return result
    }

    fun stopStatusBarLyricUpdater() {
        statusBarLyricHandler?.let { handler ->
            checkHookStatusRunnable?.let { handler.removeCallbacks(it) }
            updateLyricsRunnable?.let { handler.removeCallbacks(it) }
        }
        statusBarLyricHandler = null
        checkHookStatusRunnable = null
        updateLyricsRunnable = null
    }



    @Volatile
    var customUploadedLyricsForMediaId: Pair<String, String>? = null

    /**
     * Streams an online LyricsFlow / Apple Music catalog track (`loadRemoteTrack` & `queueContextualWithSimilar` in `upload.js`).
     */
    suspend fun playOnlineTrack(
        track: LyricsFlowApi.CatalogTrackResult,
        contextTracks: List<LyricsFlowApi.CatalogTrackResult> = emptyList(),
        shuffleModeEnabled: Boolean = false,
        appendSimilar: Boolean = true
    ) {
        val targetItem = with(LyricsFlowApi) { track.toLyricsflowMediaItem() }
        val baseList = if (contextTracks.isNotEmpty()) {
            contextTracks.map { with(LyricsFlowApi) { it.toLyricsflowMediaItem() } }
        } else {
            listOf(targetItem)
        }

        prepare(
            music = targetItem,
            thisMusicList = baseList,
            shuffleModeEnabled = shuffleModeEnabled,
            play = true
        )

        if (appendSimilar && baseList.size <= 3) {
            CoroutineScope(Dispatchers.IO).launch {
                val similar = LyricsFlowApi.fetchSimilarSongs(track.id, track.artist)
                    .filter { it.id != track.id }
                    .take(12)
                if (similar.isNotEmpty()) {
                    val similarItems = similar.map { with(LyricsFlowApi) { it.toLyricsflowMediaItem() } }
                    addToQueue(similarItems)
                }
            }
        }
    }

    /**
     * Plays a locally picked audio file with an optional paired `.ttml` / `.lrc` file (`upload.js` Local Upload).
     */
    suspend fun playUploadedLocalTrack(
        audioUri: android.net.Uri,
        title: String,
        artist: String,
        album: String = "Local Upload",
        pairedLyricContent: String? = null
    ) {
        val mediaId = "upload_${System.currentTimeMillis()}"
        if (!pairedLyricContent.isNullOrBlank()) {
            customUploadedLyricsForMediaId = mediaId to pairedLyricContent
        }
        val item = LyricsflowMediaItem(
            uri = audioUri,
            mediaId = mediaId,
            mimeType = "audio/*",
            title = title.ifBlank { "Uploaded Track" },
            writer = artist.ifBlank { "Unknown Artist" },
            compilation = null,
            composer = null,
            artists = artist.ifBlank { "Unknown Artist" },
            album = album,
            albumArtists = artist.ifBlank { "Unknown Artist" },
            thumb = null,
            trackNumber = 1,
            discNumber = 1,
            genre = null,
            recordingDay = null,
            recordingMonth = null,
            recordingYear = null,
            releaseYear = null,
            artistId = null,
            albumId = null,
            genreId = null,
            author = artist,
            addDate = System.currentTimeMillis(),
            duration = 0L,
            modifiedDate = System.currentTimeMillis(),
            cdTrackNumber = 1
        )
        prepare(item, listOf(item), play = true)
    }

    suspend fun prepare(
        music: LyricsflowMediaItem,
        thisMusicList: List<LyricsflowMediaItem>,
        position: Long = 0L,
        shuffleModeEnabled: Boolean = false,
        repeatMode: Int? = null,
        play: Boolean = true
    ) {
        if (thisMusicList.isEmpty()) {
            return
        }

        val targetIndex = thisMusicList.indexOfFirst { it.uri == music.uri }.let {
            if (it == -1) {
                0
            } else {
                it
            }
        }
        val currentMusic = thisMusicList[targetIndex]
        val orderedQueue = if (shuffleModeEnabled) {
            buildList {
                add(currentMusic)
                addAll(
                    thisMusicList.filterIndexed { index, _ ->
                        index != targetIndex
                    }.shuffled()
                )
            }
        } else {
            thisMusicList
        }
        val currentQueueIndex = if (shuffleModeEnabled) {
            0
        } else {
            targetIndex
        }

        val resolvedRepeatMode = repeatMode ?: withContext(Dispatchers.Main) {
            mediaControl?.repeatMode ?: REPEAT_MODE_OFF
        }

        withContext(Dispatchers.Main) {
            MediaViewModelObject.isBuffering.value = play
            MediaViewModelObject.isLoadingLyrics.value = true
            mediaControl?.setMediaItems(
                orderedQueue.map { it.toMediaItem() },
                currentQueueIndex,
                position
            )
            mediaControl?.prepare()
            mediaControl?.repeatMode = resolvedRepeatMode
            mediaControl?.let { LyricsflowPlaybackService().setCustomButtons(it) }
        }

        nextInQueueMusicList.value = emptyList()
        orderedPlayingMusicList.value = orderedQueue
        queueShuffleEnabled.value = shuffleModeEnabled
        syncQueueState(orderedQueue, currentQueueIndex, currentMusic, false)

        if (play) {
            withContext(Dispatchers.Main) {
                mediaControl?.fadePlay()
            }
        }

        saveQueueState()
    }

    suspend fun addToQueue(music: LyricsflowMediaItem): Boolean {
        return addToQueue(listOf(music))
    }

    suspend fun addToQueue(musicList: List<LyricsflowMediaItem>): Boolean {
        if (musicList.isEmpty()) {
            return false
        }

        val controller = mediaControl ?: return false
        val currentQueue = currentQueueSnapshot(controller)

        if (currentQueue.isEmpty()) {
            prepare(
                musicList.first(),
                musicList,
                play = false,
                shuffleModeEnabled = queueShuffleEnabled.value
            )
            return true
        }

        val currentIndex = withContext(Dispatchers.Main) {
            controller.currentMediaItemIndex.coerceAtLeast(0)
        }
        val currentNextInQueue = nextInQueueMusicList.value
        val insertAt = (currentIndex + 1 + currentNextInQueue.size).coerceAtMost(currentQueue.size)

        val updatedQueue = currentQueue.toMutableList().also {
            it.addAll(insertAt, musicList)
        }

        withContext(Dispatchers.Main) {
            controller.addMediaItems(insertAt, musicList.map { it.toMediaItem() })
        }

        nextInQueueMusicList.value = currentNextInQueue + musicList
        orderedPlayingMusicList.value = updatedQueue
        syncQueueState(updatedQueue, currentIndex, consumeNextInQueue = false)
        saveQueueState()

        return true
    }

    suspend fun playNext(musicList: List<LyricsflowMediaItem>): Boolean {
        return addToQueue(musicList)
    }

    suspend fun toggleShuffleMode(): Boolean {
        val controller = mediaControl ?: return false
        val currentQueue = currentQueueSnapshot(controller)

        if (currentQueue.isEmpty()) {
            queueShuffleEnabled.value = !queueShuffleEnabled.value
            withContext(Dispatchers.Main) {
                controller.shuffleModeEnabled = false
                LyricsflowPlaybackService().setCustomButtons(controller)
            }
            saveQueueState()
            return true
        }

        val currentIndex = withContext(Dispatchers.Main) {
            controller.currentMediaItemIndex.coerceAtLeast(0)
        }
        val updatedShuffleEnabled = !queueShuffleEnabled.value
        val history = currentQueue.take(currentIndex)
        val currentMusic = currentQueue.getOrNull(currentIndex) ?: return false
        val currentNextInQueue = nextInQueueMusicList.value
        val upcoming = currentQueue.drop(currentIndex + 1 + currentNextInQueue.size)
        val updatedQueue = if (updatedShuffleEnabled) {
            buildList {
                addAll(history)
                add(currentMusic)
                addAll(currentNextInQueue)
                addAll(upcoming.shuffled())
            }
        } else {
            currentQueue
        }

        withContext(Dispatchers.Main) {
            controller.shuffleModeEnabled = false
            if (upcoming.isNotEmpty()) {
                controller.replaceMediaItems(
                    currentIndex + 1 + currentNextInQueue.size,
                    controller.mediaItemCount,
                    updatedQueue.drop(currentIndex + 1 + currentNextInQueue.size).map { it.toMediaItem() }
                )
            }
            LyricsflowPlaybackService().setCustomButtons(controller)
        }

        orderedPlayingMusicList.value = updatedQueue
        queueShuffleEnabled.value = updatedShuffleEnabled
        syncQueueState(updatedQueue, history.size, currentMusic, false)
        saveQueueState()

        return true
    }

    suspend fun restoreQueueState(
        music: LyricsflowMediaItem,
        upcomingMusicList: List<LyricsflowMediaItem>,
        nextInQueue: List<LyricsflowMediaItem>,
        historyQueue: List<LyricsflowMediaItem>,
        position: Long,
        shuffleModeEnabled: Boolean,
        repeatMode: Int,
        play: Boolean = false,
    ) {
        val restoredQueue = buildList {
            addAll(historyQueue)
            add(music)
            addAll(nextInQueue)
            addAll(upcomingMusicList)
        }

        if (restoredQueue.isEmpty()) {
            return
        }

        val currentQueueIndex = historyQueue.size.coerceAtMost(restoredQueue.lastIndex)

        withContext(Dispatchers.Main) {
            mediaControl?.setMediaItems(
                restoredQueue.map { it.toMediaItem() },
                currentQueueIndex,
                position
            )
            mediaControl?.prepare()
            mediaControl?.repeatMode = repeatMode
            mediaControl?.shuffleModeEnabled = false
            mediaControl?.let { LyricsflowPlaybackService().setCustomButtons(it) }
        }

        nextInQueueMusicList.value = nextInQueue
        orderedPlayingMusicList.value = restoredQueue
        queueShuffleEnabled.value = shuffleModeEnabled
        syncQueueState(restoredQueue, currentQueueIndex, music, false)

        if (play) {
            withContext(Dispatchers.Main) {
                mediaControl?.fadePlay()
            }
        }

        saveQueueState()
    }

    suspend fun skipToNextInQueueItem(index: Int): Boolean {
        val controller = mediaControl ?: return false
        val currentIndex = withContext(Dispatchers.Main) {
            controller.currentMediaItemIndex.coerceAtLeast(0)
        }

        return skipToQueueIndex(controller, currentIndex + 1 + index)
    }

    suspend fun skipToUpNextItem(index: Int): Boolean {
        val controller = mediaControl ?: return false
        val currentIndex = withContext(Dispatchers.Main) {
            controller.currentMediaItemIndex.coerceAtLeast(0)
        }
        val targetIndex = currentIndex + 1 + nextInQueueMusicList.value.size + index

        return skipToQueueIndex(controller, targetIndex)
    }

    suspend fun moveUpNextToNextQueue(index: Int): Boolean {
        val controller = mediaControl ?: return false
        val currentQueue = currentQueueSnapshot(controller)
        val currentIndex = withContext(Dispatchers.Main) {
            controller.currentMediaItemIndex.coerceAtLeast(0)
        }
        val currentNextInQueue = nextInQueueMusicList.value
        val fromIndex = currentIndex + 1 + currentNextInQueue.size + index
        val insertAt = currentIndex + 1 + currentNextInQueue.size

        if (fromIndex !in currentQueue.indices) {
            return false
        }

        val movedMusic = currentQueue[fromIndex]
        val updatedQueue = currentQueue.toMutableList().also {
            it.removeAt(fromIndex)
            it.add(insertAt, movedMusic)
        }

        withContext(Dispatchers.Main) {
            controller.moveMediaItem(fromIndex, insertAt)
        }

        nextInQueueMusicList.value = currentNextInQueue + movedMusic
        orderedPlayingMusicList.value = updatedQueue
        syncQueueState(updatedQueue, currentIndex, consumeNextInQueue = false)
        saveQueueState()

        return true
    }

    suspend fun removeNextInQueueItem(index: Int): Boolean {
        val controller = mediaControl ?: return false
        val currentQueue = currentQueueSnapshot(controller)
        val currentIndex = withContext(Dispatchers.Main) {
            controller.currentMediaItemIndex.coerceAtLeast(0)
        }
        val currentNextInQueue = nextInQueueMusicList.value
        val targetIndex = currentIndex + 1 + index

        if (index !in currentNextInQueue.indices || targetIndex !in currentQueue.indices) {
            return false
        }

        val updatedNextInQueue = currentNextInQueue.toMutableList().also {
            it.removeAt(index)
        }
        val updatedQueue = currentQueue.toMutableList().also {
            it.removeAt(targetIndex)
        }

        withContext(Dispatchers.Main) {
            controller.removeMediaItem(targetIndex)
        }

        nextInQueueMusicList.value = updatedNextInQueue
        orderedPlayingMusicList.value = updatedQueue
        syncQueueState(updatedQueue, currentIndex, consumeNextInQueue = false)
        saveQueueState()

        return true
    }

    suspend fun clearNextInQueue(): Boolean {
        val controller = mediaControl ?: return false
        val currentNextInQueue = nextInQueueMusicList.value

        if (currentNextInQueue.isEmpty()) { return false }

        val currentQueue = currentQueueSnapshot(controller)
        val currentIndex = withContext(Dispatchers.Main) {
            controller.currentMediaItemIndex.coerceAtLeast(0)
        }
        val fromIndex = currentIndex + 1
        val toIndex = fromIndex + currentNextInQueue.size

        if (fromIndex !in currentQueue.indices || toIndex > currentQueue.size) { return false }

        val updatedQueue = currentQueue.toMutableList().also {
            it.subList(fromIndex, toIndex).clear()
        }

        withContext(Dispatchers.Main) {
            controller.removeMediaItems(fromIndex, toIndex)
        }

        nextInQueueMusicList.value = emptyList()
        orderedPlayingMusicList.value = updatedQueue
        syncQueueState(updatedQueue, currentIndex, consumeNextInQueue = false)
        saveQueueState()

        return true
    }

    suspend fun removeUpNextItem(index: Int): Boolean {
        val controller = mediaControl ?: return false
        val currentQueue = currentQueueSnapshot(controller)
        val currentIndex = withContext(Dispatchers.Main) {
            controller.currentMediaItemIndex.coerceAtLeast(0)
        }
        val targetIndex = currentIndex + 1 + nextInQueueMusicList.value.size + index

        if (targetIndex !in currentQueue.indices) {
            return false
        }

        val updatedQueue = currentQueue.toMutableList().also {
            it.removeAt(targetIndex)
        }

        withContext(Dispatchers.Main) {
            controller.removeMediaItem(targetIndex)
        }

        orderedPlayingMusicList.value = updatedQueue
        syncQueueState(updatedQueue, currentIndex, consumeNextInQueue = false)
        saveQueueState()

        return true
    }

    suspend fun moveNextInQueueItem(fromIndex: Int, toIndex: Int): Boolean {
        val currentNextInQueue = nextInQueueMusicList.value

        if (fromIndex !in currentNextInQueue.indices || toIndex !in currentNextInQueue.indices) {
            return false
        }

        val controller = mediaControl ?: return false
        val currentQueue = currentQueueSnapshot(controller)
        val currentIndex = withContext(Dispatchers.Main) {
            controller.currentMediaItemIndex.coerceAtLeast(0)
        }
        val fromQueueIndex = currentIndex + 1 + fromIndex
        val toQueueIndex = currentIndex + 1 + toIndex
        val updatedNextInQueue = currentNextInQueue.moved(fromIndex, toIndex)
        val updatedQueue = currentQueue.moved(fromQueueIndex, toQueueIndex)

        withContext(Dispatchers.Main) {
            controller.moveMediaItem(fromQueueIndex, toQueueIndex)
        }

        nextInQueueMusicList.value = updatedNextInQueue
        orderedPlayingMusicList.value = updatedQueue
        syncQueueState(updatedQueue, currentIndex, consumeNextInQueue = false)
        saveQueueState()

        return true
    }

    fun moveNextInQueueItemDuringDrag(fromIndex: Int, toIndex: Int): Boolean {
        val currentNextInQueue = nextInQueueMusicList.value

        if (fromIndex !in currentNextInQueue.indices || toIndex !in currentNextInQueue.indices) {
            return false
        }

        val controller = mediaControl ?: return false
        val currentQueue = orderedPlayingMusicList.value.takeIf { it.isNotEmpty() } ?: return false
        val currentIndex = controller.currentMediaItemIndex.coerceAtLeast(0)
        val fromQueueIndex = currentIndex + 1 + fromIndex
        val toQueueIndex = currentIndex + 1 + toIndex

        if (fromQueueIndex !in currentQueue.indices || toQueueIndex !in currentQueue.indices) {
            return false
        }

        val updatedNextInQueue = currentNextInQueue.moved(fromIndex, toIndex)
        val updatedQueue = currentQueue.moved(fromQueueIndex, toQueueIndex)

        nextInQueueMusicList.value = updatedNextInQueue
        orderedPlayingMusicList.value = updatedQueue
        syncQueueState(updatedQueue, currentIndex, consumeNextInQueue = false)
        controller.moveMediaItem(fromQueueIndex, toQueueIndex)

        return true
    }

    suspend fun moveUpNextItem(fromIndex: Int, toIndex: Int): Boolean {
        val currentUpNext = playingMusicList.value ?: emptyList()

        if (fromIndex !in currentUpNext.indices || toIndex !in currentUpNext.indices) {
            return false
        }

        val controller = mediaControl ?: return false
        val currentQueue = currentQueueSnapshot(controller)
        val currentIndex = withContext(Dispatchers.Main) {
            controller.currentMediaItemIndex.coerceAtLeast(0)
        }
        val upNextStartIndex = currentIndex + 1 + nextInQueueMusicList.value.size
        val fromQueueIndex = upNextStartIndex + fromIndex
        val toQueueIndex = upNextStartIndex + toIndex
        val updatedQueue = currentQueue.moved(fromQueueIndex, toQueueIndex)

        withContext(Dispatchers.Main) {
            controller.moveMediaItem(fromQueueIndex, toQueueIndex)
        }

        orderedPlayingMusicList.value = updatedQueue
        syncQueueState(updatedQueue, currentIndex, consumeNextInQueue = false)
        saveQueueState()

        return true
    }

    fun moveUpNextItemDuringDrag(fromIndex: Int, toIndex: Int): Boolean {
        val currentUpNext = playingMusicList.value ?: emptyList()

        if (fromIndex !in currentUpNext.indices || toIndex !in currentUpNext.indices) {
            return false
        }

        val controller = mediaControl ?: return false
        val currentQueue = orderedPlayingMusicList.value.takeIf { it.isNotEmpty() } ?: return false
        val currentIndex = controller.currentMediaItemIndex.coerceAtLeast(0)
        val upNextStartIndex = currentIndex + 1 + nextInQueueMusicList.value.size
        val fromQueueIndex = upNextStartIndex + fromIndex
        val toQueueIndex = upNextStartIndex + toIndex

        if (fromQueueIndex !in currentQueue.indices || toQueueIndex !in currentQueue.indices) {
            return false
        }

        val updatedQueue = currentQueue.moved(fromQueueIndex, toQueueIndex)

        orderedPlayingMusicList.value = updatedQueue
        syncQueueState(updatedQueue, currentIndex, consumeNextInQueue = false)
        controller.moveMediaItem(fromQueueIndex, toQueueIndex)

        return true
    }

    private suspend fun skipToQueueIndex(
        controller: androidx.media3.session.MediaController,
        targetIndex: Int,
    ): Boolean {
        val currentQueue = currentQueueSnapshot(controller)

        if (targetIndex !in currentQueue.indices) {
            return false
        }

        withContext(Dispatchers.Main) {
            controller.seekTo(targetIndex, 0L)
        }

        syncQueueState(currentQueue, targetIndex, currentQueue[targetIndex])
        saveQueueState()

        return true
    }

    private suspend fun currentQueueSnapshot(controller: androidx.media3.session.MediaController): List<LyricsflowMediaItem> {
        orderedPlayingMusicList.value.takeIf { it.isNotEmpty() }?.let {
            return it
        }

        return withContext(Dispatchers.Main) {
            List(controller.mediaItemCount) { index ->
                controller.getMediaItemAt(index).toLyricsflowMediaItem()
            }
        }
    }

    private fun syncQueueState(
        orderedQueue: List<LyricsflowMediaItem>,
        currentQueueIndex: Int,
        currentMusic: LyricsflowMediaItem? = null,
        consumeNextInQueue: Boolean = true,
    ) {
        orderedPlayingMusicList.value = orderedQueue

        if (orderedQueue.isEmpty()) {
            historyMusicList.value = emptyList()
            playingMusicList.value = emptyList()
            nextInQueueMusicList.value = emptyList()
            musicPlaying.value = null
            return
        }

        val boundedIndex = currentQueueIndex.coerceIn(0, orderedQueue.lastIndex)
        val resolvedMusic = currentMusic ?: orderedQueue[boundedIndex]
        val pendingQueue = orderedQueue.drop(boundedIndex + 1)
        val previousQueueIndex = historyMusicList.value.size
        val consumedNextInQueueCount = if (consumeNextInQueue) {
            (boundedIndex - previousQueueIndex).coerceAtLeast(0)
        } else {
            0
        }
        val shiftedNextInQueue = nextInQueueMusicList.value.drop(consumedNextInQueueCount)
        val remainingNextInQueue = pendingQueue.matchingQueuePrefix(shiftedNextInQueue)

        historyMusicList.value = orderedQueue.take(boundedIndex)
        nextInQueueMusicList.value = remainingNextInQueue
        playingMusicList.value = pendingQueue.drop(remainingNextInQueue.size)
        musicPlaying.value = resolvedMusic
        MediaViewModelObject.bitmap.value = resolvedMusic.thumb
        MainViewModelObject.syncLyricIndex.intValue = -1
    }

    fun syncQueueStateFromController(controller: Player, currentMusic: LyricsflowMediaItem? = null) {
        val orderedQueue = if (
            orderedPlayingMusicList.value.isNotEmpty() &&
            orderedPlayingMusicList.value.size == controller.mediaItemCount
        ) {
            orderedPlayingMusicList.value
        } else {
            List(controller.mediaItemCount) { index ->
                controller.getMediaItemAt(index).toLyricsflowMediaItem()
            }
        }

        syncQueueState(orderedQueue, controller.currentMediaItemIndex.coerceAtLeast(0), currentMusic)
    }

    fun saveQueueState() {
        MusicLibrary.updatePlayList(
            PlayListV1(
                playingMusicUris = playingMusicList.value.orEmpty().mapNotNull { it.uri?.toString() },
                nextInQueueMusicUris = nextInQueueMusicList.value.mapNotNull { it.uri?.toString() },
                historyMusicUris = historyMusicList.value.mapNotNull { it.uri?.toString() },
                musicPlayingUri = musicPlaying.value?.uri?.toString(),
                shuffleModeEnabled = queueShuffleEnabled.value,
            )
        )
    }

    fun onCase(mediaItem: LyricsflowMediaItem) {
        CoroutineScope(Dispatchers.IO).launch {
            refresh(mediaItem)
        }
    }

    private var refreshJob: CompletableJob? = null

    private fun refresh(music: LyricsflowMediaItem) {
        refreshJob?.cancel()
        refreshJob = Job()

        val scope = CoroutineScope(Dispatchers.IO + refreshJob!!)

        scope.launch {
            musicPlaying.value = music
        }

        scope.launch {
            // val bitmap: MutableState<String?> = MediaViewModelObject.bitmap
            // bitmap.value = music.thumb
            MediaViewModelObject.bitmap.value = music.thumb
        }

        scope.launch {
            MainViewModelObject.syncLyricIndex.intValue = -1
        }
    }

    private fun List<LyricsflowMediaItem>.moved(fromIndex: Int, toIndex: Int): List<LyricsflowMediaItem> {
        return toMutableList().also {
            val movedMusic = it.removeAt(fromIndex)
            it.add(toIndex, movedMusic)
        }
    }

    private fun List<LyricsflowMediaItem>.matchingQueuePrefix(
        candidateQueue: List<LyricsflowMediaItem>,
    ): List<LyricsflowMediaItem> {
        val maxPrefixSize = candidateQueue.size.coerceAtMost(size)

        for (prefixSize in maxPrefixSize downTo 0) {
            val candidatePrefix = candidateQueue.take(prefixSize)

            if (take(prefixSize).queueMatches(candidatePrefix)) {
                return candidatePrefix
            }
        }

        return emptyList()
    }

    private fun List<LyricsflowMediaItem>.queueMatches(candidateQueue: List<LyricsflowMediaItem>): Boolean {
        if (size != candidateQueue.size) {
            return false
        }

        return indices.all { index ->
            this[index].queueIdentityMatches(candidateQueue[index])
        }
    }

    private fun LyricsflowMediaItem.queueIdentityMatches(other: LyricsflowMediaItem): Boolean {
        return uri == other.uri && mediaId == other.mediaId
    }
}

class LyricsflowPlaybackService : MediaSessionService() {
    private val notificationID = 1145
    private val channelID = "LyricsflowMediaControllerChannel"

    private val shuffleMode = "shuffle_mode"
    private val repeatMode = "repeat_mode"

    /** AutoMix ticker job — watches position vs duration to start fade-out near track end. */
    private var autoMixTickerJob: kotlinx.coroutines.Job? = null

    /** True once fade-out has started for the current track (reset on track change). */
    private var autoMixFadeOutStarted = false

    /** Dual ExoPlayer instance for AutoMix transitions. */
    private var dualPlayer: DualExoPlayer? = null

    companion object {
        private const val FLAG_ALWAYS_SHOW_TICKER = 0x1000000
        private const val FLAG_ONLY_UPDATE_TICKER = 0x2000000
    }

    @OptIn(UnstableApi::class)
    private fun setCustomButtons(player: ForwardingPlayer) {
        if (SettingsLibrary.NotificationEnableIcon) {
            val useSmallerIcon = SettingsLibrary.NotificationSmallerIcon

            val shuffleButtonIcon =
                if (com.lyricsflow.player.code.MediaController.queueShuffleEnabled.value) {
                    if (useSmallerIcon) R.drawable.ic_mini_shuffle else R.drawable.ic_shuffle
                } else {
                    if (useSmallerIcon) R.drawable.ic_mini_shuffle_off else R.drawable.ic_shuffle_off
                }
            val shuffleButton = CommandButton.Builder()
                .setIconResId(shuffleButtonIcon)
                .setDisplayName(shuffleMode)
                .setSessionCommand(SessionCommand(shuffleMode, Bundle()))
                .build()

            val repeatButtonIcon =
                when (player.repeatMode) {
                    REPEAT_MODE_ONE -> if (useSmallerIcon) R.drawable.ic_mini_repeat_one else R.drawable.ic_repeat_one
                    REPEAT_MODE_ALL -> if (useSmallerIcon) R.drawable.ic_mini_repeat else R.drawable.ic_repeat
                    else -> if (useSmallerIcon) R.drawable.ic_mini_repeat_off else R.drawable.ic_repeat_off
                }
            val repeatButton = CommandButton.Builder()
                .setIconResId(repeatButtonIcon)
                .setDisplayName(repeatMode)
                .setSessionCommand(SessionCommand(repeatMode, Bundle()))
                .build()

            mediaSession?.setCustomLayout(ImmutableList.of(shuffleButton, repeatButton))
        } else {
            mediaSession?.setCustomLayout(emptyList())
        }
    }

    fun setCustomButtons(player: MediaController) {
        if (SettingsLibrary.NotificationEnableIcon) {
            val useSmallerIcon = SettingsLibrary.NotificationSmallerIcon

            val shuffleButtonIcon =
                if (com.lyricsflow.player.code.MediaController.queueShuffleEnabled.value) {
                    if (useSmallerIcon) R.drawable.ic_mini_shuffle else R.drawable.ic_shuffle
                } else {
                    if (useSmallerIcon) R.drawable.ic_mini_shuffle_off else R.drawable.ic_shuffle_off
                }
            val shuffleButton = CommandButton.Builder()
                .setIconResId(shuffleButtonIcon)
                .setDisplayName(shuffleMode)
                .setSessionCommand(SessionCommand(shuffleMode, Bundle()))
                .build()

            val repeatButtonIcon =
                when (player.repeatMode) {
                    REPEAT_MODE_ONE -> if (useSmallerIcon) R.drawable.ic_mini_repeat_one else R.drawable.ic_repeat_one
                    REPEAT_MODE_ALL -> if (useSmallerIcon) R.drawable.ic_mini_repeat else R.drawable.ic_repeat
                    else -> if (useSmallerIcon) R.drawable.ic_mini_repeat_off else R.drawable.ic_repeat_off
                }
            val repeatButton = CommandButton.Builder()
                .setIconResId(repeatButtonIcon)
                .setDisplayName(repeatMode)
                .setSessionCommand(SessionCommand(repeatMode, Bundle()))
                .build()

            mediaSession?.setCustomLayout(ImmutableList.of(shuffleButton, repeatButton))
        } else {
            mediaSession?.setCustomLayout(emptyList())
        }
    }

    /*fun sendLyricTicker(lyric: String) {
        val notification = NotificationCompat.Builder(this, channelID).apply {
            setTicker(lyric)
            setSmallIcon(R.drawable.lyricsflow_icon_notification)
        }.build().also {
            it.extras.putInt("ticker_icon", R.drawable.lyricsflow_icon_notification)
            it.extras.putBoolean("ticker_icon_switch", true)
            it.flags = it.flags.or(FLAG_ALWAYS_SHOW_TICKER).or(FLAG_ONLY_UPDATE_TICKER)
        }

        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        NotificationManagerCompat.from(this).notify(notificationID, notification)
    }*/

    private var saveJob: Job? = null

    fun saveDataWithDelay() {
        saveJob?.cancel()
        saveJob = CoroutineScope(Dispatchers.IO).launch {
            delay(200)
            withContext(Dispatchers.Main) {
                saveData()
            }
        }
    }

    private fun saveData() {
        if (musicPlaying.value != null && mediaControl != null) {
            MusicLibrary.updatePlayStatus(
                PlayStatus(
                    musicPlaying.value,
                    mediaControl?.currentPosition ?: 0,
                    com.lyricsflow.player.code.MediaController.queueShuffleEnabled.value,
                    mediaControl?.repeatMode ?: REPEAT_MODE_ALL
                )
            )
        }
        com.lyricsflow.player.code.MediaController.saveQueueState()
    }

    private fun prefetchArtwork(artwork: Any?) {
        if (artwork == null) {
            return
        }

        imageLoader.enqueue(
            ImageRequest.Builder(this)
                .data(artwork)
                .memoryCacheKey(artwork.toString())
                .placeholderMemoryCacheKey(artwork.toString())
                .allowHardware(true)
                .size(128)
                .precision(Precision.INEXACT)
                .build()
        )
    }

    private fun prefetchAdjacentArtwork(player: Player) {
        if (player.hasNextMediaItem()) {
            prefetchArtwork(player.getMediaItemAt(player.nextMediaItemIndex).thumb)
        }

        if (player.hasPreviousMediaItem()) {
            prefetchArtwork(player.getMediaItemAt(player.previousMediaItemIndex).thumb)
        }
    }

    private fun loadParsedLyrics(localAudioPath: String?): LyricsflowParsedLyricData {
        val embeddedLyrics = if (localAudioPath != null) {
            AudioMetadataUtils.loadEmbeddedLyrics(localAudioPath)
        } else {
            null
        }

        if (!embeddedLyrics.isNullOrBlank() && LyricsflowTtmlFactory.isTtmlText(embeddedLyrics)) {
            parseTtmlLyrics(embeddedLyrics, "embedded TTML")?.let { return it }
        }

        loadSidecarTtmlLyrics(localAudioPath)?.let { return it }

        val lrcContent = if (!embeddedLyrics.isNullOrBlank() && !LyricsflowTtmlFactory.isTtmlText(embeddedLyrics)) {
            embeddedLyrics
        } else {
            loadSidecarLrcLyrics(localAudioPath)
        }

        return if (lrcContent.isNullOrBlank()) {
            emptyParsedLyrics()
        } else {
            parseLrcLyrics(lrcContent)
        }
    }

    private fun loadSidecarTtmlLyrics(localAudioPath: String?): LyricsflowParsedLyricData? {
        val sidecarBasePath = localAudioPath?.toSidecarBasePath() ?: return null
        val sidecarPaths = listOf(
            "$sidecarBasePath.ttml",
            "$sidecarBasePath.xml"
        )

        sidecarPaths.forEach { sidecarPath ->
            val sidecarContent = AudioMetadataUtils.loadTtmlFile(this, sidecarPath) ?: return@forEach
            if (!LyricsflowTtmlFactory.isTtmlText(sidecarContent)) {
                Log.d("LyricsFlowLyrics", "Ignoring non-TTML sidecar lyric file: $sidecarPath")
                return@forEach
            }
            parseTtmlLyrics(sidecarContent, sidecarPath)?.let { return it }
        }

        return null
    }

    private fun loadSidecarLrcLyrics(localAudioPath: String?): String? {
        val sidecarBasePath = localAudioPath?.toSidecarBasePath() ?: return null
        val lrcPath = "$sidecarBasePath.lrc"
        Log.d("LyricsFlowLyrics", "Attempting sidecar LRC path: $lrcPath")
        return AudioMetadataUtils.loadLrcFile(this, lrcPath)
    }

    private fun parseTtmlLyrics(ttmlContent: String, sourceLabel: String): LyricsflowParsedLyricData? {
        val startTime = System.nanoTime()
        val parsedLyrics = LyricsflowTtmlFactory().formatTtmlEntries(ttmlContent)
        val elapsedMs = (System.nanoTime() - startTime) / 1_000_000f
        if (parsedLyrics == null) {
            Log.d("LyricsFlowLyrics", "Failed parsing TTML lyrics from $sourceLabel")
        } else {
            Log.d(
                "LyricsFlowLyrics",
                "Parsed TTML lyrics from $sourceLabel entries=${parsedLyrics.entries.size} elapsedMs=$elapsedMs"
            )
        }
        return parsedLyrics
    }

    private fun parseLrcLyrics(lrcContent: String): LyricsflowParsedLyricData {
        return LyricsFlowApi.parseRawLyricText(lrcContent) ?: emptyParsedLyrics()
    }

    private fun emptyParsedLyrics(): LyricsflowParsedLyricData {
        return LyricsflowParsedLyricData(
            entries = emptyList(),
            endTimes = emptyList(),
            otherSideForLines = emptyList(),
            transliterations = emptyList(),
            subtitles = emptyList(),
            isTtml = false
        )
    }

    private fun applyParsedLyrics(parsedLyrics: LyricsflowParsedLyricData) {
        MediaViewModelObject.lrcEntries.value = parsedLyrics.entries
        MediaViewModelObject.otherSideForLines.clear()
        MediaViewModelObject.otherSideForLines.addAll(parsedLyrics.otherSideForLines)
        MediaViewModelObject.updateLyricMetadata(
            endTimes = parsedLyrics.endTimes,
            transliterations = parsedLyrics.transliterations,
            subtitles = parsedLyrics.subtitles,
            ttmlLyrics = parsedLyrics.isTtml,
            syllables = parsedLyrics.syllablesForLines,
            backgrounds = parsedLyrics.backgroundLines,
            songwriters = parsedLyrics.songwriters,
            sections = parsedLyrics.sections
        )
    }

    private fun String.toSidecarBasePath(): String {
        val extensionStartIndex = lastIndexOf('.')
        return if (extensionStartIndex > 0) {
            substring(0, extensionStartIndex)
        } else {
            this
        }
    }

    private var listenHistoryTracker: ListenHistoryTracker? = null
    private var listenStatsTracker: ListenStatsTracker? = null
    private var lyricFetchJob: Job? = null
    private var lastFetchedLyricKey: String? = null

    private fun triggerLyricsLoadForMediaItem(player: Player, mediaItem: MediaItem?, forceRefresh: Boolean = false) {
        val targetItem = mediaItem ?: player.currentMediaItem ?: return
        val itemKey = "${targetItem.mediaId}|${targetItem.uri}"
        if (!forceRefresh && itemKey == lastFetchedLyricKey && MediaViewModelObject.lrcEntries.value.isNotEmpty()) {
            return
        }
        lastFetchedLyricKey = itemKey

        val path = targetItem.uri
        val thisPath = AudioMetadataUtils.resolveLocalAudioFilePath(
            this@LyricsflowPlaybackService,
            path
        ) ?: path?.path

        val currentMediaIdSnapshot = targetItem.mediaId
        val customPaired = com.lyricsflow.player.code.MediaController.customUploadedLyricsForMediaId
        if (customPaired != null && customPaired.first == currentMediaIdSnapshot) {
            LyricsFlowApi.parseRawLyricText(customPaired.second)?.let { customParsed ->
                MediaViewModelObject.isLoadingLyrics.value = false
                applyParsedLyrics(customParsed)
                return
            }
        }

        val parsedLyrics = if (path?.scheme == "http" || path?.scheme == "https") {
            emptyParsedLyrics()
        } else {
            loadParsedLyrics(thisPath)
        }
        applyParsedLyrics(parsedLyrics)

        val needsOnlineFetch = parsedLyrics.entries.isEmpty() ||
            (!parsedLyrics.isTtml && parsedLyrics.entries.all { it.size <= 1 })

        if (!needsOnlineFetch) {
            MediaViewModelObject.isLoadingLyrics.value = false
            return
        }

        val currentLyricsflowItem = targetItem.toLyricsflowMediaItem()
        val currentDurationMs = player.duration.coerceAtLeast(currentLyricsflowItem.duration).coerceAtLeast(0L)
        if (parsedLyrics.entries.isEmpty()) {
            MediaViewModelObject.isLoadingLyrics.value = true
        }

        lyricFetchJob?.cancel()
        lyricFetchJob = CoroutineScope(Dispatchers.IO).launch {
            try {
                val onlineLyrics = LyricsFlowApi.fetchAndParseLyrics(
                    context = this@LyricsflowPlaybackService,
                    music = currentLyricsflowItem,
                    durationMs = currentDurationMs
                )
                withContext(Dispatchers.Main) {
                    if (player.currentMediaItem?.mediaId == currentMediaIdSnapshot) {
                        if (onlineLyrics != null && onlineLyrics.entries.isNotEmpty()) {
                            val shouldUpgrade = parsedLyrics.entries.isEmpty() || onlineLyrics.isTtml
                            if (shouldUpgrade) {
                                applyParsedLyrics(onlineLyrics)
                                Log.d(
                                    "LyricsFlowLyrics",
                                    "Applied online LyricsFlow lyrics entries=${onlineLyrics.entries.size} isTtml=${onlineLyrics.isTtml}"
                                )
                            }
                        }
                        MediaViewModelObject.isLoadingLyrics.value = false
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    if (player.currentMediaItem?.mediaId == currentMediaIdSnapshot) {
                        MediaViewModelObject.isLoadingLyrics.value = false
                    }
                }
            }
        }
    }

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        val dualPlayer = DualExoPlayer(this)
        this@LyricsflowPlaybackService.dualPlayer = dualPlayer
        val player = dualPlayer.activeExoPlayer

        val forwardingPlayer = object : ForwardingPlayer(player) {
            override fun play() {
                player.fadePlay()
            }

            override fun pause() {
                player.fadePause()
            }

            override fun isPlaying(): Boolean {
                return FadeExo.targetStatus != 0
            }
        }

        listenHistoryTracker = ListenHistoryTracker(player)
        listenHistoryTracker?.start()

        listenStatsTracker = ListenStatsTracker(player)
        listenStatsTracker?.start()

        // Forward player events to both ExoPlayer instances so AutoMix can react.
        forwardingPlayer.addListener(
            object : Player.Listener {
                override fun onTracksChanged(tracks: Tracks) {
                    runCatching {

                        if (tracks.isEmpty) return@runCatching

                        val path = player.currentMediaItem?.uri

                        var samplingRate = 0
                        var bitrate = 0
                        var haveJOC = false

                        for (i in tracks.groups) {
                            for (j in 0 until i.length) {
                                if (!i.isTrackSelected(j)) continue
                                val trackFormat = i.getTrackFormat(j)
                                samplingRate = trackFormat.sampleRate
                                bitrate = trackFormat.bitrate / 1000
                                haveJOC =
                                    trackFormat.sampleMimeType?.contains("-joc", ignoreCase = true)
                                        ?: false
                                break
                            }
                        }

                        val thisPath = AudioMetadataUtils.resolveLocalAudioFilePath(
                            this@LyricsflowPlaybackService,
                            path
                        ) ?: path?.path
                        Log.d(
                            "LyricsFlowLyrics",
                            "Track changed uri=$path resolvedPath=$thisPath mediaId=${player.currentMediaItem?.mediaId}"
                        )

                        triggerLyricsLoadForMediaItem(player, player.currentMediaItem, forceRefresh = false)

                        if (thisPath != null && path?.scheme != "http" && path?.scheme != "https") {
                            // MediaViewModelObject.isDolby.value = thisPath.endsWith(".m4a")
                            // 改为 JOC 判断

                            if (samplingRate == 0 || bitrate == 0) {
                                val audioInfo = AudioMetadataUtils.getQualityInfos(thisPath)
                                if (samplingRate == 0) {
                                    samplingRate = audioInfo.second
                                } else {
                                    bitrate = audioInfo.first
                                }
                            }
                        }

                        MediaViewModelObject.isDolby.value = haveJOC
                        MediaViewModelObject.samplingRate.intValue = samplingRate
                        MediaViewModelObject.bitrate.intValue = bitrate

                    }.onFailure { throwable ->
                        Log.e("LyricsFlowLyrics", "onTracksChanged lyric processing failed", throwable)
                    }
                }

                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    /*mediaSession?.let { MediaController.sendNotification(it,context) }*/
                    listenHistoryTracker?.onTrackChanged()
                    listenStatsTracker?.onTrackChanged()

                    // Reset AutoMix fade-out flag for the new track.
                    autoMixFadeOutStarted = false

                    // AutoMix: fade the new track in from silence.
                    if (SettingsLibrary.SongTransitionsEnabled) {
                        AutoMixEngine.startFadeIn(
                            player = player,
                            durationMs = AutoMixEngine.effectiveCrossfadeMs()
                        ) { /* fade-in complete */ }
                    }

                    mediaItem?.let {
                        val lyricsflowItem = it.toLyricsflowMediaItem()
                        com.lyricsflow.player.code.MediaController.syncQueueStateFromController(
                            player,
                            lyricsflowItem
                        )
                        com.lyricsflow.player.code.MediaController.onCase(
                            lyricsflowItem
                        )
                        triggerLyricsLoadForMediaItem(player, it, forceRefresh = true)
                        runCatching {
                            DiscordRpcManager.updateNowPlayingActivity(
                                song = lyricsflowItem,
                                isPlaying = player.isPlaying,
                                positionMs = player.currentPosition,
                                durationMs = player.duration.coerceAtLeast(0L)
                            )
                        }
                    }

                    runCatching {
                        prefetchAdjacentArtwork(player)
                    }

                    // Sleep timer hook (PRD §5.6.2 FR-ST-6).
                    // Fires EndOfTrack on every transition; fires EndOfQueue
                    // only when the player has no successor.
                    runCatching {
                        val hasNext = player.hasNextMediaItem()
                        SleepTimer.onMediaItemTransition(hasNext = hasNext)
                    }

                    super.onMediaItemTransition(mediaItem, reason)
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    super.onPlaybackStateChanged(playbackState)
                    MediaViewModelObject.isBuffering.value = (playbackState == Player.STATE_BUFFERING)
                }

                override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                    super.onPlayerError(error)
                    val currentItem = player.currentMediaItem ?: return
                    val currentIndex = player.currentMediaItemIndex
                    val currentUri = currentItem.uri?.toString().orEmpty()
                    val songId = currentItem.mediaId
                    if (currentUri.startsWith("http")) {
                        CoroutineScope(Dispatchers.IO).launch {
                            val fallbackUrl = LyricsFlowApi.resolveFallbackStreamUrl(songId, currentUri)
                            withContext(Dispatchers.Main) {
                                if (fallbackUrl != null && player.currentMediaItem?.mediaId == songId) {
                                    Log.w("LyricsFlowStream", "Stream failed ($currentUri), falling back to: $fallbackUrl")
                                    val updatedLyricsflow = currentItem.toLyricsflowMediaItem().copy(
                                        uri = android.net.Uri.parse(fallbackUrl),
                                        mimeType = null
                                    )
                                    player.replaceMediaItem(currentIndex, updatedLyricsflow.toMediaItem())
                                    player.prepare()
                                    player.play()
                                } else {
                                    MediaViewModelObject.isBuffering.value = false
                                }
                            }
                        }
                    } else {
                        MediaViewModelObject.isBuffering.value = false
                    }
                }

                /*override fun onIsPlayingChanged(isPlaying: Boolean) {
                    saveData()
                    super.onIsPlayingChanged(isPlaying)
                }

                override fun onRepeatModeChanged(repeatMode: Int) {
                    saveData()
                    super.onRepeatModeChanged(repeatMode)
                }

                override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                    saveData()
                    super.onShuffleModeEnabledChanged(shuffleModeEnabled)
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState != Player.STATE_BUFFERING) {
                        saveData()
                    }
                    super.onPlaybackStateChanged(playbackState)
                }*/

                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    super.onIsPlayingChanged(isPlaying)
                    MediaViewModelObject.isPlaying.value = isPlaying
                    runCatching {
                        DiscordRpcManager.updateNowPlayingActivity(
                            song = player.currentMediaItem?.toLyricsflowMediaItem(),
                            isPlaying = isPlaying,
                            positionMs = player.currentPosition,
                            durationMs = player.duration.coerceAtLeast(0L)
                        )
                    }
                }

                override fun onEvents(player: Player, events: Player.Events) {
                    super.onEvents(player, events)

                    if (events.containsAny(
                            Player.EVENT_PLAY_WHEN_READY_CHANGED,
                            Player.EVENT_PLAYBACK_STATE_CHANGED,
                            Player.EVENT_MEDIA_ITEM_TRANSITION,
                            Player.EVENT_REPEAT_MODE_CHANGED,
                            Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED
                        )
                    ) {
                        saveDataWithDelay()
                    }
                }

            }
        )

        // ── AutoMix / Crossfade setup ─────────────────────────────────────────
        if (SettingsLibrary.SongTransitionsEnabled) {
            // Start each track at full volume so fades are audible.
            player.volume = 1f

            // Ticker: watch position vs duration and start fade-out near track end.
            autoMixTickerJob = CoroutineScope(Dispatchers.Main).launch {
                while (true) {
                    try {
                        if (SettingsLibrary.SongTransitionsEnabled && player.isPlaying) {
                            val duration = player.duration.coerceAtLeast(0L)
                            val position = player.currentPosition.coerceAtLeast(0L)
                            val remaining = duration - position
                            val crossfadeMs = AutoMixEngine.effectiveCrossfadeMs()

                            // Start fade-out when within crossfade duration of track end,
                            // but only if the track is long enough to benefit.
                            if (
                                !autoMixFadeOutStarted &&
                                    remaining > 0 &&
                                    remaining <= crossfadeMs &&
                                    duration >= crossfadeMs * 2
                            ) {
                                autoMixFadeOutStarted = true
                                AutoMixEngine.startFadeOut(
                                    player = player,
                                    durationMs = crossfadeMs
                                ) { /* fade-out complete */ }
                            }
                        }

                        // Reset flag when track changes (handled in onMediaItemTransition,
                        // but also reset here defensively if position jumps backward).
                    } catch (_: Exception) {
                        // Ignore transient errors during playback.
                    }

                    delay(100)
                }
            }
        }

        /*val repeatButton = CommandButton.Builder()
            .setIconResId(android.R.drawable.ic_media_rew)
            .setSessionCommand(SessionCommand(SAVE_TO_FAVORITES, Bundle()))
            .build()*/

        @Suppress("DEPRECATION")
        class LyricsflowMediaSessionCallback : MediaSession.Callback {
            override fun onConnect(
                session: MediaSession,
                controller: MediaSession.ControllerInfo
            ): MediaSession.ConnectionResult {
                val sessionCommands =
                    MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
                        .add(SessionCommand(shuffleMode, Bundle.EMPTY))
                        .add(SessionCommand(repeatMode, Bundle.EMPTY))
                        .build()
                return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                    .setAvailableSessionCommands(sessionCommands)
                    .build()
            }

            override fun onCustomCommand(
                session: MediaSession,
                controller: MediaSession.ControllerInfo,
                customCommand: SessionCommand,
                args: Bundle
            ): ListenableFuture<SessionResult> {
                if (customCommand.customAction == shuffleMode) {
                    CoroutineScope(Dispatchers.IO).launch {
                        com.lyricsflow.player.code.MediaController.toggleShuffleMode()
                    }
                } else if (customCommand.customAction == repeatMode) {
                    when (player.repeatMode) {
                        REPEAT_MODE_OFF -> {
                            player.repeatMode = REPEAT_MODE_ALL
                        }

                        REPEAT_MODE_ALL -> {
                            player.repeatMode = REPEAT_MODE_ONE
                        }

                        else -> {
                            player.repeatMode = REPEAT_MODE_OFF
                        }
                    }
                    setCustomButtons(forwardingPlayer)
                }
                return Futures.immediateFuture(
                    SessionResult(SessionResult.RESULT_SUCCESS)
                )
            }
            /*override fun onMediaButtonEvent(
                session: MediaSession,
                controllerInfo: MediaSession.ControllerInfo,
                intent: Intent
            ): Boolean {
                val keyEvent = intent.getParcelableExtra<KeyEvent>(Intent.EXTRA_KEY_EVENT)
                if (keyEvent != null) {
                    when (keyEvent.keyCode) {
                        KeyEvent.KEYCODE_MEDIA_PLAY -> {
                            player.fadePlay()
                        }

                        KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                            player.fadePause()
                        }

                        KeyEvent.KEYCODE_MEDIA_NEXT -> {
                            player.seekToNextMediaItem()
                        }

                        KeyEvent.KEYCODE_MEDIA_PREVIOUS -> {
                            player.seekToPreviousMediaItem()
                        }
                    }
                }
                return super.onMediaButtonEvent(session, controllerInfo, intent)
            }*/
        }

        mediaSession =
            MediaSession
                .Builder(this, forwardingPlayer)
                .setSessionActivity(
                    PendingIntent.getActivity(
                        this,
                        0,
                        Intent(this, MainActivity::class.java),
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                    )
                )
                .setShowPlayButtonIfPlaybackIsSuppressed(true)
                .setCallback(LyricsflowMediaSessionCallback())
                .build()
        /*
                val mediaButtonReceiver = ComponentName(this, MediaButtonReceiver::class.java)
                val mediaButtonIntent = Intent(Intent.ACTION_MEDIA_BUTTON)
                mediaButtonIntent.component = mediaButtonReceiver
                val pendingIntent = PendingIntent.getBroadcast(this, 0, mediaButtonIntent, PendingIntent.FLAG_UPDATE_CURRENT)
                mediaSession.setMediaButtonReceiver(pendingIntent)
        */

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "LyricsFlow Media Control"
            val descriptionText = "LyricsFlow Media Control Notification Channel"
            val importance = NotificationManager.IMPORTANCE_NONE
            val channel = NotificationChannel(channelID, name, importance).apply {
                description = descriptionText
                enableVibration(false)
                vibrationPattern = longArrayOf(0)
                setSound(null, null)
            }
            val notificationManager: NotificationManager =
                ContextCompat.getSystemService(
                    this,
                    NotificationManager::class.java
                ) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }

        val notificationProvider =
            DefaultMediaNotificationProvider.Builder(this)
                .setNotificationId(notificationID)
                .setChannelId(channelID)
                .build()

        /*DefaultMediaNotificationProvider(
            this,
            {
                notificationID
            },
            channelID,
            notificationID
        )*/

        notificationProvider.setSmallIcon(R.drawable.lyricsflow_icon_notification)

        this.setMediaNotificationProvider(notificationProvider)

        setCustomButtons(forwardingPlayer)

        onServiceRunning()
    }

    override fun onDestroy() {
        com.lyricsflow.player.code.MediaController.stopStatusBarLyricUpdater()
        listenHistoryTracker?.stop()
        listenHistoryTracker = null
        listenStatsTracker?.stop()
        listenStatsTracker = null
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        dualPlayer?.release()
        dualPlayer = null
        super.onDestroy()
    }

    override fun onGetSession(
        controllerInfo: MediaSession.ControllerInfo
    ): MediaSession? = mediaSession
}
