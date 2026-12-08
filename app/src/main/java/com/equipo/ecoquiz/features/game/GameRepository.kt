package com.equipo.ecoquiz.features.game

data class QuestionsResult(
    val questions: List<Question>,
    val isOffline: Boolean
)

class GameRepository(
    private val api: GameService,
    private val dao: QuestionDao
) {
    suspend fun getQuestions(category: String? = null): QuestionsResult {
        val normalizedCategory = category?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        return try {
            val remote = api.getQuestions(normalizedCategory).map { it.normalized() }
            if (remote.isNotEmpty()) {
                dao.saveAll(remote)
                QuestionsResult(questions = remote, isOffline = false)
            } else {
                loadFromLocalOrFallback(normalizedCategory)
            }
        } catch (_: Exception) {
            loadFromLocalOrFallback(normalizedCategory)
        }
    }

    private suspend fun loadFromLocalOrFallback(category: String?): QuestionsResult {
        val cached = if (category != null) {
            dao.getByCategory(category)
        } else {
            dao.getAll()
        }
        if (cached.isNotEmpty()) {
            return QuestionsResult(questions = cached, isOffline = true)
        }
        dao.saveAll(LOCAL_FALLBACK_QUESTIONS)
        val fallback = if (category != null) {
            LOCAL_FALLBACK_QUESTIONS.filter { it.category == category }
                .ifEmpty { LOCAL_FALLBACK_QUESTIONS }
        } else {
            LOCAL_FALLBACK_QUESTIONS
        }
        return QuestionsResult(questions = fallback, isOffline = true)
    }

    suspend fun sendScore(userName: String, points: Int, userId: String? = null): Boolean {
        return try {
            api.postScore(ScoreRequest(userName = userName, points = points, userId = userId))
            true
        } catch (_: Exception) {
            false
        }
    }

    suspend fun syncPlayerProgress(
        userId: String,
        userName: String,
        totalXp: Int,
        gamesPlayed: Int
    ): PlayerProgressResponse? {
        return try {
            api.syncPlayerXp(
                XpSyncRequest(
                    userId = userId,
                    userName = userName,
                    totalXp = totalXp,
                    gamesPlayed = gamesPlayed
                )
            )
        } catch (_: Exception) {
            null
        }
    }

    suspend fun fetchPlayerProgress(userId: String): PlayerProgressResponse? {
        return try {
            api.getPlayerProgress(userId)
        } catch (_: Exception) {
            null
        }
    }

    private fun Question.normalized(): Question {
        @Suppress("SENSELESS_COMPARISON")
        val safeCategory = if (category == null || category.isBlank()) {
            Question.DEFAULT_CATEGORY
        } else {
            category.trim().lowercase()
        }
        @Suppress("SENSELESS_COMPARISON")
        val safeExplanation = if (explanation == null) "" else explanation
        return if (safeCategory == category && safeExplanation == explanation) {
            this
        } else {
            copy(category = safeCategory, explanation = safeExplanation)
        }
    }

    companion object {
        private val LOCAL_FALLBACK_QUESTIONS = listOf(
            Question(
                id = "local-1",
                text = "¿En qué contenedor se depositan las botellas de plástico y latas?",
                options = listOf("Amarillo", "Azul", "Verde", "Orgánico"),
                correctIndex = 0,
                category = "reciclaje",
                explanation = "El contenedor amarillo reúne envases de plástico, latas y briks para facilitar su clasificación y reciclaje."
            ),
            Question(
                id = "local-2",
                text = "¿Cuánto tiempo puede tardar en degradarse una botella de plástico PET?",
                options = listOf("5 años", "50 años", "Más de 450 años", "10 años"),
                correctIndex = 2,
                category = "reciclaje",
                explanation = "Una botella PET puede tardar más de 450 años en descomponerse y fragmentarse en microplásticos en el ambiente."
            ),
            Question(
                id = "local-3",
                text = "¿Qué contenedor se usa para reciclar papel y cartón limpios?",
                options = listOf("Verde", "Azul", "Amarillo", "Gris"),
                correctIndex = 1,
                category = "reciclaje",
                explanation = "El papel y el cartón limpios y secos van al contenedor azul para reciclarse en nuevas fibras y evitar talar árboles."
            ),
            Question(
                id = "local-4",
                text = "¿Cuál de las 3R tiene mayor impacto positivo para el planeta?",
                options = listOf("Reciclar", "Reutilizar", "Reducir", "Reemplazar"),
                correctIndex = 2,
                category = "habitos",
                explanation = "Reducir el consumo evita fabricar, transportar y desechar productos nuevos, generando el mayor ahorro ambiental."
            ),
            Question(
                id = "local-5",
                text = "¿Dónde se deben desechar las pilas y baterías usadas?",
                options = listOf(
                    "Basura común",
                    "Contenedor amarillo",
                    "Punto limpio o centro de acopio",
                    "Contenedor verde"
                ),
                correctIndex = 2,
                category = "reciclaje",
                explanation = "Las pilas contienen metales pesados tóxicos; llevarlas a un punto limpio evita contaminar suelos y mantos acuíferos."
            ),
            Question(
                id = "local-6",
                text = "¿Qué porcentaje aproximado de energía se ahorra al reciclar aluminio frente a fabricarlo nuevo?",
                options = listOf("10%", "35%", "60%", "95%"),
                correctIndex = 3,
                category = "energia",
                explanation = "Reciclar aluminio ahorra hasta un 95% de la energía necesaria para extraerlo y refinarlo desde la bauxita."
            ),
            Question(
                id = "local-7",
                text = "¿Qué debemos hacer con el aceite de cocina usado?",
                options = listOf(
                    "Tirarlo por el fregadero",
                    "Guardarlo en una botella y llevarlo a un punto limpio",
                    "Mezclarlo con agua caliente",
                    "Echarlo en las plantas"
                ),
                correctIndex = 1,
                category = "reciclaje",
                explanation = "Almacenar el aceite frío en una botella cerrada y llevarlo a acopio evita obstruir tuberías y permite producir biodiésel."
            ),
            Question(
                id = "local-8",
                text = "¿Qué material se puede reciclar infinitas veces sin perder calidad?",
                options = listOf("Papel", "Vidrio", "Plástico PET", "Cartón"),
                correctIndex = 1,
                category = "reciclaje",
                explanation = "El vidrio es 100% reciclable y conserva intactas sus propiedades físicas aunque se funda infinitas veces."
            ),
            Question(
                id = "local-9",
                text = "¿Qué acción reduce más el consumo eléctrico en casa?",
                options = listOf(
                    "Dejar cargadores enchufados",
                    "Usar focos LED y desconectar equipos en standby",
                    "Subir la calefacción",
                    "Lavar con agua muy caliente"
                ),
                correctIndex = 1,
                category = "energia",
                explanation = "Los focos LED consumen hasta 80% menos electricidad que los incandescentes y desconectar aparatos elimina el gasto oculto."
            ),
            Question(
                id = "local-10",
                text = "¿Qué es el compostaje?",
                options = listOf(
                    "Quemar residuos orgánicos",
                    "Transformar restos orgánicos en abono natural",
                    "Compactar botellas de plástico",
                    "Filtrar agua de lluvia"
                ),
                correctIndex = 1,
                category = "habitos",
                explanation = "El compostaje descompone restos vegetales en abono rico en nutrientes y reduce las emisiones de metano en rellenos sanitarios."
            )
        )
    }
}
