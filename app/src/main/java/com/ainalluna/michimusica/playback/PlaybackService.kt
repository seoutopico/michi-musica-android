package com.ainalluna.michimusica.playback

import android.content.Intent
import android.os.Handler
import android.os.Looper
import androidx.core.content.edit
import androidx.media3.common.Player
import com.ainalluna.michimusica.library.AudioCatalog
import com.ainalluna.michimusica.library.episodeTransitionPosition
import com.ainalluna.michimusica.podcasts.PodcastRepository
import com.ainalluna.michimusica.podcasts.finishedEpisode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

class PlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null
    private lateinit var catalog: AudioCatalog
    private var sleepTimer: PlaybackSleepTimer? = null
    private val classificationChanged = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == "podcasts") sleepTimer?.catalogChanged()
    }
    private val handler = Handler(Looper.getMainLooper())
    private val checkpoint = object : Runnable {
        override fun run() { saveListening(); handler.postDelayed(this, 5_000) }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // Igualar el volumen (B-041, D-020): cada audio suena a su nivel medido menos la diferencia con -14 LUFS.
    private lateinit var loudness: LoudnessStore
    private var enhancer: android.media.audiofx.LoudnessEnhancer? = null
    private var enhancerSession = android.media.AudioManager.AUDIO_SESSION_ID_GENERATE
    private var volumeRamp: Runnable? = null
    private val measured = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        // La medida de lo que suena llega con la canción empezada: el cambio se hace suave.
        if (key != null && key == mediaSession?.player?.currentMediaItem?.mediaId) handler.post { applyNormalization(smooth = true) }
    }
    private val normalizeChanged = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == PREF_NORMALIZE_VOLUME) handler.post { applyNormalization(smooth = true) }
    }

    private fun applyNormalization(smooth: Boolean = false) {
        val player = mediaSession?.player as? ExoPlayer ?: return
        val id = player.currentMediaItem?.mediaId
        val enabled = getSharedPreferences("michi_preferences", MODE_PRIVATE).getBoolean(PREF_NORMALIZE_VOLUME, true)
        val gain = if (enabled && id != null) normalizationGainDb(loudness.get(id)) else 0f
        if (enabled) {
            val next = player.nextMediaItemIndex.takeIf { it != C.INDEX_UNSET }?.let { player.getMediaItemAt(it).mediaId }
            LoudnessScanner.request(this, listOfNotNull(id, next), urgent = true)
        }
        setBoost(player, gainToBoostMillibels(gain))
        val target = gainToVolume(gain)
        volumeRamp?.let(handler::removeCallbacks)
        volumeRamp = null
        if (!smooth || !player.isPlaying) { player.volume = target; return }
        val start = player.volume
        var step = 0
        val ramp = object : Runnable {
            override fun run() {
                step++
                player.volume = start + (target - start) * step / 10f
                if (step < 10) handler.postDelayed(this, 50) else volumeRamp = null
            }
        }
        volumeRamp = ramp
        handler.post(ramp)
    }

    /** Subir un audio flojo necesita el efecto de Android; si el móvil no lo ofrece, ese audio se queda como está. */
    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    private fun setBoost(player: ExoPlayer, millibels: Int) {
        runCatching {
            val session = player.audioSessionId
            if (session != enhancerSession) { enhancer?.release(); enhancer = null; enhancerSession = session }
            if (millibels <= 0) { enhancer?.enabled = false; return }
            if (session == android.media.AudioManager.AUDIO_SESSION_ID_GENERATE) return
            val effect = enhancer ?: android.media.audiofx.LoudnessEnhancer(session).also { enhancer = it }
            effect.setTargetGain(millibels)
            effect.enabled = true
        }.onFailure { runCatching { enhancer?.release() }; enhancer = null }
    }

    /** Un episodio que llega al final queda escuchado sin que la persona lo marque (B-033, D-014). */
    private fun markFinished(mediaId: String?) {
        val repository = PodcastRepository.get(this)
        scope.launch {
            runCatching {
                repository.load()
                val episode = finishedEpisode(repository.state.value.downloads, mediaId) ?: return@launch
                repository.markListened(episode.showUrl, episode.episodeId, true)
            }
        }
    }

    private fun saveListening() {
        val player = mediaSession?.player ?: return
        val item = player.currentMediaItem ?: return
        if (player.currentPosition <= 0 && !player.playWhenReady) return
        val position = if (player.playbackState == Player.STATE_ENDED && player.duration > 0) player.duration else player.currentPosition.coerceAtLeast(0)
        catalog.savePosition(item.mediaId, position)
        getSharedPreferences("michi_preferences", MODE_PRIVATE).edit {
            putString("last_song_id", item.mediaId)
            putLong("last_song_position", position)
            putString("last_playlist_uri", item.mediaMetadata.extras?.getString("playlist_uri"))
        }
    }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        catalog = AudioCatalog(this)
        loudness = LoudnessStore(this)
        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()
        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        mediaSession = MediaSession.Builder(this, player).build()
        player.addListener(object : Player.Listener {
            @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
            override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
                // La velocidad elegida solo vale para los pódcast; una canción vuelve siempre a 1× (D-014).
                val id = mediaItem?.mediaId
                player.setPlaybackSpeed(if (id != null && catalog.isPodcast(id)) catalog.podcastSpeed else 1f)
                applyNormalization()
            }
            @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
            override fun onAudioSessionIdChanged(audioSessionId: Int) { applyNormalization() }
            override fun onPositionDiscontinuity(oldPosition: Player.PositionInfo, newPosition: Player.PositionInfo, reason: Int) {
                val oldId = oldPosition.mediaItem?.mediaId
                val newId = newPosition.mediaItem?.mediaId
                if (oldId != null && oldId != newId) catalog.savePosition(oldId, oldPosition.positionMs)
                if (oldId != newId && reason == Player.DISCONTINUITY_REASON_AUTO_TRANSITION) markFinished(oldId)
                // Also resume the item selected after deletion, without overriding explicit seeks.
                if (oldId != newId && newId != null && catalog.isPodcast(newId) &&
                    (reason == Player.DISCONTINUITY_REASON_AUTO_TRANSITION || reason == Player.DISCONTINUITY_REASON_SEEK || reason == Player.DISCONTINUITY_REASON_REMOVE)) {
                    val target = episodeTransitionPosition(catalog.position(newId),
                        newPosition.mediaItem?.mediaMetadata?.extras?.getLong("duration_ms") ?: 0L, newPosition.positionMs)
                    if (target != null) handler.post {
                        if (player.currentMediaItem?.mediaId == newId) {
                            player.seekTo(target)
                        }
                    }
                }
            }
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (!playWhenReady) saveListening()
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) { saveListening(); markFinished(player.currentMediaItem?.mediaId) }
            }
        })
        sleepTimer = PlaybackSleepTimer(player, catalog::isPodcast, ::saveListening)
        catalog.preferences.registerOnSharedPreferenceChangeListener(classificationChanged)
        loudness.preferences.registerOnSharedPreferenceChangeListener(measured)
        getSharedPreferences("michi_preferences", MODE_PRIVATE).registerOnSharedPreferenceChangeListener(normalizeChanged)
        applyNormalization()
        handler.post(checkpoint)
    }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession.takeIf { controllerInfo.uid == android.os.Process.myUid() || controllerInfo.isTrusted }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player ?: return
        if (!player.playWhenReady || player.mediaItemCount == 0) stopSelf()
    }

    override fun onDestroy() {
        saveListening()
        scope.cancel()
        sleepTimer?.release(); sleepTimer = null
        catalog.preferences.unregisterOnSharedPreferenceChangeListener(classificationChanged)
        loudness.preferences.unregisterOnSharedPreferenceChangeListener(measured)
        getSharedPreferences("michi_preferences", MODE_PRIVATE).unregisterOnSharedPreferenceChangeListener(normalizeChanged)
        handler.removeCallbacksAndMessages(null)
        runCatching { enhancer?.release() }; enhancer = null
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        super.onDestroy()
    }
}
