package com.pickup.mobile.data.repository

import com.pickup.mobile.data.local.SessionStore
import com.pickup.mobile.data.local.StoredSession
import com.pickup.mobile.data.local.dao.GameDao
import com.pickup.mobile.data.local.dao.MyGamesDao
import com.pickup.mobile.data.local.dao.UserDao
import com.pickup.mobile.data.mapper.toDomain
import com.pickup.mobile.data.mapper.toEntity
import com.pickup.mobile.data.remote.PickUpApi
import com.pickup.mobile.data.remote.apiCall
import com.pickup.mobile.data.remote.dto.LoginRequestDto
import com.pickup.mobile.data.remote.dto.RegisterRequestDto
import com.pickup.mobile.data.remote.dto.TokenDto
import com.pickup.mobile.domain.model.Outcome
import com.pickup.mobile.domain.model.Session
import com.pickup.mobile.domain.model.SkillLevel
import com.pickup.mobile.domain.model.User
import com.pickup.mobile.domain.model.map
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

class AuthRepository(
    private val api: PickUpApi,
    private val sessionStore: SessionStore,
    private val userDao: UserDao,
    private val gameDao: GameDao,
    private val myGamesDao: MyGamesDao,
) {
    /** Null for a guest. Restored from the device on app start. */
    val session: Flow<Session?> = sessionStore.session
        .map { stored -> stored?.let { Session(userId = it.userId, fullName = it.fullName) } }
        .distinctUntilChanged()

    private val _sessionExpired = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** Emits when the server rejected the saved token and the user was signed out. */
    val sessionExpired: SharedFlow<Unit> = _sessionExpired.asSharedFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val profile: Flow<User?> = session
        .map { it?.userId }
        .distinctUntilChanged()
        .flatMapLatest { userId ->
            if (userId == null) flowOf(null) else userDao.observe(userId).map { it?.toDomain() }
        }

    suspend fun signIn(email: String, password: String): Outcome<Unit> =
        apiCall { api.login(LoginRequestDto(email = email.trim(), password = password)) }
            .map { startSession(it) }

    suspend fun signUp(fullName: String, email: String, password: String, skillLevel: SkillLevel): Outcome<Unit> =
        apiCall {
            api.register(
                RegisterRequestDto(
                    email = email.trim(),
                    fullName = fullName.trim(),
                    password = password,
                    skillLevel = skillLevel.apiValue,
                ),
            )
        }.map { startSession(it) }

    /** Loads the profile from GET /auth/me into the local database. */
    suspend fun refreshProfile(): Outcome<Unit> = apiCall { api.me() }.map { user ->
        userDao.upsert(user.toEntity())
        sessionStore.updateName(user.fullName)
    }

    /**
     * Revokes the token on the server, then forgets it on the device. If the server cannot be reached,
     * the device is signed out anyway: the user asked to sign out, and the token expires on its own.
     */
    suspend fun signOut() {
        val token = sessionStore.currentToken() ?: return
        apiCall { api.logout() }
        if (sessionStore.clearIfToken(token)) {
            clearUserData()
        }
    }

    /** Called by the HTTP layer when the server answered 401 to a request made with [token]. */
    suspend fun onUnauthorized(token: String) {
        if (sessionStore.clearIfToken(token)) {
            clearUserData()
            _sessionExpired.emit(Unit)
        }
    }

    private suspend fun startSession(token: TokenDto) {
        clearUserData()
        sessionStore.save(StoredSession(token.accessToken, token.user.id, token.user.fullName))
        userDao.upsert(token.user.toEntity())
    }

    /** Data that belongs to the signed-in user. */
    private suspend fun clearUserData() {
        userDao.clear()
        myGamesDao.clear()
        gameDao.clearViewerFlags()
    }
}
