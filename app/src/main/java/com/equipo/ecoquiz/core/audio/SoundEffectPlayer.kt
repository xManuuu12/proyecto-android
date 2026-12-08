package com.equipo.ecoquiz.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.equipo.ecoquiz.R

interface SoundFeedbackPlayer {
    fun playCorrect()
    fun playWrong()
    fun playLevelUp()
    fun release()
}

class AnswerSoundDispatcher(
    private val player: SoundFeedbackPlayer
) {
    fun onOptionSelected(
        selectedIndex: Int,
        correctIndex: Int,
        alreadyAnswered: Boolean,
        eliminatedIndices: Set<Int> = emptySet(),
        soundEnabled: Boolean = true
    ) {
        if (!soundEnabled || alreadyAnswered || selectedIndex in eliminatedIndices) return
        if (selectedIndex == correctIndex) {
            player.playCorrect()
        } else {
            player.playWrong()
        }
    }

    fun onLevelUp(leveledUp: Boolean, soundEnabled: Boolean = true) {
        if (!leveledUp || !soundEnabled) return
        player.playLevelUp()
    }
}

class AndroidSoundEffectPlayer(context: Context) : SoundFeedbackPlayer {
    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(3)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val loadedIds = mutableSetOf<Int>()
    private var pendingSoundId: Int? = null
    private var released = false

    private val correctId: Int
    private val wrongId: Int
    private val levelUpId: Int

    init {
        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0 && !released) {
                loadedIds.add(sampleId)
                if (pendingSoundId == sampleId) {
                    pendingSoundId = null
                    playSample(sampleId)
                }
            }
        }
        val appContext = context.applicationContext
        correctId = runCatching { soundPool.load(appContext, R.raw.sfx_correct, 1) }.getOrDefault(0)
        wrongId = runCatching { soundPool.load(appContext, R.raw.sfx_wrong, 1) }.getOrDefault(0)
        levelUpId = runCatching { soundPool.load(appContext, R.raw.sfx_level_up, 1) }.getOrDefault(0)
    }

    override fun playCorrect() = playOrQueue(correctId)

    override fun playWrong() = playOrQueue(wrongId)

    override fun playLevelUp() = playOrQueue(levelUpId)

    private fun playOrQueue(soundId: Int) {
        if (released || soundId == 0) return
        if (soundId in loadedIds) {
            playSample(soundId)
        } else {
            pendingSoundId = soundId
        }
    }

    private fun playSample(soundId: Int) {
        runCatching {
            soundPool.play(soundId, 0.85f, 0.85f, 1, 0, 1.0f)
        }
    }

    override fun release() {
        if (released) return
        released = true
        pendingSoundId = null
        loadedIds.clear()
        runCatching { soundPool.release() }
    }
}

class SoundSettingsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isSoundEnabled(): Boolean = prefs.getBoolean(KEY_SOUND_ENABLED, true)

    fun setSoundEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SOUND_ENABLED, enabled).apply()
    }

    companion object {
        private const val PREFS_NAME = "ecoquiz_audio_prefs"
        private const val KEY_SOUND_ENABLED = "sound_enabled"
    }
}
