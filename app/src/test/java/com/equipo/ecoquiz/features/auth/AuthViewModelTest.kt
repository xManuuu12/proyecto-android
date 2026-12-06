package com.equipo.ecoquiz.features.auth

import com.equipo.ecoquiz.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun unusedRepository() = AuthRepository(
        api = object : AuthService {
            override suspend fun loginWithGoogle(request: GoogleAuthRequest): AuthResponse {
                throw UnsupportedOperationException("Not expected to be called")
            }
        },
        logger = {}
    )

    @Test
    fun `guest sign in trims name and preserves guest flow`() {
        val vm = AuthViewModel(unusedRepository())

        vm.signInAsGuest("  Manuel  ")
        assertEquals(User(id = "guest", name = "Manuel"), vm.state.value.user)
        assertFalse(vm.state.value.isLoading)
        assertNull(vm.state.value.error)
        assertNull(vm.state.value.errorResId)

        vm.signOut()
        assertNull(vm.state.value.user)
    }

    @Test
    fun `guest sign in ignores blank input`() {
        val vm = AuthViewModel(unusedRepository())

        vm.signInAsGuest("   ")
        assertNull(vm.state.value.user)
    }

    @Test
    fun `google sign in cancellation clears loading without setting error`() = runTest {
        val vm = AuthViewModel(unusedRepository())

        vm.launchGoogleSignIn { Result.failure(GoogleSignInCancelledException()) }
        advanceUntilIdle()

        assertNull(vm.state.value.user)
        assertFalse(vm.state.value.isLoading)
        assertNull(vm.state.value.error)
        assertNull(vm.state.value.errorResId)
    }

    @Test
    fun `google sign in no credential maps to localized no credential resource`() = runTest {
        val vm = AuthViewModel(unusedRepository())

        vm.launchGoogleSignIn { Result.failure(GoogleNoCredentialException()) }
        advanceUntilIdle()

        assertNull(vm.state.value.user)
        assertFalse(vm.state.value.isLoading)
        assertNull(vm.state.value.error)
        assertEquals(R.string.auth_google_no_credential, vm.state.value.errorResId)
    }

    @Test
    fun `google sign in generic failure without message uses localized error resource`() = runTest {
        val vm = AuthViewModel(unusedRepository())

        vm.launchGoogleSignIn { Result.failure(RuntimeException()) }
        advanceUntilIdle()

        assertNull(vm.state.value.user)
        assertFalse(vm.state.value.isLoading)
        assertNull(vm.state.value.error)
        assertEquals(R.string.auth_google_error, vm.state.value.errorResId)
    }

    @Test
    fun `google sign in success populates authenticated user`() = runTest {
        val expected = User(
            id = "sub-1",
            name = "Manuel Rivera",
            email = "manuel@example.com",
            photoUrl = "https://example.com/pic.png"
        )
        val vm = AuthViewModel(unusedRepository())

        vm.launchGoogleSignIn { Result.success(expected) }
        advanceUntilIdle()

        assertEquals(expected, vm.state.value.user)
        assertFalse(vm.state.value.isLoading)
        assertNull(vm.state.value.error)
        assertNull(vm.state.value.errorResId)
    }

    @Test
    fun `repository fails fast when web client id is placeholder`() = runTest {
        val repo = AuthRepository(
            api = object : AuthService {
                override suspend fun loginWithGoogle(request: GoogleAuthRequest): AuthResponse {
                    throw UnsupportedOperationException("Should not call backend")
                }
            },
            webClientId = "TU_WEB_CLIENT_ID.apps.googleusercontent.com",
            logger = {}
        )

        val result = repo.signInWithGoogleCredential {
            throw UnsupportedOperationException("Should not invoke credential manager")
        }
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is GoogleSignInNotConfiguredException)
    }

    @Test
    fun `repository returns backend user when POST auth google succeeds`() = runTest {
        val backendUser = User(
            id = "google-sub",
            name = "Manuel Backend",
            email = "manuel@example.com"
        )
        val repo = AuthRepository(
            api = object : AuthService {
                override suspend fun loginWithGoogle(request: GoogleAuthRequest): AuthResponse {
                    assertEquals("valid-token", request.idToken)
                    return AuthResponse(backendUser)
                }
            },
            webClientId = "250809098311-i89c3qafhdfpkk67ffl5rb8o6qho559o.apps.googleusercontent.com",
            logger = {}
        )

        val result = repo.signInWithGoogleCredential { clientId ->
            assertEquals("250809098311-i89c3qafhdfpkk67ffl5rb8o6qho559o.apps.googleusercontent.com", clientId)
            GoogleCredentialPayload(
                idToken = "valid-token",
                id = "manuel@example.com",
                displayName = "Manuel Local",
                photoUrl = null
            )
        }
        assertTrue(result.isSuccess)
        assertEquals(backendUser, result.getOrNull())
    }

    @Test
    fun `repository propagates 401 backend rejection instead of silent fallback`() = runTest {
        val errorResponse = Response.error<AuthResponse>(
            401,
            """{"error":"Token de Google inválido"}""".toResponseBody("application/json".toMediaType())
        )
        val repo = AuthRepository(
            api = object : AuthService {
                override suspend fun loginWithGoogle(request: GoogleAuthRequest): AuthResponse {
                    throw HttpException(errorResponse)
                }
            },
            webClientId = "250809098311-i89c3qafhdfpkk67ffl5rb8o6qho559o.apps.googleusercontent.com",
            logger = {}
        )

        val result = repo.signInWithGoogleCredential {
            GoogleCredentialPayload(
                idToken = "bad-token",
                id = "manuel@example.com",
                displayName = "Manuel Local",
                photoUrl = null
            )
        }
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is HttpException)
    }

    @Test
    fun `repository falls back to token profile on network IOException`() = runTest {
        val repo = AuthRepository(
            api = object : AuthService {
                override suspend fun loginWithGoogle(request: GoogleAuthRequest): AuthResponse {
                    throw IOException("Render waking up")
                }
            },
            webClientId = "250809098311-i89c3qafhdfpkk67ffl5rb8o6qho559o.apps.googleusercontent.com",
            logger = {}
        )

        val result = repo.signInWithGoogleCredential {
            GoogleCredentialPayload(
                idToken = "valid-token",
                id = "manuel@example.com",
                displayName = "Manuel Local",
                photoUrl = "https://example.com/a.png"
            )
        }
        assertTrue(result.isSuccess)
        assertEquals(
            User(
                id = "manuel@example.com",
                name = "Manuel Local",
                email = "manuel@example.com",
                photoUrl = "https://example.com/a.png"
            ),
            result.getOrNull()
        )
    }

    @Test
    fun `google sign in not configured maps to localized not configured resource`() = runTest {
        val vm = AuthViewModel(unusedRepository())

        vm.launchGoogleSignIn { Result.failure(GoogleSignInNotConfiguredException()) }
        advanceUntilIdle()

        assertNull(vm.state.value.user)
        assertFalse(vm.state.value.isLoading)
        assertNull(vm.state.value.error)
        assertEquals(R.string.auth_google_not_configured, vm.state.value.errorResId)
    }

    @Test
    fun `repository falls back to token profile on 503 and never logs idToken`() = runTest {
        val logs = mutableListOf<String>()
        val secretToken = "eyJ.secret.token"
        val errorResponse = Response.error<AuthResponse>(
            503,
            """{"error":"Service Unavailable"}""".toResponseBody("application/json".toMediaType())
        )
        val repo = AuthRepository(
            api = object : AuthService {
                override suspend fun loginWithGoogle(request: GoogleAuthRequest): AuthResponse {
                    throw HttpException(errorResponse)
                }
            },
            webClientId = "250809098311-i89c3qafhdfpkk67ffl5rb8o6qho559o.apps.googleusercontent.com",
            logger = { logs.add(it) }
        )

        val result = repo.signInWithGoogleCredential {
            GoogleCredentialPayload(
                idToken = secretToken,
                id = "manuel@example.com",
                displayName = "Manuel Local",
                photoUrl = null
            )
        }

        assertTrue(result.isSuccess)
        assertEquals("Manuel Local", result.getOrNull()?.name)
        assertFalse(logs.any { it.contains(secretToken) })
    }
}
