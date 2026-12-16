package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.util.Log
import com.example.data.catalog.SkinRarity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

enum class SfxEvent(val assetPath: String) {
    BUTTON_CLICK("audio/sfx/sfx_button_click.ogg"),
    BUTTON_PLAY_PRIMARY("audio/sfx/sfx_button_play_primary.ogg"),
    PIECE_MOVE("audio/sfx/sfx_piece_move.ogg"),
    PIECE_CAPTURE("audio/sfx/sfx_piece_capture.ogg"),
    PIECE_CROWNED("audio/sfx/sfx_piece_crowned.ogg"),
    MATCH_WIN("audio/sfx/sfx_match_win.ogg"),
    MATCH_LOSE("audio/sfx/sfx_match_lose.ogg"),
    MATCH_DRAW("audio/sfx/sfx_match_draw.ogg"),
    COINS_GAIN("audio/sfx/sfx_coins_gain.ogg"),
    COINS_SPEND("audio/sfx/sfx_coins_spend.ogg"),
    VAULT_EQUIP("audio/sfx/sfx_vault_equip.ogg"),
    ROULETTE_SPIN("audio/sfx/sfx_roulette_spin.ogg"),
    ROULETTE_WIN_COMMON("audio/sfx/sfx_roulette_win_common.ogg"),
    ROULETTE_WIN_LEGENDARY("audio/sfx/sfx_roulette_win_legendary.ogg"),
    FRIEND_REQUEST("audio/sfx/sfx_friend_request.ogg"),
    MENU_TRANSITION("audio/sfx/sfx_menu_transition.ogg"),
}

enum class MusicTrack(
    val assetPath: String,
    val isLooping: Boolean,
    val mixMultiplier: Float,
) {
    LOBBY_LOOP("audio/music/music_lobby_loop.ogg", isLooping = true, mixMultiplier = 1.0f),
    MATCH_LOOP("audio/music/music_match_loop.ogg", isLooping = true, mixMultiplier = 0.78f),
    VICTORY_STINGER("audio/music/music_victory_stinger.ogg", isLooping = false, mixMultiplier = 1.0f),
}

enum class MatchAudioOutcome {
    WIN,
    LOSS,
    DRAW,
}

object AudioManager {

    private const val TAG = "RoyalAudioManager"
    private const val MAX_STREAMS = 8
    private const val FADE_STEPS = 12
    private const val FADE_STEP_DELAY_MS = 35L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val initialized = AtomicBoolean(false)

    private var appContext: Context? = null
    private var soundPool: SoundPool? = null
    private val loadedSounds = ConcurrentHashMap<SfxEvent, Int>()
    private val readySoundIds = ConcurrentHashMap.newKeySet<Int>()

    private var musicPlayer: MediaPlayer? = null
    private var stingerPlayer: MediaPlayer? = null
    private var currentTrack: MusicTrack? = null
    private var desiredTrack: MusicTrack = MusicTrack.LOBBY_LOOP
    private var musicFadeJob: Job? = null

    @Volatile
    private var sfxEnabled: Boolean = true

    @Volatile
    private var musicEnabled: Boolean = true

    @Volatile
    private var sfxVolume: Float = 1.0f

    @Volatile
    private var musicVolume: Float = 0.7f

    @Volatile
    private var isAppInForeground: Boolean = true

