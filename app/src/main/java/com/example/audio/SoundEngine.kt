package com.egyphs.agalaqoddam.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.egyphs.agalaqoddam.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class RegionMusicTheme(val id: String, val displayNameAr: String) {
    TAHRIR("tahrir", "ميدان التحرير"),
    CORNICHE("corniche", "كورنيش النيل"),
    DOWNTOWN("downtown", "وسط البلد"),
    REMAYA("remaya", "ميدان الرماية والأهرام"),
    ZAMALEK("zamalek", "الزمالك"),
    ALEXANDRIA("alexandria", "الإسكندرية - محطة الرمل");

    companion object {
        fun forIndex(index: Int): RegionMusicTheme {
            val all = entries
            val safe = ((index % all.size) + all.size) % all.size
            return all[safe]
        }
    }
}

class SoundEngine(context: Context) {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile var sfxEnabled: Boolean = true
    @Volatile var musicEnabled: Boolean = true
    @Volatile var ambienceEnabled: Boolean = true
    @Volatile var voicesEnabled: Boolean = true
    @Volatile var musicVolume: Float = 0.78f
    @Volatile var ambienceVolume: Float = 0.42f
    @Volatile var sfxVolume: Float = 0.90f
    @Volatile var voicesVolume: Float = 1.00f

    @Volatile private var isAdPlaying: Boolean = false
    @Volatile private var isAppForeground: Boolean = true
    @Volatile private var hasAudioFocus: Boolean = true
    @Volatile private var isDucked: Boolean = false
    @Volatile private var isVoiceDucking: Boolean = false
    @Volatile private var isModalDucked: Boolean = false
    @Volatile private var isCelebrationDucked: Boolean = false
    @Volatile private var inGameplayScreen: Boolean = false
    @Volatile private var activeRegionIndex: Int = 0

    private val sampleRate = 44_100
    private var focusRequest: AudioFocusRequest? = null

    private enum class SfxCue(val fileName: String) {
        TAP("sfx_tap.wav"),
        SLIDE("sfx_slide.wav"),
        THUD("sfx_thud.wav"),
        UNLOCK("sfx_unlock.wav"),
        UNDO("sfx_undo.wav"),
        HINT("sfx_hint.wav"),
        WIN("sfx_win.wav"),
        STAR_1("sfx_star_1.wav"),
        STAR_2("sfx_star_2.wav"),
        STAR_3("sfx_star_3.wav")
    }

    private val sfxPcmMap: Map<SfxCue, ShortArray> by lazy {
        mapOf(
            SfxCue.TAP to synthWarmPluck(listOf(540f to 22, 760f to 26), gain = 0.72f, decay = 6.5f),
            SfxCue.SLIDE to synthWarmPluck(listOf(390f to 20, 510f to 22), gain = 0.65f, decay = 7.0f),
            SfxCue.THUD to synthThud(),
            SfxCue.UNLOCK to synthWarmPluck(listOf(587.33f to 70, 880f to 85, 1174.66f to 135), gain = 0.78f, decay = 4.2f),
            SfxCue.UNDO to synthSweep(640f, 260f, durationMs = 125, gain = 0.68f),
            SfxCue.HINT to synthWarmPluck(listOf(784f to 70, 987.77f to 75, 1318.51f to 145), gain = 0.74f, decay = 4.5f),
            SfxCue.WIN to synthWinFanfare(),
            SfxCue.STAR_1 to synthWarmPluck(listOf(783.99f to 65, 1046.50f to 140), gain = 0.76f, decay = 4.2f),
            SfxCue.STAR_2 to synthWarmPluck(listOf(987.77f to 65, 1318.51f to 150), gain = 0.78f, decay = 4.0f),
            SfxCue.STAR_3 to synthWarmPluck(listOf(1174.66f to 65, 1567.98f to 210), gain = 0.82f, decay = 3.6f)
        )
    }

    private var soundPool: SoundPool? = null
    private val cueToSoundId = ConcurrentHashMap<SfxCue, Int>()
    private val loadedSoundIds = ConcurrentHashMap<Int, Boolean>()

    private val musicLock = Any()
    private val musicSessionCounter = AtomicLong(0L)
    private val ambienceSessionCounter = AtomicLong(0L)
    @Volatile private var musicPlayer: MediaPlayer? = null
    @Volatile private var ambiencePlayer: MediaPlayer? = null
    @Volatile private var loadedMusicTheme: RegionMusicTheme? = null
    @Volatile private var fallbackBgmJob: Job? = null
    @Volatile private var activeBgmTrack: AudioTrack? = null
    @Volatile private var volumeRampJob: Job? = null
    @Volatile private var celebrationDuckJob: Job? = null
    @Volatile private var appliedMusicGain: Float = 0f
    @Volatile private var appliedAmbienceGain: Float = 0f
    private val regionPcmCache = ConcurrentHashMap<RegionMusicTheme, ShortArray>()

    private val voiceLock = Any()
    @Volatile private var voicePlayer: MediaPlayer? = null
    @Volatile private var tts: TextToSpeech? = null
    @Volatile private var ttsReady: Boolean = false
    @Volatile private var voiceDuckResetJob: Job? = null
    private val lastVoicePlayedAtMs = AtomicLong(0L)
    private val voiceSessionCounter = AtomicLong(0L)
    @Volatile private var lastWinAtMs: Long = 0L
    @Volatile private var lastHintAtMs: Long = 0L
    @Volatile private var brandAssetNames: Set<String>? = null

