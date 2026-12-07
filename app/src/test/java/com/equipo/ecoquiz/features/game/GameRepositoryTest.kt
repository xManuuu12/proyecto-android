package com.equipo.ecoquiz.features.game

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class GameRepositoryTest {

    private class InMemoryQuestionDao(initial: List<Question> = emptyList()) : QuestionDao {
        private val items = LinkedHashMap<String, Question>().apply {
            initial.forEach { put(it.id, it) }
        }

        override suspend fun getAll(): List<Question> = items.values.toList()

        override suspend fun getByCategory(category: String): List<Question> =
            items.values.filter { it.category == category }

        override suspend fun saveAll(questions: List<Question>) {
            questions.forEach { items[it.id] = it }
        }
    }

    @Test
    fun `getQuestions online passes category and caches questions with category and explanation`() = runTest {
        var requestedCategory: String? = "unset"
        val remoteQuestion = Question(
            id = "remote-1",
            text = "¿Qué energía es renovable?",
            options = listOf("Carbón", "Petróleo", "Solar", "Gas"),
            correctIndex = 2,
            category = "energia",
            explanation = "La energía solar no emite gases de efecto invernadero al generarse."
        )
        val dao = InMemoryQuestionDao()
        val repo = GameRepository(
            api = object : GameService {
                override suspend fun getQuestions(category: String?): List<Question> {
                    requestedCategory = category
                    return listOf(remoteQuestion)
                }

                override suspend fun postScore(body: ScoreRequest) = Unit
            },
            dao = dao
        )

        val result = repo.getQuestions(category = "energia")

        assertFalse(result.isOffline)
        assertEquals("energia", requestedCategory)
        assertEquals(listOf(remoteQuestion), result.questions)
        assertEquals(listOf(remoteQuestion), dao.getByCategory("energia"))
    }

    @Test
    fun `getQuestions offline returns cached questions filtered by category from Room`() = runTest {
        val reciclajeQ = Question(
            id = "c-1",
            text = "¿Dónde va el vidrio?",
            options = listOf("Verde", "Azul", "Amarillo", "Gris"),
            correctIndex = 0,
            category = "reciclaje",
            explanation = "El vidrio se recicla indefinidamente en el contenedor verde."
        )
        val habitosQ = Question(
            id = "c-2",
            text = "¿Qué es compostar?",
            options = listOf("Quemar", "Crear abono", "Enterrar plástico", "Lavar"),
            correctIndex = 1,
            category = "habitos",
            explanation = "El compostaje convierte restos orgánicos en abono natural."
        )
        val dao = InMemoryQuestionDao(listOf(reciclajeQ, habitosQ))
        val repo = GameRepository(
            api = object : GameService {
                override suspend fun getQuestions(category: String?): List<Question> {
                    throw IOException("Sin conexión")
                }

                override suspend fun postScore(body: ScoreRequest) = Unit
            },
            dao = dao
        )

        val result = repo.getQuestions(category = "habitos")

        assertTrue(result.isOffline)
        assertEquals(listOf(habitosQ), result.questions)
    }

    @Test
    fun `getQuestions offline with empty cache seeds local fallback questions filtered by category`() = runTest {
        val dao = InMemoryQuestionDao()
        val repo = GameRepository(
            api = object : GameService {
                override suspend fun getQuestions(category: String?): List<Question> {
                    throw IOException("Sin conexión")
                }

                override suspend fun postScore(body: ScoreRequest) = Unit
            },
            dao = dao
        )

        val result = repo.getQuestions(category = "energia")

        assertTrue(result.isOffline)
        assertTrue(result.questions.isNotEmpty())
        assertTrue(result.questions.all { it.category == "energia" })
        assertTrue(result.questions.all { it.explanation.isNotBlank() })
        assertTrue(dao.getAll().size >= 10)
    }

    @Test
    fun `getQuestions with empty API response falls back to Room cache offline`() = runTest {
        val cached = Question(
            id = "cached-1",
            text = "¿Dónde va el cartón limpio?",
            options = listOf("Verde", "Azul", "Amarillo", "Gris"),
            correctIndex = 1,
            category = "reciclaje",
            explanation = "El cartón limpio va al contenedor azul."
        )
        val dao = InMemoryQuestionDao(listOf(cached))
        val repo = GameRepository(
            api = object : GameService {
                override suspend fun getQuestions(category: String?): List<Question> = emptyList()
                override suspend fun postScore(body: ScoreRequest) = Unit
            },
            dao = dao
        )

        val result = repo.getQuestions()

        assertTrue(result.isOffline)
        assertEquals(listOf(cached), result.questions)
    }

    @Test
    fun `sendScore returns true on API success and false on network error`() = runTest {
        var sentBody: ScoreRequest? = null
        val dao = InMemoryQuestionDao()
        val onlineRepo = GameRepository(
            api = object : GameService {
                override suspend fun getQuestions(category: String?): List<Question> = emptyList()
                override suspend fun postScore(body: ScoreRequest) {
                    sentBody = body
                }
            },
            dao = dao
        )

        assertTrue(onlineRepo.sendScore("Manuel", 80))
        assertEquals(ScoreRequest(userName = "Manuel", points = 80), sentBody)

        val offlineRepo = GameRepository(
            api = object : GameService {
                override suspend fun getQuestions(category: String?): List<Question> = emptyList()
                override suspend fun postScore(body: ScoreRequest) {
                    throw IOException("Sin conexión")
                }
            },
            dao = dao
        )

        assertFalse(offlineRepo.sendScore("Manuel", 80))
    }
}
