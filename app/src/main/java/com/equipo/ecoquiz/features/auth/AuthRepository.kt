package com.equipo.ecoquiz.features.auth

import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.equipo.ecoquiz.BuildConfig
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException

data class GoogleCredentialPayload(
    val idToken: String,
    val id: String,
    val displayName: String?,
    val photoUrl: String?
)

class GoogleSignInCancelledException : Exception("Google Sign-In cancelled by user")

class GoogleNoCredentialException : Exception("No Google account credential available")

class GoogleSignInNotConfiguredException : Exception("GOOGLE_WEB_CLIENT_ID is not configured")

open class AuthRepository(
    private val api: AuthService,
    private val webClientId: String = BuildConfig.GOOGLE_WEB_CLIENT_ID,
    private val credentialProvider: suspend (Context, String) -> GoogleCredentialPayload = ::requestGoogleCredential,
    private val logger: (String) -> Unit = { message ->
        runCatching { Log.d(TAG, message) }
    }
) {
    open suspend fun signInWithGoogle(context: Context): Result<User> =
        signInWithGoogleCredential { serverClientId ->
            credentialProvider(context, serverClientId)
        }

    internal suspend fun signInWithGoogleCredential(
        provider: suspend (String) -> GoogleCredentialPayload
    ): Result<User> {
        val trimmedClientId = webClientId.trim()
        if (trimmedClientId.isEmpty() || trimmedClientId.startsWith("TU_")) {
            return Result.failure(GoogleSignInNotConfiguredException())
        }

        val credential = try {
            provider(trimmedClientId)
        } catch (e: CancellationException) {
            throw e
        } catch (_: GetCredentialCancellationException) {
            logger("Google Sign-In cancelled by user")
            return Result.failure(GoogleSignInCancelledException())
        } catch (_: NoCredentialException) {
            logger("No Google account available on device")
            return Result.failure(GoogleNoCredentialException())
        } catch (e: Exception) {
            logger("Credential Manager failed: ${e.javaClass.simpleName}")
            return Result.failure(e)
        }

        return try {
            val verifiedUser = api.loginWithGoogle(GoogleAuthRequest(credential.idToken)).user
            logger("Backend verified Google Sign-In for ${verifiedUser.email.ifBlank { verifiedUser.name }}")
            Result.success(verifiedUser)
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            if (e.code() in 500..599) {
                logger("Backend returned HTTP ${e.code()}; falling back to token profile")
                Result.success(credential.toFallbackUser())
            } else {
                logger("Backend rejected Google ID token with HTTP ${e.code()}")
                Result.failure(e)
            }
        } catch (e: IOException) {
            logger("Backend unreachable (${e.javaClass.simpleName}); falling back to token profile")
            Result.success(credential.toFallbackUser())
        } catch (e: Exception) {
            logger("Unexpected auth backend error: ${e.javaClass.simpleName}")
            Result.failure(e)
        }
    }

    private fun GoogleCredentialPayload.toFallbackUser(): User = User(
        id = id,
        name = displayName ?: id,
        email = id,
        photoUrl = photoUrl
    )

    companion object {
        private const val TAG = "EcoQuizAuth"

        private suspend fun requestGoogleCredential(
            context: Context,
            serverClientId: String
        ): GoogleCredentialPayload {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(serverClientId)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val credentialManager = CredentialManager.create(context)
            val result = credentialManager.getCredential(context, request)
            val credential = GoogleIdTokenCredential.createFrom(result.credential.data)

            return GoogleCredentialPayload(
                idToken = credential.idToken,
                id = credential.id,
                displayName = credential.displayName,
                photoUrl = credential.profilePictureUri?.toString()
            )
        }
    }
}
