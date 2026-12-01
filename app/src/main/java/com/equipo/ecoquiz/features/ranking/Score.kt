package com.equipo.ecoquiz.features.ranking

data class Score(
    val userName: String,
    val points: Int,
    val createdAt: String? = null
)
