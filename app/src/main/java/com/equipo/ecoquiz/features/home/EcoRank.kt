package com.equipo.ecoquiz.features.home

import androidx.annotation.StringRes
import com.equipo.ecoquiz.R

enum class EcoRank(
    @StringRes val titleRes: Int,
    @StringRes val rewardRes: Int,
    val minXp: Int,
    val nextXp: Int?,
    val accentHex: Long
) {
    SEED(
        titleRes = R.string.rank_seed,
        rewardRes = R.string.rank_reward_seed,
        minXp = 0,
        nextXp = 100,
        accentHex = 0xFF14B8A6
    ),
    SPROUT(
        titleRes = R.string.rank_sprout,
        rewardRes = R.string.rank_reward_sprout,
        minXp = 100,
        nextXp = 300,
        accentHex = 0xFF22C55E
    ),
    GREEN_GUARDIAN(
        titleRes = R.string.rank_green_guardian,
        rewardRes = R.string.rank_reward_guardian,
        minXp = 300,
        nextXp = 600,
        accentHex = 0xFF0EA5E9
    ),
    ECO_HERO(
        titleRes = R.string.rank_eco_hero,
        rewardRes = R.string.rank_reward_hero,
        minXp = 600,
        nextXp = null,
        accentHex = 0xFFEAB308
    );

    fun nextRank(): EcoRank? = entries.getOrNull(ordinal + 1)

    fun isUnlocked(xp: Int): Boolean = xp.coerceAtLeast(0) >= minXp

    companion object {
        fun fromXp(xp: Int): EcoRank {
            val safeXp = xp.coerceAtLeast(0)
            return entries.lastOrNull { safeXp >= it.minXp } ?: SEED
        }

        fun detectLevelUp(previousXp: Int, newXp: Int): EcoRank? {
            val before = fromXp(previousXp)
            val after = fromXp(newXp)
            return if (after.ordinal > before.ordinal) after else null
        }

        fun unlockedRanks(xp: Int): List<EcoRank> = entries.filter { it.isUnlocked(xp) }

        fun canUseFiftyFifty(xp: Int): Boolean = SPROUT.isUnlocked(xp)

        fun canUseSkip(xp: Int): Boolean = GREEN_GUARDIAN.isUnlocked(xp)

        fun fromNameOrNull(name: String?): EcoRank? =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) }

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

enum class EcoAvatar(
    val key: String,
    val requiredRank: EcoRank,
    @StringRes val labelRes: Int
) {
    INITIAL("initial", EcoRank.SEED, R.string.avatar_initial),
    SPROUT("sprout", EcoRank.SPROUT, R.string.avatar_sprout),
    SHIELD("shield", EcoRank.GREEN_GUARDIAN, R.string.avatar_shield),
    CROWN("crown", EcoRank.ECO_HERO, R.string.avatar_crown);

    fun isUnlocked(xp: Int): Boolean = requiredRank.isUnlocked(xp)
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
