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
                text = "¿En qué contenedor se depositan las botellas de plástico y las latas?",
                options = listOf("Contenedor amarillo", "Contenedor azul", "Contenedor verde", "Contenedor marrón"),
                correctIndex = 0,
                category = "reciclaje",
                explanation = "El contenedor amarillo agrupa envases de plástico, latas y briks para facilitar su clasificación industrial."
            ),
            Question(
                id = "local-2",
                text = "¿Cuánto tiempo puede tardar en degradarse una botella de plástico PET?",
                options = listOf("Entre 5 y 10 años", "Alrededor de 50 años", "Más de 450 años", "Cerca de 100 años"),
                correctIndex = 2,
                category = "reciclaje",
                explanation = "Una botella PET tarda más de 450 años en descomponerse y suele fragmentarse en microplásticos persistentes."
            ),
            Question(
                id = "local-3",
                text = "¿Qué contenedor corresponde al papel y cartón limpios y secos?",
                options = listOf("Contenedor verde", "Contenedor azul", "Contenedor amarillo", "Contenedor gris"),
                correctIndex = 1,
                category = "reciclaje",
                explanation = "El papel y el cartón limpios van al contenedor azul para convertirse en nuevas fibras de celulosa."
            ),
            Question(
                id = "local-4",
                text = "¿Cuál de las 3R clásicas genera el mayor ahorro ambiental desde el origen?",
                options = listOf("Reciclar siempre", "Reutilizar envases", "Reducir el consumo", "Reemplazar modelos"),
                correctIndex = 2,
                category = "habitos",
                explanation = "Reducir evita extraer materias primas, fabricar, transportar y gestionar residuos desde el primer momento."
            ),
            Question(
                id = "local-5",
                text = "¿Dónde se deben llevar las pilas y baterías domésticas agotadas?",
                options = listOf("A la basura general", "Al contenedor amarillo", "Al contenedor verde", "A un punto limpio"),
                correctIndex = 3,
                category = "reciclaje",
                explanation = "Las pilas contienen metales pesados tóxicos; los puntos limpios evitan que contaminen suelos y acuíferos."
            ),
            Question(
                id = "local-6",
                text = "¿Qué porcentaje aproximado de energía se ahorra al reciclar aluminio frente a producirlo nuevo?",
                options = listOf("Cerca del 10%", "Cerca del 35%", "Cerca del 60%", "Cerca del 95%"),
                correctIndex = 3,
                category = "energia",
                explanation = "Fundir aluminio reciclado requiere solo alrededor del 5% de la energía necesaria para extraerlo de la bauxita."
            ),
            Question(
                id = "local-7",
                text = "¿Qué se debe hacer con el aceite de cocina usado una vez frío?",
                options = listOf(
                    "Llevarlo en botella a acopio",
                    "Verterlo por el fregadero",
                    "Mezclarlo con agua tibia",
                    "Regarlo sobre las macetas"
                ),
                correctIndex = 0,
                category = "reciclaje",
                explanation = "Almacenar el aceite frío en una botella cerrada y entregarlo en acopio evita obstrucciones y produce biodiésel."
            ),
            Question(
                id = "local-8",
                text = "¿Qué material puede reciclarse infinitas veces sin perder pureza ni resistencia?",
                options = listOf("Papel periódico", "Envases de vidrio", "Plástico PET", "Cartón corrugado"),
                correctIndex = 1,
                category = "reciclaje",
                explanation = "El vidrio fundido mantiene intactas sus propiedades físicas y puede reciclarse de manera indefinida."
            ),
            Question(
                id = "local-9",
                text = "¿Qué acción doméstica reduce de forma más directa el gasto eléctrico en iluminación?",
                options = listOf(
                    "Pintar techos de negro",
                    "Cambiar focos a tecnología LED",
                    "Dejar luces tenues todo el día",
                    "Usar lámparas halógenas clásicas"
                ),
                correctIndex = 1,
                category = "energia",
                explanation = "Los focos LED consumen hasta 80% menos electricidad que los incandescentes y duran muchas más horas."
            ),
            Question(
                id = "local-10",
                text = "¿Qué proceso describe correctamente al compostaje doméstico?",
                options = listOf(
                    "Quemar restos vegetales secos",
                    "Compactar envases plásticos",
                    "Convertir orgánicos en abono",
                    "Filtrar agua de lluvia urbana"
                ),
                correctIndex = 2,
                category = "habitos",
                explanation = "El compostaje transforma restos vegetales en abono fértil gracias a microorganismos y reduce basura en rellenos."
            )
        )
    }
}
