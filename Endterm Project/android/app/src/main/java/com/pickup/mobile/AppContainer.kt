package com.pickup.mobile

import android.content.Context
import com.pickup.mobile.data.local.PickUpDatabase
import com.pickup.mobile.data.local.SessionStore
import com.pickup.mobile.data.network.ConnectivityObserver
import com.pickup.mobile.data.remote.AuthInterceptor
import com.pickup.mobile.data.remote.PickUpApi
import com.pickup.mobile.data.repository.AuthRepository
import com.pickup.mobile.data.repository.DraftRepository
import com.pickup.mobile.data.repository.GameRepository
import com.pickup.mobile.data.repository.VenueRepository
import com.pickup.mobile.notification.AppNotifier
import com.pickup.mobile.work.PublishScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    private val sessionStore = SessionStore(appContext)

    private val database = PickUpDatabase.build(appContext)

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(
            AuthInterceptor(sessionStore) { token ->
                appScope.launch { authRepository.onUnauthorized(token) }
            },
        )
        .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .build()

    private val api: PickUpApi = Retrofit.Builder()
        .baseUrl(BuildConfig.API_BASE_URL.let { if (it.endsWith("/")) it else "$it/" })
        .client(okHttpClient)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(PickUpApi::class.java)

    val notifier = AppNotifier(appContext)

    val isOnline: StateFlow<Boolean> = ConnectivityObserver(appContext).isOnline
        .stateIn(appScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), true)

    val authRepository: AuthRepository by lazy {
        AuthRepository(api, sessionStore, database.userDao(), database.gameDao(), database.myGamesDao())
    }

    val gameRepository: GameRepository by lazy {
        GameRepository(api, database.gameDao(), database.myGamesDao(), sessionStore)
    }

    val venueRepository: VenueRepository by lazy {
        VenueRepository(api, database.venueDao(), database.gameDao())
    }

    val draftRepository: DraftRepository by lazy {
        DraftRepository(
            api = api,
            draftDao = database.draftDao(),
            gameDao = database.gameDao(),
            myGamesDao = database.myGamesDao(),
            sessionStore = sessionStore,
            scheduler = PublishScheduler(appContext),
        )
    }

    private companion object {
        const val TIMEOUT_SECONDS = 20L
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
