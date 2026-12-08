package com.equipo.ecoquiz.features.ranking

import com.equipo.ecoquiz.R
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class RankingViewModelTest {
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeRankingService(
        private var handler: suspend () -> List<Score>
    ) : RankingService {
        var callCount: Int = 0
            private set

        fun setHandler(next: suspend () -> List<Score>) {
            handler = next
        }

        override suspend fun getRanking(): List<Score> {
            callCount += 1
            return handler()
        }
    }

    @Test
    fun `init loads top 10 scores sorted descending by points and tiebroken by createdAt`() = runTest {
        val unsortedScores = listOf(
            Score("PlayerLow", 10, "2026-12-01T10:00:00Z"),
            Score("TieLater", 90, "2026-12-01T12:00:00Z"),
            Score("Leader", 100, "2026-12-01T11:00:00Z"),
            Score("TieEarlier", 90, "2026-12-01T09:00:00Z"),
            Score("P5", 80, "2026-12-01T10:00:00Z"),
            Score("P6", 70, "2026-12-01T10:00:00Z"),
            Score("P7", 60, "2026-12-01T10:00:00Z"),
            Score("P8", 50, "2026-12-01T10:00:00Z"),
            Score("P9", 40, "2026-12-01T10:00:00Z"),
            Score("P10", 30, "2026-12-01T10:00:00Z"),
            Score("P11", 20, "2026-12-01T10:00:00Z"),
            Score("Excluded12", 5, "2026-12-01T10:00:00Z")
        )
        val service = FakeRankingService { unsortedScores }
        val vm = RankingViewModel(RankingRepository(service))

        advanceUntilIdle()

        val state = vm.state.value
        assertFalse(state.isLoading)
        assertFalse(state.hasError)
        assertNull(state.error)
        assertNull(state.errorResId)
        assertEquals(10, state.scores.size)
        assertEquals("Leader", state.scores[0].userName)
        assertEquals("TieEarlier", state.scores[1].userName)
        assertEquals("TieLater", state.scores[2].userName)
        assertEquals("P11", state.scores[9].userName)
    }

    @Test
    fun `init handles empty ranking list cleanly without error`() = runTest {
        val service = FakeRankingService { emptyList() }
        val vm = RankingViewModel(RankingRepository(service))

        advanceUntilIdle()

        val state = vm.state.value
        assertFalse(state.isLoading)
        assertFalse(state.hasError)
        assertTrue(state.scores.isEmpty())
        assertNull(state.errorResId)
    }

    @Test
    fun `network failure sets localized network error resource and stops loading`() = runTest {
        val service = FakeRankingService { throw IOException("Unable to resolve host") }
        val vm = RankingViewModel(RankingRepository(service))

        advanceUntilIdle()

        val state = vm.state.value
        assertFalse(state.isLoading)
        assertTrue(state.hasError)
        assertNull(state.error)
        assertEquals(R.string.ranking_network_error, state.errorResId)
    }

    @Test
    fun `generic failure without message sets localized load error resource without hardcoded Spanish`() = runTest {
        val service = FakeRankingService { throw RuntimeException() }
        val vm = RankingViewModel(RankingRepository(service))

        advanceUntilIdle()

        val state = vm.state.value
        assertFalse(state.isLoading)
        assertTrue(state.hasError)
        assertNull(state.error)
        assertEquals(R.string.ranking_load_error, state.errorResId)
    }

    @Test
    fun `refresh recovers from previous error and loads updated scores`() = runTest {
        val service = FakeRankingService { throw IOException("Offline") }
        val vm = RankingViewModel(RankingRepository(service))

        advanceUntilIdle()
        assertEquals(R.string.ranking_network_error, vm.state.value.errorResId)

        service.setHandler {
            listOf(
                Score("Manuel", 100, "2026-12-07T17:00:00Z"),
                Score("Ana", 80, "2026-12-07T16:00:00Z")
            )
        }
        vm.refresh()
        advanceUntilIdle()

        val state = vm.state.value
        assertFalse(state.isLoading)
        assertFalse(state.hasError)
        assertNull(state.errorResId)
        assertEquals(2, state.scores.size)
        assertEquals("Manuel", state.scores.first().userName)
        assertEquals(2, service.callCount)
    }

    @Test
    fun `non-forced refresh skips duplicate request while initial load is in flight`() = runTest {
        val gate = CompletableDeferred<List<Score>>()
        val service = FakeRankingService { gate.await() }
        val vm = RankingViewModel(RankingRepository(service))

        vm.refresh(force = false)
        gate.complete(listOf(Score("Manuel", 90, "2026-12-07T17:00:00Z")))
        advanceUntilIdle()

        assertEquals(1, service.callCount)
        assertEquals(1, vm.state.value.scores.size)
    }

    @Test
    fun `findPlayerStanding matches by userId computes gap to next player and detects leader`() {
        val scores = listOf(
            Score("Ana", 180, "2026-12-01T10:00:00Z", userId = "sub-ana"),
            Score("Manuel", 140, "2026-12-01T11:00:00Z", userId = "sub-manuel-1"),
            Score("Manuel", 90, "2026-12-01T12:00:00Z", userId = "sub-manuel-2")
        )

        val leaderStanding = findPlayerStanding(scores, "sub-ana", "Ana")
        assertEquals(1, leaderStanding?.rankPosition)
        assertNull(leaderStanding?.pointsToNext)
        assertNull(leaderStanding?.nextPlayerName)

        val secondManuel = findPlayerStanding(scores, "sub-manuel-2", "Manuel")
        assertEquals(3, secondManuel?.rankPosition)
        assertEquals(50, secondManuel?.pointsToNext)
        assertEquals("Manuel", secondManuel?.nextPlayerName)

        val missing = findPlayerStanding(scores, "sub-other", "Other")
        assertNull(missing)
    }

    @Test
    fun `score effectiveXp prefers higher totalXp over single-run high score for rank badge`() {
        val upgraded = Score("Manuel", points = 140, totalXp = 340)
        assertEquals(340, upgraded.effectiveXp)

        val legacy = Score("Ana", points = 120, totalXp = null)
        assertEquals(120, legacy.effectiveXp)
    }
}
