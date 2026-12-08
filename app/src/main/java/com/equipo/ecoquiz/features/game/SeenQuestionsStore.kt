package com.equipo.ecoquiz.features.game

import android.content.Context

interface SeenQuestionsTracker {
    fun getSeenIds(scopeKey: String): Set<String>
    fun markSeen(scopeKey: String, questionId: String)
    fun clearScope(scopeKey: String)
}

class InMemorySeenQuestionsTracker : SeenQuestionsTracker {
    private val seenByScope = mutableMapOf<String, MutableSet<String>>()

    override fun getSeenIds(scopeKey: String): Set<String> =
        seenByScope[scopeKey]?.toSet() ?: emptySet()

    override fun markSeen(scopeKey: String, questionId: String) {
        if (questionId.isBlank()) return
        seenByScope.getOrPut(scopeKey) { mutableSetOf() }.add(questionId)
    }

    override fun clearScope(scopeKey: String) {
        seenByScope.remove(scopeKey)
    }
}

class SeenQuestionsStore(context: Context) : SeenQuestionsTracker {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun getSeenIds(scopeKey: String): Set<String> {
        return prefs.getStringSet(prefKey(scopeKey), emptySet())?.toSet() ?: emptySet()
    }

    override fun markSeen(scopeKey: String, questionId: String) {
        if (questionId.isBlank()) return
        val updated = getSeenIds(scopeKey).toMutableSet()
        if (updated.add(questionId)) {
            prefs.edit().putStringSet(prefKey(scopeKey), updated).apply()
        }
    }

    override fun clearScope(scopeKey: String) {
        prefs.edit().remove(prefKey(scopeKey)).apply()
    }

    private fun prefKey(scopeKey: String): String = "seen_${scopeKey.trim().lowercase()}"

    companion object {
        private const val PREFS_NAME = "ecoquiz_seen_questions"
    }
}

object QuestionRotationSelector {
    fun scopeKey(category: String?, mode: GameMode): String =
        if (mode == GameMode.RANKED_ENDLESS || category.isNullOrBlank()) {
            "all"
        } else {
            category.trim().lowercase()
        }

    fun selectDeck(
        pool: List<Question>,
        tracker: SeenQuestionsTracker,
        scopeKey: String,
        limit: Int? = null,
        shuffle: (List<Question>) -> List<Question> = { it.shuffled() }
    ): List<Question> {
        if (pool.isEmpty()) return emptyList()
        val seenIds = tracker.getSeenIds(scopeKey)
        val unseen = pool.filter { it.id !in seenIds }
        val seen = pool.filter { it.id in seenIds }

        val ordered = when {
            unseen.isEmpty() -> {
                tracker.clearScope(scopeKey)
                shuffle(pool)
            }
            limit != null && unseen.size < limit && seen.isNotEmpty() -> {
                val refill = shuffle(seen).take(limit - unseen.size)
                tracker.clearScope(scopeKey)
                shuffle(unseen) + refill
            }
            else -> shuffle(unseen) + shuffle(seen)
        }

        return if (limit != null) ordered.take(limit) else ordered
    }
}
