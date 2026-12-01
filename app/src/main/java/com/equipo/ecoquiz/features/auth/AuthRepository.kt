package com.equipo.ecoquiz.features.auth

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.equipo.ecoquiz.BuildConfig
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

class AuthRepository(
    private val api: AuthService
) {
    suspend fun signInWithGoogle(context: Context): Result<User> = runCatching {
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(BuildConfig.GOOGLE_WEB_CLIENT_ID)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        val credentialManager = CredentialManager.create(context)
        val result = credentialManager.getCredential(context, request)
        val credential = GoogleIdTokenCredential.createFrom(result.credential.data)
        val idToken = credential.idToken

        try {
            api.loginWithGoogle(GoogleAuthRequest(idToken)).user
        } catch (_: Exception) {
            // Si el backend aún está despertando o sin conexión, usamos el perfil del token
            User(
                id = credential.id,
                name = credential.displayName ?: credential.id,
                email = credential.id,
                photoUrl = credential.profilePictureUri?.toString()
            )
        }
    }
}
