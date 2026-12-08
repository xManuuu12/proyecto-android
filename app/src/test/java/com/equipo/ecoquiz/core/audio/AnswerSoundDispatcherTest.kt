package com.equipo.ecoquiz.core.audio

import org.junit.Assert.assertEquals
import org.junit.Test

class AnswerSoundDispatcherTest {

    private class RecordingSoundPlayer : SoundFeedbackPlayer {
        val events = mutableListOf<String>()

        override fun playCorrect() {
            events.add("correct")
        }

        override fun playWrong() {
            events.add("wrong")
        }

        override fun playLevelUp() {
            events.add("level_up")
        }

        override fun release() {
            events.add("release")
        }
    }

    @Test
    fun `plays correct sound when selected option matches correctIndex`() {
        val player = RecordingSoundPlayer()
        val dispatcher = AnswerSoundDispatcher(player)

        dispatcher.onOptionSelected(
            selectedIndex = 2,
            correctIndex = 2,
            alreadyAnswered = false,
            soundEnabled = true
        )

        assertEquals(listOf("correct"), player.events)
    }

    @Test
    fun `plays wrong sound when selected option does not match correctIndex`() {
        val player = RecordingSoundPlayer()
        val dispatcher = AnswerSoundDispatcher(player)

        dispatcher.onOptionSelected(
            selectedIndex = 1,
            correctIndex = 2,
            alreadyAnswered = false,
            soundEnabled = true
        )

        assertEquals(listOf("wrong"), player.events)
    }

    @Test
    fun `does not play sounds when muted`() {
        val player = RecordingSoundPlayer()
        val dispatcher = AnswerSoundDispatcher(player)

        dispatcher.onOptionSelected(2, 2, alreadyAnswered = false, soundEnabled = false)
        dispatcher.onOptionSelected(1, 2, alreadyAnswered = false, soundEnabled = false)
        dispatcher.onLevelUp(leveledUp = true, soundEnabled = false)

        assertEquals(emptyList<String>(), player.events)
    }

    @Test
    fun `ignores double tap and eliminated fifty-fifty options`() {
        val player = RecordingSoundPlayer()
        val dispatcher = AnswerSoundDispatcher(player)

        dispatcher.onOptionSelected(
            selectedIndex = 2,
            correctIndex = 2,
            alreadyAnswered = true,
            soundEnabled = true
        )
        dispatcher.onOptionSelected(
            selectedIndex = 0,
            correctIndex = 2,
            alreadyAnswered = false,
            eliminatedIndices = setOf(0, 1),
            soundEnabled = true
        )

        assertEquals(emptyList<String>(), player.events)
    }

    @Test
    fun `plays level up sound only when leveledUp and soundEnabled are true`() {
        val player = RecordingSoundPlayer()
        val dispatcher = AnswerSoundDispatcher(player)

        dispatcher.onLevelUp(leveledUp = false, soundEnabled = true)
        dispatcher.onLevelUp(leveledUp = true, soundEnabled = true)

        assertEquals(listOf("level_up"), player.events)
    }
}
