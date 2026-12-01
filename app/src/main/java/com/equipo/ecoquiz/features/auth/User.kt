package com.equipo.ecoquiz.features.auth

data class User(
    val id: String = "",
    val name: String,
    val email: String = "",
    val photoUrl: String? = null
)

data class GoogleAuthRequest(
    val idToken: String
)

data class AuthResponse(
    val user: User
)
