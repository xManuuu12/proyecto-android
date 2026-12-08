package com.equipo.ecoquiz.features.home

import android.content.Context

data class PlayerProgress(
    val totalXp: Int = 0,
    val gamesPlayed: Int = 0,
    val selectedAvatar: EcoAvatar = EcoAvatar.INITIAL
)

object PlayerProgressMerger {
    fun merge(local: PlayerProgress, remoteXp: Int, remoteGamesPlayed: Int): PlayerProgress {
        val mergedXp = maxOf(local.totalXp.coerceAtLeast(0), remoteXp.coerceAtLeast(0))
        val mergedGames = maxOf(local.gamesPlayed.coerceAtLeast(0), remoteGamesPlayed.coerceAtLeast(0))
        val safeAvatar = if (local.selectedAvatar.isUnlocked(mergedXp)) {
            local.selectedAvatar
        } else {
            EcoAvatar.INITIAL
        }
        return PlayerProgress(
            totalXp = mergedXp,
            gamesPlayed = mergedGames,
            selectedAvatar = safeAvatar
        )
    }
}

class PlayerProgressStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(accountKey: String): PlayerProgress {
        val norm = normalizeKey(accountKey)
        val xp = prefs.getInt("xp_$norm", 0).coerceAtLeast(0)
        val games = prefs.getInt("games_$norm", 0).coerceAtLeast(0)
        val avatarKey = prefs.getString("avatar_$norm", EcoAvatar.INITIAL.key)
        val avatar = EcoAvatar.entries.firstOrNull { it.key == avatarKey }
            ?.takeIf { it.isUnlocked(xp) }
            ?: EcoAvatar.INITIAL
        return PlayerProgress(totalXp = xp, gamesPlayed = games, selectedAvatar = avatar)
    }

    fun save(accountKey: String, progress: PlayerProgress) {
        val norm = normalizeKey(accountKey)
        prefs.edit()
            .putInt("xp_$norm", progress.totalXp.coerceAtLeast(0))
            .putInt("games_$norm", progress.gamesPlayed.coerceAtLeast(0))
            .putString("avatar_$norm", progress.selectedAvatar.key)
            .apply()
    }

    private fun normalizeKey(accountKey: String): String = accountKey.trim().lowercase()

    companion object {
        private const val PREFS_NAME = "ecoquiz_player_progress"
    }
}
