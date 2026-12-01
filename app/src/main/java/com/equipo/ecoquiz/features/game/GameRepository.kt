package com.equipo.ecoquiz.features.game

data class QuestionsResult(
    val questions: List<Question>,
    val isOffline: Boolean
)

class GameRepository(
    private val api: GameService,
    private val dao: QuestionDao
) {
    suspend fun getQuestions(): QuestionsResult {
        return try {
            val remote = api.getQuestions()
            if (remote.isNotEmpty()) {
                dao.saveAll(remote)
                QuestionsResult(questions = remote, isOffline = false)
            } else {
                loadFromLocalOrFallback()
            }
        } catch (_: Exception) {
            loadFromLocalOrFallback()
        }
    }

    private suspend fun loadFromLocalOrFallback(): QuestionsResult {
        val cached = dao.getAll()
        if (cached.isNotEmpty()) {
            return QuestionsResult(questions = cached, isOffline = true)
        }
        dao.saveAll(LOCAL_FALLBACK_QUESTIONS)
        return QuestionsResult(questions = LOCAL_FALLBACK_QUESTIONS, isOffline = true)
    }

    suspend fun sendScore(userName: String, points: Int): Boolean {
        return try {
            api.postScore(ScoreRequest(userName = userName, points = points))
            true
        } catch (_: Exception) {
            false
        }
    }

    companion object {
        private val LOCAL_FALLBACK_QUESTIONS = listOf(
            Question(
                id = "local-1",
                text = "¿En qué contenedor se depositan las botellas de plástico y latas?",
                options = listOf("Amarillo", "Azul", "Verde", "Orgánico"),
                correctIndex = 0
            ),
            Question(
                id = "local-2",
                text = "¿Cuánto tiempo puede tardar en degradarse una botella de plástico PET?",
                options = listOf("5 años", "50 años", "Más de 450 años", "10 años"),
                correctIndex = 2
            ),
            Question(
                id = "local-3",
                text = "¿Qué contenedor se usa para reciclar papel y cartón limpios?",
                options = listOf("Verde", "Azul", "Amarillo", "Gris"),
                correctIndex = 1
            ),
            Question(
                id = "local-4",
                text = "¿Cuál de las 3R tiene mayor impacto positivo para el planeta?",
                options = listOf("Reciclar", "Reutilizar", "Reducir", "Reemplazar"),
                correctIndex = 2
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
                correctIndex = 2
            ),
            Question(
                id = "local-6",
                text = "¿Qué porcentaje aproximado de energía se ahorra al reciclar aluminio frente a fabricarlo nuevo?",
                options = listOf("10%", "35%", "60%", "95%"),
                correctIndex = 3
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
                correctIndex = 1
            ),
            Question(
                id = "local-8",
                text = "¿Qué material se puede reciclar infinitas veces sin perder calidad?",
                options = listOf("Papel", "Vidrio", "Plástico PET", "Cartón"),
                correctIndex = 1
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
                correctIndex = 1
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
                correctIndex = 1
            )
        )
    }
}
