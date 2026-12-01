package com.equipo.ecoquiz.features.auth

import retrofit2.http.Body
import retrofit2.http.POST

interface AuthService {
    @POST("auth/google")
    suspend fun loginWithGoogle(@Body request: GoogleAuthRequest): AuthResponse
}