    private val focusListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_GAIN -> {
                hasAudioFocus = true
                isDucked = false
                smoothApplyMixVolumes(durationMs = 240L)
                refreshMusicState()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                isDucked = true
                smoothApplyMixVolumes(durationMs = 160L)
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT, AudioManager.AUDIOFOCUS_LOSS -> {
                hasAudioFocus = false
                stopVoiceInternal()
                pauseMusicInternal()
            }
        }
    }

    init {
        initSoundPoolAsync()
        initTextToSpeechSafe()
    }

    private fun initTextToSpeechSafe() {
        try {
            var createdEngine: TextToSpeech? = null
            createdEngine = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    try {
                        val instance = createdEngine ?: tts ?: return@TextToSpeech
                        instance.setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_GAME)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                .build()
                        )
                        val egLocale = Locale.forLanguageTag("ar-EG")
                        val arLocale = Locale.forLanguageTag("ar")
                        val resEg = instance.setLanguage(egLocale)
                        if (resEg == TextToSpeech.LANG_MISSING_DATA || resEg == TextToSpeech.LANG_NOT_SUPPORTED) {
                            instance.setLanguage(arLocale)
                        }
                        instance.setSpeechRate(1.04f)
                        instance.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) {
                                setVoiceDucking(true)
                            }

                            override fun onDone(utteranceId: String?) {
                                setVoiceDucking(false)
                            }

                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) {
                                setVoiceDucking(false)
                            }

                            override fun onError(utteranceId: String?, errorCode: Int) {
                                setVoiceDucking(false)
                            }

                            override fun onStop(utteranceId: String?, interrupted: Boolean) {
                                setVoiceDucking(false)
                            }
                        })
                        ttsReady = true
                    } catch (t: Throwable) {
                        Log.w(TAG, "TTS configuration skipped: ${t.message}")
                        ttsReady = false
                    }
                } else {
                    ttsReady = false
                }
            }
            tts = createdEngine
        } catch (t: Throwable) {
            Log.w(TAG, "TTS unavailable on device: ${t.message}")
            tts = null
            ttsReady = false
        }
    }

    private fun initSoundPoolAsync() {
        scope.launch(Dispatchers.IO) {
            try {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val pool = SoundPool.Builder()
                    .setMaxStreams(6)
                    .setAudioAttributes(attrs)
                    .build()
                pool.setOnLoadCompleteListener { _, sampleId, status ->
                    if (status == 0) {
                        loadedSoundIds[sampleId] = true
                    }
                }
                soundPool = pool

                val sfxDir = File(appContext.cacheDir, "agala_sfx").apply { mkdirs() }
                for (cue in SfxCue.entries) {
                    val wavFile = File(sfxDir, cue.fileName)
                    val wavBytes = encodeWav16BitMono(sfxPcmMap.getValue(cue), sampleRate)
                    FileOutputStream(wavFile).use { it.write(wavBytes) }
                    val id = pool.load(wavFile.absolutePath, 1)
                    if (id > 0) {
                        cueToSoundId[cue] = id
                    }
                }
            } catch (t: Throwable) {
                Log.w(TAG, "SoundPool init fallback active: ${t.message}")
            }
        }
    }

    fun setActiveRegion(regionIndex: Int) {
        val normalized = RegionMusicTheme.forIndex(regionIndex).ordinal
        if (activeRegionIndex == normalized) return
        activeRegionIndex = normalized
        resetRegionMusicPlayerOnlyInternal()
        refreshMusicState()
    }

    fun setInGameplay(inGameplay: Boolean) {
        if (inGameplayScreen == inGameplay) return
        inGameplayScreen = inGameplay
        if (!inGameplay) {
            isCelebrationDucked = false
        }
        smoothApplyMixVolumes(durationMs = 300L)
    }

    fun setModalDucked(ducked: Boolean) {
        if (isModalDucked == ducked) return
        isModalDucked = ducked
        smoothApplyMixVolumes(durationMs = 220L)
    }

    fun updatePreferences(
        music: Boolean,
        sfx: Boolean,
        voices: Boolean = this.voicesEnabled,
        ambience: Boolean = this.ambienceEnabled,
        musicVol: Float = this.musicVolume,
        ambienceVol: Float = this.ambienceVolume,
        sfxVol: Float = this.sfxVolume,
        voicesVol: Float = this.voicesVolume
    ) {
        musicEnabled = music
        ambienceEnabled = ambience
        sfxEnabled = sfx
        voicesEnabled = voices
        musicVolume = musicVol.coerceIn(0f, 1f)
        ambienceVolume = ambienceVol.coerceIn(0f, 1f)
        sfxVolume = sfxVol.coerceIn(0f, 1f)
        voicesVolume = voicesVol.coerceIn(0f, 1f)
        if (!voices) {
            stopVoiceInternal()
        }
        applyBusVolumesImmediate()
        refreshMusicState()
    }

    fun onAppResumed() {
        isAppForeground = true
        requestFocus()
        refreshMusicState()
    }

    fun onAppPaused() {
        isAppForeground = false
        stopVoiceInternal()
        pauseMusicInternal()
        abandonFocus()
    }

    fun onAdPlaybackStarted() {
        isAdPlaying = true
        stopVoiceInternal()
        pauseMusicInternal()
    }

    fun onAdPlaybackFinished() {
        isAdPlaying = false
        if (isAppForeground) {
            requestFocus()
            refreshMusicState()
        }
    }

    fun playTapSelect() = playCue(SfxCue.TAP)

    fun playSlideTick() = playCue(SfxCue.SLIDE)

    fun playBlockedThud() = playCue(SfxCue.THUD)

    fun playUnlockChime() = playCue(SfxCue.UNLOCK)

    fun playUndoSwoosh() = playCue(SfxCue.UNDO)

    fun playHintSparkle() {
        lastHintAtMs = System.currentTimeMillis()
        playCue(SfxCue.HINT)
    }

    fun playWinStinger() {
        lastWinAtMs = System.currentTimeMillis()
        triggerCelebrationDuck()
        playCue(SfxCue.WIN)
    }

    fun playStarPop(starNumber: Int) {
        val cue = when (starNumber) {
            1 -> SfxCue.STAR_1
            2 -> SfxCue.STAR_2
            else -> SfxCue.STAR_3
        }
        playCue(cue)
    }

    private fun triggerCelebrationDuck() {
        celebrationDuckJob?.cancel()
        isCelebrationDucked = true
        smoothApplyMixVolumes(durationMs = 120L)
        celebrationDuckJob = scope.launch {
            delay(1_450L)
            isCelebrationDucked = false
            smoothApplyMixVolumes(durationMs = 360L)
        }
    }

    fun playCollisionVoice(clipIndex: Int, phrase: String, ignoreCooldown: Boolean = false): Boolean {
        if (!voicesEnabled || isAdPlaying || !isAppForeground) return false
        val now = System.currentTimeMillis()
        val prev = lastVoicePlayedAtMs.get()
        if (!ignoreCooldown && !canTriggerVoice(prev, now)) return false
        lastVoicePlayedAtMs.set(now)

        val sessionId = voiceSessionCounter.incrementAndGet()
        scope.launch(Dispatchers.IO) {
            try {
                if (!voicesEnabled || isAdPlaying || !isAppForeground) return@launch
                if (playBundledVoiceAsset(clipIndex, sessionId)) {
                    return@launch
                }
                speakViaTtsFallback(phrase, sessionId)
            } catch (t: Throwable) {
                Log.w(TAG, "Collision voice playback skipped: ${t.message}")
                setVoiceDucking(false)
            }
        }
        return true
    }

    /**
     * The brand line «عجلة قدام يا اسطي», read from app/src/main/assets/voices/voice_agala_N.mp3
     * (or .ogg). It shares the single voice player with the collision clips, so the two can never
     * talk over each other, and it stays silent around a win or a hint. Returns false when the
     * clip is not bundled yet, so the caller falls back to the normal reaction line.
     */
    fun playBrandVoice(clipIndex: Int): Boolean {
        if (!voicesEnabled || isAdPlaying || !isAppForeground) return false
        if (isCelebrationDucked) return false
        val now = System.currentTimeMillis()
        if (lastWinAtMs > 0L && (now - lastWinAtMs) < BRAND_WIN_SILENCE_MS) return false
        if (lastHintAtMs > 0L && (now - lastHintAtMs) < BRAND_HINT_SILENCE_MS) return false
        val assetName = brandVoiceAssetName(clipIndex) ?: return false

        val sessionId = voiceSessionCounter.incrementAndGet()
        scope.launch(Dispatchers.IO) {
            try {
                if (!voicesEnabled || isAdPlaying || !isAppForeground) return@launch
                var played = false
                appContext.assets.openFd(assetName).use { afd ->
                    played = afd.length > 44L && playVoiceFromFd(afd, sessionId)
                }
                if (!played) setVoiceDucking(false)
            } catch (t: Throwable) {
                Log.w(TAG, "Brand voice playback skipped: " + t.message)
                setVoiceDucking(false)
            }
        }
        return true
    }

    private fun brandVoiceAssetName(clipIndex: Int): String? {
        val names = brandAssetNames ?: try {
            (appContext.assets.list("voices")?.toSet() ?: emptySet<String>()).also { brandAssetNames = it }
        } catch (_: Throwable) {
            emptySet<String>()
        }
        val base = "voice_agala_" + (clipIndex + 1)
        val fileName = names.firstOrNull { it == base + ".mp3" }
            ?: names.firstOrNull { it == base + ".ogg" }
            ?: return null
        // assets.list() returns bare names, but openFd() needs the path relative to assets/.
        return "voices/" + fileName
    }

    private fun playBundledVoiceAsset(clipIndex: Int, sessionId: Long): Boolean {
        val rawResId = rawCollisionVoiceResId(clipIndex)
        if (rawResId != 0) {
            try {
                appContext.resources.openRawResourceFd(rawResId).use { afd ->
                    if (afd.length > 44L && playVoiceFromFd(afd, sessionId)) {
                        return true
                    }
                }
            } catch (t: Throwable) {
                Log.w(TAG, "Raw voice clip #$clipIndex failed: ${t.message}")
            }
        }

        val oneBased = clipIndex + 1
        val candidates = listOf(
            "voices/voice_collision_$oneBased.mp3",
            "voices/voice_collision_$oneBased.wav",
            "voices/voice_collision_$oneBased.ogg"
        )
        for (assetPath in candidates) {
            try {
                appContext.assets.openFd(assetPath).use { afd ->
                    if (afd.length > 44L && playVoiceFromFd(afd, sessionId)) {
                        return true
                    }
                }
            } catch (_: Throwable) {
                // Bundled clip absent or unreadable; check next extension or fall back to TTS
            }
        }
        return false
    }

    private fun playVoiceFromFd(afd: android.content.res.AssetFileDescriptor, sessionId: Long): Boolean {
        val mp = MediaPlayer()
        try {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            val voiceVol = currentMixLevels().voiceGain
            mp.setVolume(voiceVol, voiceVol)
            mp.setOnCompletionListener { player ->
                synchronized(voiceLock) {
                    if (voicePlayer === player) {
                        voicePlayer = null
                    }
                }
                try {
                    player.release()
                } catch (_: Throwable) {
                }
                if (voiceSessionCounter.get() == sessionId) {
                    setVoiceDucking(false)
                }
            }
            mp.setOnErrorListener { player, _, _ ->
                synchronized(voiceLock) {
                    if (voicePlayer === player) {
                        voicePlayer = null
                    }
                }
                try {
                    player.release()
                } catch (_: Throwable) {
                }
                if (voiceSessionCounter.get() == sessionId) {
                    setVoiceDucking(false)
                }
                true
            }
            mp.prepare()
            synchronized(voiceLock) {
                if (voiceSessionCounter.get() != sessionId || !voicesEnabled || isAdPlaying || !isAppForeground) {
                    mp.release()
                    return false
                }
                stopVoicePlayerOnlyLocked()
                try {
                    tts?.stop()
                } catch (_: Throwable) {
                }
                voicePlayer = mp
                setVoiceDucking(true)
                scheduleVoiceDuckSafetyReset(sessionId)
                mp.start()
                return true
            }
        } catch (t: Throwable) {
            try {
                mp.release()
            } catch (_: Throwable) {
            }
            throw t
        }
    }

    private fun rawCollisionVoiceResId(clipIndex: Int): Int = when (clipIndex) {
        0 -> R.raw.voice_collision_1
        1 -> R.raw.voice_collision_2
        2 -> R.raw.voice_collision_3
        3 -> R.raw.voice_collision_4
        4 -> R.raw.voice_collision_5
        5 -> R.raw.voice_collision_6
        else -> 0
    }

    private fun speakViaTtsFallback(phrase: String, sessionId: Long) {
        val engine = tts
        if (engine == null || !ttsReady || phrase.isBlank()) return
        synchronized(voiceLock) {
            if (voiceSessionCounter.get() != sessionId || !voicesEnabled || isAdPlaying || !isAppForeground) return
            stopVoicePlayerOnlyLocked()
            try {
                val params = Bundle().apply {
                    putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, if (isDucked) 0.45f else 0.95f)
                }
                setVoiceDucking(true)
                scheduleVoiceDuckSafetyReset(sessionId)
                val status = engine.speak(phrase, TextToSpeech.QUEUE_FLUSH, params, "agala_voice_$sessionId")
                if (status != TextToSpeech.SUCCESS) {
                    setVoiceDucking(false)
                }
            } catch (t: Throwable) {
                Log.w(TAG, "TTS speak fallback failed gracefully: ${t.message}")
                setVoiceDucking(false)
            }
        }
    }

    private fun scheduleVoiceDuckSafetyReset(sessionId: Long) {
        voiceDuckResetJob?.cancel()
        voiceDuckResetJob = scope.launch {
            delay(4_500L)
            if (voiceSessionCounter.get() == sessionId) {
                setVoiceDucking(false)
            }
        }
    }

    private fun stopVoiceInternal() {
        voiceSessionCounter.incrementAndGet()
        voiceDuckResetJob?.cancel()
        voiceDuckResetJob = null
        synchronized(voiceLock) {
            stopVoicePlayerOnlyLocked()
            try {
                tts?.stop()
            } catch (_: Throwable) {
            }
        }
        setVoiceDucking(false)
    }

    private fun stopVoicePlayerOnlyLocked() {
        try {
            voicePlayer?.let { vp ->
                if (vp.isPlaying) vp.stop()
                vp.release()
            }
        } catch (_: Throwable) {
        }
        voicePlayer = null
    }

    private fun setVoiceDucking(ducking: Boolean) {
        if (isVoiceDucking == ducking) return
        isVoiceDucking = ducking
        smoothApplyMixVolumes(durationMs = if (ducking) 120L else 280L)
    }

    private fun playCue(cue: SfxCue) {
        if (!sfxEnabled || isAdPlaying || !isAppForeground) return
        val vol = currentMixLevels().sfxGain
        if (vol <= 0.001f) return
        val pool = soundPool
        val soundId = cueToSoundId[cue]
        if (pool != null && soundId != null && loadedSoundIds[soundId] == true) {
            try {
                val streamId = pool.play(soundId, vol, vol, 1, 0, 1.0f)
                if (streamId != 0) return
            } catch (_: Throwable) {
            }
        }
        playStreamFallback(sfxPcmMap.getValue(cue), vol)
    }

    private fun playStreamFallback(pcm: ShortArray, volume: Float) {
        scope.launch(Dispatchers.IO) {
            var track: AudioTrack? = null
            try {
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                if (minBuf <= 0) return@launch
                val bufBytes = maxOf(minBuf * 2, pcm.size * 2)
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufBytes)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
                if (track.state != AudioTrack.STATE_INITIALIZED) return@launch
                track.setVolume(volume)
                track.play()
                track.write(pcm, 0, pcm.size, AudioTrack.WRITE_BLOCKING)
                val tail = ShortArray(2048)
                track.write(tail, 0, tail.size, AudioTrack.WRITE_BLOCKING)
                val durationMs = (pcm.size * 1000L) / sampleRate + 60L
                delay(durationMs)
            } catch (t: Throwable) {
                Log.w(TAG, "SFX stream fallback skipped: ${t.message}")
            } finally {
                try {
                    if (track?.state == AudioTrack.STATE_INITIALIZED) {
                        track.stop()
                    }
                    track?.release()
                } catch (_: Throwable) {
                }
            }
        }
    }

    private fun refreshMusicState() {
        val focusAndForeground = isAppForeground && !isAdPlaying && hasAudioFocus
        if (musicEnabled && musicVolume > 0.005f && focusAndForeground) {
            startMusicInternal()
        } else {
            pauseRegionMusicOnlyInternal()
        }

        if (ambienceEnabled && ambienceVolume > 0.005f && focusAndForeground) {
            startAmbienceInternal()
        } else {
            pauseAmbienceOnlyInternal()
        }
        // Ensure volumes converge to current target after state transitions.
        ensureVolumeFollowerRunning()
    }

    private fun startMusicInternal() {
        val targetTheme = RegionMusicTheme.forIndex(activeRegionIndex)
        val session = musicSessionCounter.incrementAndGet()
        scope.launch(Dispatchers.IO) {
            if (!musicEnabled || musicVolume <= 0.005f || !isAppForeground || isAdPlaying || !hasAudioFocus) return@launch

            synchronized(musicLock) {
                val existing = musicPlayer
                if (existing != null && loadedMusicTheme == targetTheme) {
                    fallbackBgmJob?.cancel()
                    fallbackBgmJob = null
                    val targetGain = currentMixLevels().musicGain
                    try {
                        appliedMusicGain = targetGain
                        existing.setVolume(targetGain, targetGain)
                        if (!existing.isPlaying) {
                            existing.start()
                        }
                    } catch (_: Throwable) {
                    }
                    return@launch
                }
            }

            // Prepare MediaPlayer outside musicLock so main-thread lifecycle calls never block
            val preparedPlayer = prepareRegionMediaPlayer(targetTheme, session)

            synchronized(musicLock) {
                if (musicSessionCounter.get() != session || !musicEnabled || musicVolume <= 0.005f || !isAppForeground || isAdPlaying || !hasAudioFocus) {
                    try {
                        preparedPlayer?.release()
                    } catch (_: Throwable) {
                    }
                    return@launch
                }

                if (preparedPlayer != null) {
                    fallbackBgmJob?.cancel()
                    fallbackBgmJob = null
                    try {
                        musicPlayer?.release()
                    } catch (_: Throwable) {
                    }
                    musicPlayer = preparedPlayer
                    loadedMusicTheme = targetTheme
                    try {
                        // Gentle fade-in from subtle gain to prevent abrupt audio starts
                        val startGain = (currentMixLevels().musicGain * 0.20f).coerceIn(0f, 1f)
                        appliedMusicGain = startGain
                        preparedPlayer.setVolume(startGain, startGain)
                        preparedPlayer.start()
                        smoothApplyMixVolumes(durationMs = 340L)
                    } catch (t: Throwable) {
                        Log.w(TAG, "MediaPlayer start failed for ${targetTheme.id}, switching to procedural theme: ${t.message}")
                        try {
                            preparedPlayer.release()
                        } catch (_: Throwable) {
                        }
                        musicPlayer = null
                        loadedMusicTheme = null
                        startProceduralBgmForRegionLocked(targetTheme)
                    }
                } else {
                    try {
                        musicPlayer?.release()
                    } catch (_: Throwable) {
                    }
                    musicPlayer = null
                    loadedMusicTheme = targetTheme
                    startProceduralBgmForRegionLocked(targetTheme)
                }
            }
        }
    }

    private fun startAmbienceInternal() {
        val session = ambienceSessionCounter.incrementAndGet()
        scope.launch(Dispatchers.IO) {
            if (!ambienceEnabled || ambienceVolume <= 0.005f || !isAppForeground || isAdPlaying || !hasAudioFocus) return@launch

            synchronized(musicLock) {
                val existing = ambiencePlayer
                if (existing != null) {
                    val targetGain = currentMixLevels().ambienceGain
                    try {
                        appliedAmbienceGain = targetGain
                        existing.setVolume(targetGain, targetGain)
                        if (!existing.isPlaying) {
                            existing.start()
                        }
                    } catch (_: Throwable) {
                    }
                    return@launch
                }
            }

            val prepared = prepareAmbienceMediaPlayer(session)
            synchronized(musicLock) {
                if (ambienceSessionCounter.get() != session || !ambienceEnabled || ambienceVolume <= 0.005f || !isAppForeground || isAdPlaying || !hasAudioFocus) {
                    try {
                        prepared?.release()
                    } catch (_: Throwable) {
                    }
                    return@launch
                }
                if (prepared != null) {
                    try {
                        ambiencePlayer?.release()
                    } catch (_: Throwable) {
                    }
                    ambiencePlayer = prepared
                    try {
                        val startGain = (currentMixLevels().ambienceGain * 0.25f).coerceIn(0f, 1f)
                        appliedAmbienceGain = startGain
                        prepared.setVolume(startGain, startGain)
                        prepared.start()
                        smoothApplyMixVolumes(durationMs = 360L)
                    } catch (t: Throwable) {
                        Log.w(TAG, "Traffic ambience start skipped: ${t.message}")
                        try {
                            prepared.release()
                        } catch (_: Throwable) {
                        }
                        ambiencePlayer = null
                    }
                }
            }
        }
    }

    private fun prepareRegionMediaPlayer(theme: RegionMusicTheme, session: Long): MediaPlayer? {
        val rawResId = rawRegionMusicResId(theme)
        if (rawResId != 0) {
            try {
                appContext.resources.openRawResourceFd(rawResId).use { afd ->
                    val mp = MediaPlayer()
                    configureMusicMediaPlayer(mp, theme, session)
                    mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    mp.prepare()
                    return mp
                }
            } catch (t: Throwable) {
                Log.w(TAG, "Raw BGM unavailable for ${theme.id}, checking fallbacks: ${t.message}")
            }
        }

        val assetCandidates = listOf(
            "music/bgm_${theme.id}.mp3",
            "music/bgm_${theme.id}.wav",
            "music/bgm_${theme.id}.ogg"
        )
        for (assetPath in assetCandidates) {
            try {
                appContext.assets.openFd(assetPath).use { afd ->
                    if (afd.length <= 44L) return@use
                    val mp = MediaPlayer()
                    configureMusicMediaPlayer(mp, theme, session)
                    mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    mp.prepare()
                    return mp
                }
            } catch (_: Throwable) {
            }
        }
        return null
    }

    private fun prepareAmbienceMediaPlayer(session: Long): MediaPlayer? {
        try {
            appContext.resources.openRawResourceFd(R.raw.bgm_traffic_ambience).use { afd ->
                val mp = MediaPlayer()
                mp.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                mp.isLooping = true
                mp.setOnErrorListener { player, what, extra ->
                    Log.w(TAG, "Traffic ambience MediaPlayer error what=$what extra=$extra")
                    synchronized(musicLock) {
                        if (ambiencePlayer === player) {
                            ambiencePlayer = null
                        }
                        try {
                            player.release()
                        } catch (_: Throwable) {
                        }
                    }
                    true
                }
                mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                mp.prepare()
                if (ambienceSessionCounter.get() != session) {
                    mp.release()
                    return null
                }
                return mp
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Traffic ambience MP3 unavailable: ${t.message}")
            return null
        }
    }

    private fun rawRegionMusicResId(theme: RegionMusicTheme): Int = when (theme) {
        RegionMusicTheme.TAHRIR -> R.raw.bgm_tahrir
        RegionMusicTheme.CORNICHE -> R.raw.bgm_corniche
        RegionMusicTheme.DOWNTOWN -> R.raw.bgm_downtown
        RegionMusicTheme.REMAYA -> R.raw.bgm_remaya
        RegionMusicTheme.ZAMALEK -> R.raw.bgm_zamalek
        RegionMusicTheme.ALEXANDRIA -> R.raw.bgm_alexandria
    }

    private fun configureMusicMediaPlayer(mp: MediaPlayer, theme: RegionMusicTheme, session: Long) {
        mp.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
        )
        mp.isLooping = true
        mp.setOnErrorListener { player, what, extra ->
            Log.w(TAG, "Background music MediaPlayer error ($theme) what=$what extra=$extra")
            synchronized(musicLock) {
                if (musicPlayer === player) {
                    musicPlayer = null
                    loadedMusicTheme = null
                }
                try {
                    player.release()
                } catch (_: Throwable) {
                }
                if (musicSessionCounter.get() == session && musicEnabled && isAppForeground && !isAdPlaying && hasAudioFocus) {
                    startProceduralBgmForRegionLocked(theme)
                }
            }
            true
        }
    }

    private fun startProceduralBgmForRegionLocked(theme: RegionMusicTheme) {
        if (fallbackBgmJob?.isActive == true && loadedMusicTheme == theme) return
        fallbackBgmJob?.cancel()
        loadedMusicTheme = theme
        fallbackBgmJob = scope.launch(Dispatchers.IO) {
            val groove = regionPcmCache.getOrPut(theme) { synthRegionThemeLoop(theme, sampleRate) }
            var track: AudioTrack? = null
            try {
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                if (minBuf <= 0) return@launch
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
                if (track.state != AudioTrack.STATE_INITIALIZED) return@launch
                activeBgmTrack = track
                track.setVolume(currentProceduralVolume())
                track.play()
                val chunkSamples = 4096
                var pos = 0
                while (isActive && musicEnabled && isAppForeground && !isAdPlaying && hasAudioFocus &&
                    RegionMusicTheme.forIndex(activeRegionIndex) == theme
                ) {
                    val remaining = groove.size - pos
                    val len = minOf(chunkSamples, remaining)
                    track.setVolume(currentProceduralVolume())
                    track.write(groove, pos, len, AudioTrack.WRITE_BLOCKING)
                    pos = (pos + len) % groove.size
                }
            } catch (t: Throwable) {
                Log.w(TAG, "Procedural BGM (${theme.id}) stopped: ${t.message}")
            } finally {
                if (activeBgmTrack === track) {
                    activeBgmTrack = null
                }
                try {
                    if (track?.state == AudioTrack.STATE_INITIALIZED) {
                        track.stop()
                    }
                    track?.release()
                } catch (_: Throwable) {
                }
            }
        }
    }

    private fun pauseMusicInternal() {
        pauseRegionMusicOnlyInternal()
        pauseAmbienceOnlyInternal()
    }

    private fun pauseRegionMusicOnlyInternal() {
        musicSessionCounter.incrementAndGet()
        synchronized(musicLock) {
            fallbackBgmJob?.cancel()
            fallbackBgmJob = null
            try {
                musicPlayer?.let { mp ->
                    if (mp.isPlaying) {
                        mp.pause()
                    }
                }
            } catch (_: Throwable) {
            }
        }
    }

    private fun pauseAmbienceOnlyInternal() {
        ambienceSessionCounter.incrementAndGet()
        synchronized(musicLock) {
            try {
                ambiencePlayer?.let { ap ->
                    if (ap.isPlaying) {
                        ap.pause()
                    }
                }
            } catch (_: Throwable) {
            }
        }
    }

    private fun resetRegionMusicPlayerOnlyInternal() {
        musicSessionCounter.incrementAndGet()
        synchronized(musicLock) {
            fallbackBgmJob?.cancel()
            fallbackBgmJob = null
            try {
                musicPlayer?.release()
            } catch (_: Throwable) {
            }
            musicPlayer = null
            loadedMusicTheme = null
        }
    }

    private fun resetAllMusicPlayersInternal() {
        resetRegionMusicPlayerOnlyInternal()
        ambienceSessionCounter.incrementAndGet()
        volumeRampJob?.cancel()
        volumeRampJob = null
        celebrationDuckJob?.cancel()
        celebrationDuckJob = null
        synchronized(musicLock) {
            try {
                ambiencePlayer?.release()
            } catch (_: Throwable) {
            }
            ambiencePlayer = null
        }
    }

    private fun currentMixLevels(): MixLevels {
        return computeMixLevels(
            musicEnabled = musicEnabled,
            ambienceEnabled = ambienceEnabled,
            sfxEnabled = sfxEnabled,
            voicesEnabled = voicesEnabled,
            musicVolume = musicVolume,
            ambienceVolume = ambienceVolume,
            sfxVolume = sfxVolume,
            voicesVolume = voicesVolume,
            inGameplay = inGameplayScreen,
            isVoiceDucking = isVoiceDucking,
            isCelebrationOrModalDuck = isCelebrationDucked || isModalDucked,
            isSystemDucked = isDucked
        )
    }

    private fun currentProceduralVolume(): Float {
        return (currentMixLevels().musicGain * 0.72f).coerceIn(0f, 1f)
    }

    private fun applyBusVolumesImmediate() {
        volumeRampJob?.cancel()
        volumeRampJob = null
        val mix = currentMixLevels()
        synchronized(musicLock) {
            appliedMusicGain = mix.musicGain
            appliedAmbienceGain = mix.ambienceGain
            applyGainsLocked(mix.musicGain, mix.ambienceGain)
        }
    }

    /**
     * Smoothly follows target mix levels without cancel/restart churn.
     * Previous approach canceled and restarted an 8-step ramp on every ducking event,
     * which caused audible cutting/pumping (especially with frequent voice/SFX triggers).
     * This follower runs as a single loop and lerps toward the current target.
     */
    private fun smoothApplyMixVolumes(durationMs: Long = 260L) {
        // durationMs kept for call-site compatibility; follower uses fixed gentle smoothing.
        ensureVolumeFollowerRunning()
    }

    private fun ensureVolumeFollowerRunning() {
        if (volumeRampJob?.isActive == true) return
        volumeRampJob = scope.launch {
            try {
                var idleTicks = 0
                while (isActive) {
                    val target = currentMixLevels()
                    var delta = 0f
                    synchronized(musicLock) {
                        val curM = appliedMusicGain
                        val curA = appliedAmbienceGain
                        val nextM = curM + (target.musicGain - curM) * 0.28f
                        val nextA = curA + (target.ambienceGain - curA) * 0.28f
                        delta = kotlin.math.abs(target.musicGain - curM) + kotlin.math.abs(target.ambienceGain - curA)
                        val finalM = if (kotlin.math.abs(target.musicGain - nextM) < 0.01f) target.musicGain else nextM
                        val finalA = if (kotlin.math.abs(target.ambienceGain - nextA) < 0.01f) target.ambienceGain else nextA
                        if (kotlin.math.abs(finalM - curM) >= 0.003f || kotlin.math.abs(finalA - curA) >= 0.003f) {
                            appliedMusicGain = finalM
                            appliedAmbienceGain = finalA
                            applyGainsLocked(finalM, finalA)
                        } else if (delta < 0.01f) {
                            // snap to target to avoid drift
                            if (curM != target.musicGain || curA != target.ambienceGain) {
                                appliedMusicGain = target.musicGain
                                appliedAmbienceGain = target.ambienceGain
                                applyGainsLocked(target.musicGain, target.ambienceGain)
                            }
                        }
                    }
                    if (delta < 0.01f) {
                        idleTicks++
                        if (idleTicks >= 12) { // ~600ms idle, stop follower
                            break
                        }
                    } else {
                        idleTicks = 0
                    }
                    delay(50L)
                }
            } finally {
                // allow restart later
                if (volumeRampJob?.isActive != true) {
                    // no-op; reference may be replaced
                }
            }
        }
    }

    private fun applyGainsLocked(musicGain: Float, ambienceGain: Float) {
        try {
            musicPlayer?.setVolume(musicGain, musicGain)
        } catch (_: Throwable) {
        }
        try {
            ambiencePlayer?.setVolume(ambienceGain, ambienceGain)
        } catch (_: Throwable) {
        }
        try {
            val track = activeBgmTrack
            if (track != null && track.state == AudioTrack.STATE_INITIALIZED) {
                track.setVolume((musicGain * 0.72f).coerceIn(0f, 1f))
            }
        } catch (_: Throwable) {
        }
    }

    private fun requestFocus() {
        try {
            val am = audioManager ?: run {
                hasAudioFocus = true
                return
            }
            val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = focusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAcceptsDelayedFocusGain(false)
                    .setOnAudioFocusChangeListener(focusListener)
                    .build()
                    .also { focusRequest = it }
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    focusListener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN
                )
            }
            hasAudioFocus = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        } catch (_: Throwable) {
            hasAudioFocus = true
        }
    }

    private fun abandonFocus() {
        try {
            val am = audioManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { am.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(focusListener)
            }
        } catch (_: Throwable) {
        }
    }

    private fun synthWarmPluck(
        notes: List<Pair<Float, Int>>,
        gain: Float,
        decay: Float = 5.0f
    ): ShortArray {
        val totalSamples = notes.sumOf { (sampleRate * it.second) / 1000 }
        val out = ShortArray(totalSamples)
        var offset = 0
        for ((freq, ms) in notes) {
            val count = (sampleRate * ms) / 1000
            val attackSamples = (sampleRate * 4) / 1000
            for (i in 0 until count) {
                val t = i.toFloat() / sampleRate
                val attack = if (i < attackSamples) i.toFloat() / attackSamples.coerceAtLeast(1) else 1f
                val env = attack * exp(-decay * (i.toFloat() / count.coerceAtLeast(1)))
                val wave = if (freq <= 0f) {
                    0f
                } else {
                    (0.72f * sin(2.0 * PI * freq * t).toFloat() +
                        0.28f * sin(2.0 * PI * (freq * 2.0) * t).toFloat())
                }
                val sample = wave * env * gain
                out[offset + i] = (sample.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
            }
            offset += count
        }
        return out
    }

    private fun synthThud(): ShortArray {
        val ms = 115
        val count = (sampleRate * ms) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val p = i.toFloat() / count
            val freq = 185f - 95f * p
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-7.5f * p)
            val body = 0.70f * sin(phase).toFloat() + 0.30f * sin(phase * 2.2).toFloat()
            val sample = body * env * 0.80f
            out[i] = (sample.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthSweep(startHz: Float, endHz: Float, durationMs: Int, gain: Float): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val progress = i.toFloat() / count.coerceAtLeast(1)
            val freq = startHz + (endHz - startHz) * progress
            phase += 2.0 * PI * freq / sampleRate
            val env = sin(PI * progress).toFloat()
            val wave = 0.75f * sin(phase).toFloat() + 0.25f * sin(phase * 2.0).toFloat()
            val sample = wave * env * gain
            out[i] = (sample.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthWinFanfare(): ShortArray {
        val sirenNotes = listOf(
            Triple(698.46f, 880.00f, 115),
            Triple(587.33f, 783.99f, 115),
            Triple(698.46f, 880.00f, 130),
            Triple(0f, 0f, 65)
        )
        val hornSamples = sirenNotes.sumOf { (sampleRate * it.third) / 1000 }
        val fanfareNotes = listOf(523.25f to 105, 659.25f to 105, 783.99f to 120, 1046.5f to 280)
        val fanfare = synthWarmPluck(fanfareNotes, gain = 0.78f, decay = 3.6f)

        val out = ShortArray(hornSamples + fanfare.size)
        var offset = 0
        for ((f1, f2, ms) in sirenNotes) {
            val count = (sampleRate * ms) / 1000
            for (i in 0 until count) {
                val t = i.toFloat() / sampleRate
                val p = i.toFloat() / count.coerceAtLeast(1)
                val attack = (p * 10f).coerceAtMost(1f)
                val release = ((1f - p) * 9f).coerceAtMost(1f)
                val env = attack * release
                val sample = if (f1 <= 0f) 0f else {
                    (0.55f * sin(2.0 * PI * f1 * t).toFloat() + 0.45f * sin(2.0 * PI * f2 * t).toFloat()) * env * 0.65f
                }
                out[offset + i] = (sample.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
            }
            offset += count
        }
        fanfare.copyInto(out, destinationOffset = hornSamples)
        return out
    }

    fun release() {
        stopVoiceInternal()
        try {
            tts?.shutdown()
        } catch (_: Throwable) {
        }
        tts = null
        ttsReady = false
        resetAllMusicPlayersInternal()
        try {
            soundPool?.release()
        } catch (_: Throwable) {
        }
        soundPool = null
        cueToSoundId.clear()
        loadedSoundIds.clear()
        regionPcmCache.clear()
        abandonFocus()
    }

    companion object {
        private const val TAG = "SoundEngine"
        const val VOICE_COOLDOWN_MS = 2_200L

        /** Quiet window kept after the win stinger so the brand line never lands on top of it. */
        private const val BRAND_WIN_SILENCE_MS = 3_000L

        /** Quiet window kept after the hint sparkle, so the brand line never steps on the hint. */
        private const val BRAND_HINT_SILENCE_MS = 1_600L

        data class MixLevels(
            val musicGain: Float,
            val ambienceGain: Float,
            val sfxGain: Float,
            val voiceGain: Float
        )

        /**
         * Computes balanced per-bus output gains so the regional soundtrack, street traffic bed,
         * tactile SFX, and Egyptian driver voices never mask each other or clip.
         */
        fun computeMixLevels(
            musicEnabled: Boolean,
            ambienceEnabled: Boolean,
            sfxEnabled: Boolean,
            voicesEnabled: Boolean,
            musicVolume: Float,
            ambienceVolume: Float,
            sfxVolume: Float,
            voicesVolume: Float,
            inGameplay: Boolean,
            isVoiceDucking: Boolean,
            isCelebrationOrModalDuck: Boolean,
            isSystemDucked: Boolean
        ): MixLevels {
            val musicCtx = when {
                isSystemDucked -> 0.20f
                isVoiceDucking -> 0.24f
                isCelebrationOrModalDuck -> 0.45f
                inGameplay -> 0.88f
                else -> 1.00f
            }
            val ambienceCtx = when {
                isSystemDucked -> 0.15f
                isVoiceDucking -> 0.18f
                isCelebrationOrModalDuck -> 0.25f
                inGameplay -> 1.00f
                else -> 0.42f
            }
            val sysMul = if (isSystemDucked) 0.35f else 1.00f
            val voiceSysMul = if (isSystemDucked) 0.50f else 1.00f

            val musicGain = if (musicEnabled) {
                (musicVolume.coerceIn(0f, 1f) * 0.54f * musicCtx).coerceIn(0f, 1f)
            } else 0f
            val ambienceGain = if (ambienceEnabled) {
                (ambienceVolume.coerceIn(0f, 1f) * 0.28f * ambienceCtx).coerceIn(0f, 1f)
            } else 0f
            val sfxGain = if (sfxEnabled) {
                (sfxVolume.coerceIn(0f, 1f) * 0.95f * sysMul).coerceIn(0f, 1f)
            } else 0f
            val voiceGain = if (voicesEnabled) {
                (voicesVolume.coerceIn(0f, 1f) * 1.00f * voiceSysMul).coerceIn(0f, 1f)
            } else 0f

            return MixLevels(
                musicGain = musicGain,
                ambienceGain = ambienceGain,
                sfxGain = sfxGain,
                voiceGain = voiceGain
            )
        }

        fun canTriggerVoice(
            lastPlayedAtMs: Long,
            nowMs: Long,
            cooldownMs: Long = VOICE_COOLDOWN_MS
        ): Boolean {
            if (lastPlayedAtMs <= 0L) return true
            return (nowMs - lastPlayedAtMs) >= cooldownMs
        }

        /**
         * Synthesizes a cohesive, calm 4-second Egyptian Maqam loop tailored per region
         * with oud-like harmonic plucks, warm bass foundation, and gentle tabla/riq pulse.
         */
        fun synthRegionThemeLoop(theme: RegionMusicTheme, sampleRate: Int = 44_100): ShortArray {
            val (notes, bassHz, stepMs, timbreWarmth) = when (theme) {
                // Tahrir Square: Warm Nahawand D motif (fallback when raw MP3 unavailable)
                RegionMusicTheme.TAHRIR -> RegionGrooveSpec(
                    notes = listOf(293.66f, 349.23f, 440.00f, 392.00f, 349.23f, 329.63f, 293.66f, 0f,
                        293.66f, 440.00f, 466.16f, 440.00f, 392.00f, 349.23f, 293.66f, 261.63f),
                    bassHz = 146.83f,
                    stepMs = 250,
                    timbreWarmth = 0.28f
                )
                // Nile Corniche: Breezy Ajam F waterfront walk
                RegionMusicTheme.CORNICHE -> RegionGrooveSpec(
                    notes = listOf(349.23f, 440.00f, 523.25f, 466.16f, 440.00f, 392.00f, 349.23f, 440.00f,
                        523.25f, 587.33f, 523.25f, 466.16f, 440.00f, 392.00f, 349.23f, 0f),
                    bassHz = 174.61f,
                    stepMs = 250,
                    timbreWarmth = 0.22f
                )
                // Downtown: Upbeat Nahawand C vintage Cairo bustle
                RegionMusicTheme.DOWNTOWN -> RegionGrooveSpec(
                    notes = listOf(261.63f, 311.13f, 392.00f, 415.30f, 392.00f, 349.23f, 311.13f, 293.66f,
                        261.63f, 392.00f, 523.25f, 493.88f, 392.00f, 349.23f, 311.13f, 261.63f),
                    bassHz = 130.81f,
                    stepMs = 240,
                    timbreWarmth = 0.32f
                )
                // Remaya & Pyramids: Majestic Hijaz D (C# / F# / Bb flavor) desert breeze
                RegionMusicTheme.REMAYA -> RegionGrooveSpec(
                    notes = listOf(293.66f, 311.13f, 369.99f, 392.00f, 440.00f, 392.00f, 369.99f, 311.13f,
                        293.66f, 369.99f, 440.00f, 466.16f, 440.00f, 369.99f, 311.13f, 293.66f),
                    bassHz = 146.83f,
                    stepMs = 260,
                    timbreWarmth = 0.35f
                )
                // Zamalek: Smooth Kurd E evening Nile island lounge
                RegionMusicTheme.ZAMALEK -> RegionGrooveSpec(
                    notes = listOf(329.63f, 349.23f, 440.00f, 493.88f, 440.00f, 392.00f, 349.23f, 329.63f,
                        329.63f, 493.88f, 523.25f, 493.88f, 440.00f, 392.00f, 349.23f, 329.63f),
                    bassHz = 164.81f,
                    stepMs = 270,
                    timbreWarmth = 0.24f
                )
                // Alexandria - Raml Station: Coastal Rast G/C sea-breeze groove
                RegionMusicTheme.ALEXANDRIA -> RegionGrooveSpec(
                    notes = listOf(392.00f, 440.00f, 493.88f, 523.25f, 587.33f, 523.25f, 493.88f, 440.00f,
                        392.00f, 523.25f, 659.25f, 587.33f, 523.25f, 440.00f, 392.00f, 0f),
                    bassHz = 196.00f,
                    stepMs = 245,
                    timbreWarmth = 0.26f
                )
            }

            val samplesPerStep = (sampleRate * stepMs) / 1000
            val totalSamples = notes.size * samplesPerStep
            val out = ShortArray(totalSamples)
            val attackSamples = (sampleRate * 8) / 1000
            val fadeEdge = (sampleRate * 12) / 1000

            for (stepIdx in notes.indices) {
                val freq = notes[stepIdx]
                val stepStart = stepIdx * samplesPerStep
                val hasBass = (stepIdx % 2 == 0)
                val isDum = (stepIdx % 4 == 0)
                val isTak = (stepIdx % 4 == 2)

                for (i in 0 until samplesPerStep) {
                    val t = i.toFloat() / sampleRate
                    val progress = i.toFloat() / samplesPerStep.coerceAtLeast(1)
                    val attack = if (i < attackSamples) i.toFloat() / attackSamples.coerceAtLeast(1) else 1f
                    val pluckEnv = attack * exp(-4.4f * progress)

                    var sample = if (freq > 0f) {
                        val fundamental = sin(2.0 * PI * freq * t).toFloat()
                        val overtone2 = sin(2.0 * PI * freq * 2.0 * t).toFloat()
                        val overtone3 = sin(2.0 * PI * freq * 3.0 * t).toFloat()
                        ((0.66f * fundamental + timbreWarmth * overtone2 + 0.08f * overtone3) * pluckEnv * 0.26f)
                    } else 0f

                    if (hasBass) {
                        val bassEnv = attack * exp(-3.0f * progress)
                        sample += sin(2.0 * PI * bassHz * t).toFloat() * bassEnv * 0.14f
                    }

                    // Gentle tabla dum (low) / tak (light percussive click) pulse
                    if (isDum && i < sampleRate / 18) {
                        val dp = i.toFloat() / (sampleRate / 18f)
                        val dumHz = 115f - 45f * dp
                        sample += sin(2.0 * PI * dumHz * t).toFloat() * exp(-7.5f * dp) * 0.12f
                    } else if (isTak && i < sampleRate / 35) {
                        val tp = i.toFloat() / (sampleRate / 35f)
                        sample += sin(2.0 * PI * 420.0 * t).toFloat() * exp(-10f * tp) * 0.06f
                    }

                    val globalIdx = stepStart + i
                    val edgeGain = when {
                        globalIdx < fadeEdge -> globalIdx.toFloat() / fadeEdge.coerceAtLeast(1)
                        globalIdx > totalSamples - fadeEdge -> (totalSamples - globalIdx).toFloat() / fadeEdge.coerceAtLeast(1)
                        else -> 1f
                    }
                    out[globalIdx] = ((sample * edgeGain).coerceIn(-0.92f, 0.92f) * Short.MAX_VALUE).toInt().toShort()
                }
            }
            return out
        }

        private data class RegionGrooveSpec(
            val notes: List<Float>,
            val bassHz: Float,
            val stepMs: Int,
            val timbreWarmth: Float
        )

        fun encodeWav16BitMono(pcm: ShortArray, sampleRate: Int): ByteArray {
            val dataSize = pcm.size * 2
            val byteRate = sampleRate * 2
            val out = ByteArrayOutputStream(44 + dataSize)

            fun writeAscii(s: String) {
                out.write(s.toByteArray(Charsets.US_ASCII))
            }

            fun writeIntLE(v: Int) {
                out.write(v and 0xFF)
                out.write((v ushr 8) and 0xFF)
                out.write((v ushr 16) and 0xFF)
                out.write((v ushr 24) and 0xFF)
            }

            fun writeShortLE(v: Int) {
                out.write(v and 0xFF)
                out.write((v ushr 8) and 0xFF)
            }

            writeAscii("RIFF")
            writeIntLE(36 + dataSize)
            writeAscii("WAVE")
            writeAscii("fmt ")
            writeIntLE(16)
            writeShortLE(1)
            writeShortLE(1)
            writeIntLE(sampleRate)
            writeIntLE(byteRate)
            writeShortLE(2)
            writeShortLE(16)
            writeAscii("data")
            writeIntLE(dataSize)
            for (s in pcm) {
                writeShortLE(s.toInt())
            }
            return out.toByteArray()
        }
    }
}
