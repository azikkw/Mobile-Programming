package com.pickup.mobile.data.remote

import com.pickup.mobile.data.local.SessionStore
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Adds the saved token to every request. When the server answers 401 to a request that carried a token,
 * the token is no longer valid (expired, or revoked by a logout elsewhere): [onUnauthorized] ends the session.
 */
class AuthInterceptor(
    private val sessionStore: SessionStore,
    private val onUnauthorized: (token: String) -> Unit,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        // OkHttp calls interceptors on its own background threads; DataStore keeps the value in memory.
        val token = runBlocking { sessionStore.currentToken() }
        val request = if (token == null) {
            chain.request()
        } else {
            chain.request().newBuilder().header("Authorization", "Bearer $token").build()
        }

        val response = chain.proceed(request)
        if (response.code == 401 && token != null) {
            onUnauthorized(token)
        }
        return response
    }
}