    fun init(context: Context) {
        if (!initialized.compareAndSet(false, true)) return
        val ctx = context.applicationContext
        appContext = ctx

        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val pool = SoundPool.Builder()
            .setMaxStreams(MAX_STREAMS)
            .setAudioAttributes(attributes)
            .build()

        pool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                readySoundIds.add(sampleId)
            }
        }
        soundPool = pool

        scope.launch {
            preloadAllSfx(ctx, pool)
        }
    }

    private suspend fun preloadAllSfx(context: Context, pool: SoundPool) = withContext(Dispatchers.IO) {
        for (event in SfxEvent.entries) {
            runCatching {
                context.assets.openFd(event.assetPath).use { afd ->
                    if (afd.length > 0L) {
                        val soundId = pool.load(afd, 1)
                        if (soundId > 0) {
                            loadedSounds[event] = soundId
                        }
                    } else {
                        Log.d(TAG, "Placeholder SFX vazio ignorado: ${event.assetPath}")
                    }
                }
            }.onFailure { err ->
                Log.d(TAG, "SFX indisponível (${event.assetPath}): ${err.message}")
            }
        }
    }

    fun applySettings(
        sfxEnabled: Boolean,
        musicEnabled: Boolean,
        sfxVolume: Float,
        musicVolume: Float,
    ) {
        val prevMusicEnabled = this.musicEnabled
        this.sfxEnabled = sfxEnabled
        this.musicEnabled = musicEnabled
        this.sfxVolume = sfxVolume.coerceIn(0f, 1f)
        this.musicVolume = musicVolume.coerceIn(0f, 1f)

        val effectiveVolume = effectiveMusicVolume(currentTrack)
        if (!this.musicEnabled || this.musicVolume <= 0f) {
            musicFadeJob?.cancel()
            runCatching {
                if (musicPlayer?.isPlaying == true) musicPlayer?.pause()
                if (stingerPlayer?.isPlaying == true) {
                    stingerPlayer?.stop()
                    stingerPlayer?.release()
                    stingerPlayer = null
                }
            }
        } else {
            val player = musicPlayer
            if (player != null) {
                runCatching {
                    player.setVolume(effectiveVolume, effectiveVolume)
                    if (isAppInForeground && !player.isPlaying && stingerPlayer == null) {
                        player.start()
                    }
                }
            } else if (!prevMusicEnabled && isAppInForeground) {
                playMusic(desiredTrack, fadeIn = true)
            }
        }
    }

    fun playSfx(event: SfxEvent) {
        if (!sfxEnabled || sfxVolume <= 0f) return
        val pool = soundPool ?: return
        val soundId = loadedSounds[event] ?: return
        if (!readySoundIds.contains(soundId)) return
        val vol = sfxVolume.coerceIn(0f, 1f)
        pool.play(soundId, vol, vol, 1, 0, 1.0f)
    }

    fun playMusic(track: MusicTrack, fadeIn: Boolean = true) {
        if (track == MusicTrack.VICTORY_STINGER) {
            playVictoryStinger()
            return
        }
        desiredTrack = track

        val existing = musicPlayer
        if (currentTrack == track && existing != null) {
            if (musicEnabled && musicVolume > 0f && isAppInForeground && !existing.isPlaying && stingerPlayer == null) {
                val vol = effectiveMusicVolume(track)
                runCatching {
                    existing.setVolume(vol, vol)
                    existing.start()
                }
            }
            return
        }

        val ctx = appContext ?: return
        musicFadeJob?.cancel()
        musicFadeJob = scope.launch {
            // Smooth fade-out of active track
            val oldPlayer = musicPlayer
            if (oldPlayer != null) {
                fadeOutAndRelease(oldPlayer, currentTrack)
                musicPlayer = null
                currentTrack = null
            }

            if (!musicEnabled || musicVolume <= 0f || !isAppInForeground) {
                return@launch
            }

            val newPlayer = createPreparedPlayer(ctx, track) ?: return@launch
            musicPlayer = newPlayer
            currentTrack = track

            val targetVol = effectiveMusicVolume(track)
            if (fadeIn) {
                runCatching {
                    newPlayer.setVolume(0f, 0f)
                    newPlayer.start()
                }.onFailure {
                    releasePlayerSafely(newPlayer)
                    musicPlayer = null
                    currentTrack = null
                    return@launch
                }
                fadeInPlayer(newPlayer, targetVol)
            } else {
                runCatching {
                    newPlayer.setVolume(targetVol, targetVol)
                    newPlayer.start()
                }
            }
        }
    }

    fun playVictoryStinger() {
        if (!musicEnabled || musicVolume <= 0f || !isAppInForeground) return
        val ctx = appContext ?: return

        scope.launch {
            val pausedBackground = musicPlayer?.let { player ->
                runCatching {
                    if (player.isPlaying) {
                        player.pause()
                        true
                    } else {
                        false
                    }
                }.getOrDefault(false)
            } ?: false

            releasePlayerSafely(stingerPlayer)
            val stinger = createPreparedPlayer(ctx, MusicTrack.VICTORY_STINGER)
            if (stinger == null) {
                if (pausedBackground && musicEnabled && isAppInForeground) {
                    runCatching { musicPlayer?.start() }
                }
                return@launch
            }

            stingerPlayer = stinger
            val vol = effectiveMusicVolume(MusicTrack.VICTORY_STINGER)
            stinger.setVolume(vol, vol)
            stinger.setOnCompletionListener { completed ->
                releasePlayerSafely(completed)
                if (stingerPlayer === completed) {
                    stingerPlayer = null
                }
                if (musicEnabled && musicVolume > 0f && isAppInForeground) {
                    val bg = musicPlayer
                    if (bg != null) {
                        scope.launch {
                            runCatching {
                                bg.setVolume(0f, 0f)
                                bg.start()
                            }
                            fadeInPlayer(bg, effectiveMusicVolume(currentTrack))
                        }
                    }
                }
            }
            runCatching { stinger.start() }
        }
    }

    fun onAppForeground() {
        isAppInForeground = true
        if (!musicEnabled || musicVolume <= 0f) return
        val existing = musicPlayer
        if (existing != null) {
            if (stingerPlayer == null) {
                val vol = effectiveMusicVolume(currentTrack)
                runCatching {
                    existing.setVolume(vol, vol)
                    if (!existing.isPlaying) existing.start()
                }
            }
        } else {
            playMusic(desiredTrack, fadeIn = true)
        }
    }

    fun onAppBackground() {
        isAppInForeground = false
        musicFadeJob?.cancel()
        runCatching {
            if (musicPlayer?.isPlaying == true) musicPlayer?.pause()
            if (stingerPlayer?.isPlaying == true) stingerPlayer?.pause()
        }
    }

    // Semantic match & reward helpers ready for gameplay engine integration
    fun onPieceMoved() = playSfx(SfxEvent.PIECE_MOVE)
    fun onPieceCaptured() = playSfx(SfxEvent.PIECE_CAPTURE)
    fun onPieceCrowned() = playSfx(SfxEvent.PIECE_CROWNED)

    fun onMatchFinished(outcome: MatchAudioOutcome, isChampionshipWin: Boolean = false) {
        when (outcome) {
            MatchAudioOutcome.WIN -> {
                playSfx(SfxEvent.MATCH_WIN)
                if (isChampionshipWin || outcome == MatchAudioOutcome.WIN) {
                    playVictoryStinger()
                }
            }
            MatchAudioOutcome.LOSS -> playSfx(SfxEvent.MATCH_LOSE)
            MatchAudioOutcome.DRAW -> playSfx(SfxEvent.MATCH_DRAW)
        }
    }

    fun onRouletteReward(rarity: SkinRarity?, coinsGranted: Long) {
        if (rarity == SkinRarity.EPICA || rarity == SkinRarity.LENDARIA) {
            playSfx(SfxEvent.ROULETTE_WIN_LEGENDARY)
        } else if (rarity != null) {
            playSfx(SfxEvent.ROULETTE_WIN_COMMON)
        } else if (coinsGranted > 0L) {
            playSfx(SfxEvent.COINS_GAIN)
        }
    }

    fun release() {
        musicFadeJob?.cancel()
        releasePlayerSafely(musicPlayer)
        releasePlayerSafely(stingerPlayer)
        musicPlayer = null
        stingerPlayer = null
        currentTrack = null
        soundPool?.release()
        soundPool = null
        loadedSounds.clear()
        readySoundIds.clear()
        initialized.set(false)
    }

    private fun effectiveMusicVolume(track: MusicTrack?): Float {
        val multiplier = track?.mixMultiplier ?: 1.0f
        return (musicVolume * multiplier).coerceIn(0f, 1f)
    }

    private suspend fun createPreparedPlayer(context: Context, track: MusicTrack): MediaPlayer? =
        withContext(Dispatchers.IO) {
            runCatching {
                context.assets.openFd(track.assetPath).use { afd ->
                    if (afd.length <= 0L) {
                        Log.d(TAG, "Placeholder de música vazio ignorado: ${track.assetPath}")
                        return@withContext null
                    }
                    MediaPlayer().apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_GAME)
                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                .build()
                        )
                        setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                        isLooping = track.isLooping
                        prepare()
                    }
                }
            }.getOrElse { err ->
                Log.d(TAG, "Música indisponível (${track.assetPath}): ${err.message}")
                null
            }
        }

    private suspend fun fadeInPlayer(player: MediaPlayer, targetVol: Float) {
        for (step in 1..FADE_STEPS) {
            if (!musicEnabled || !isAppInForeground) break
            val v = targetVol * (step.toFloat() / FADE_STEPS.toFloat())
            runCatching { player.setVolume(v, v) }
            delay(FADE_STEP_DELAY_MS)
        }
        runCatching {
            val finalVol = if (musicEnabled) targetVol else 0f
            player.setVolume(finalVol, finalVol)
        }
    }

    private suspend fun fadeOutAndRelease(player: MediaPlayer, track: MusicTrack?) {
        val startVol = effectiveMusicVolume(track)
        val isPlaying = runCatching { player.isPlaying }.getOrDefault(false)
        if (isPlaying && startVol > 0f) {
            for (step in FADE_STEPS downTo 1) {
                val v = startVol * (step.toFloat() / FADE_STEPS.toFloat())
                runCatching { player.setVolume(v, v) }
                delay(FADE_STEP_DELAY_MS / 2)
            }
        }
        releasePlayerSafely(player)
    }

    private fun releasePlayerSafely(player: MediaPlayer?) {
        if (player == null) return
        runCatching {
            if (player.isPlaying) player.stop()
        }
        runCatching { player.release() }
    }
}
