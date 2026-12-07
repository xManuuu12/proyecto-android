package com.equipo.ecoquiz.features.home

import androidx.annotation.StringRes
import com.equipo.ecoquiz.R

enum class EcoRank(
    @StringRes val titleRes: Int,
    val minXp: Int,
    val nextXp: Int?
) {
    SEED(R.string.rank_seed, minXp = 0, nextXp = 100),
    SPROUT(R.string.rank_sprout, minXp = 100, nextXp = 300),
    GREEN_GUARDIAN(R.string.rank_green_guardian, minXp = 300, nextXp = 600),
    ECO_HERO(R.string.rank_eco_hero, minXp = 600, nextXp = null);

    fun nextRank(): EcoRank? = entries.getOrNull(ordinal + 1)

    companion object {
        fun fromXp(xp: Int): EcoRank {
            val safeXp = xp.coerceAtLeast(0)
            return entries.lastOrNull { safeXp >= it.minXp } ?: SEED
        }

        fun progressToNext(xp: Int): Float {
            val safeXp = xp.coerceAtLeast(0)
            val current = fromXp(safeXp)
            val target = current.nextXp ?: return 1f
            val span = (target - current.minXp).coerceAtLeast(1)
            return ((safeXp - current.minXp).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        }

        fun remainingXpToNext(xp: Int): Int {
            val safeXp = xp.coerceAtLeast(0)
            val target = fromXp(safeXp).nextXp ?: return 0
            return (target - safeXp).coerceAtLeast(0)
        }
    }
}

enum class QuizCategory(
    val apiKey: String?,
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int
) {
    ALL(null, R.string.category_all, R.string.category_all_desc),
    RECYCLING("reciclaje", R.string.category_recycling, R.string.category_recycling_desc),
    ENERGY("energia", R.string.category_energy, R.string.category_energy_desc),
    HABITS("habitos", R.string.category_habits, R.string.category_habits_desc)
}
