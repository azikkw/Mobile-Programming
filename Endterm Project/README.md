# PickUp

**PickUp** is an Android app for people who play pickup football, basketball and volleyball.
Anyone can browse upcoming games and the venues where people play. A signed-in player takes a free
spot in a game with one tap. Someone who is short of players organizes a game, even without
a connection, and the app publishes it as soon as the phone is back online.

The repository contains both parts of the project:

| Folder | What it is |
|---|---|
| `android/` | The Android Studio project: Kotlin, Jetpack Compose, Material 3 |
| `backend/` | The app's own REST API: Python, FastAPI, PostgreSQL, JWT ([setup](#1-start-the-backend)) |
| `docker-compose.yml`, `.env.example` | Start the backend and its database with one command |

## Contents

* [Features](#features)
* [Guests and signed-in users](#guests-and-signed-in-users)
* [Screenshots](#screenshots)
* [Offline work, network, notifications and background tasks](#offline-work-network-notifications-and-background-tasks)
* [Technologies](#technologies)
* [Architecture](#architecture)
* [Installation and configuration](#installation-and-configuration)
* [How the requirements are covered](#how-the-requirements-are-covered)

## Features

1. **Browse upcoming games.** Search by title, venue or district and filter by sport. Each card shows
   the sport, time, venue, price, free spots and level. Pull down to refresh.
2. **Game details.** Shows the time, duration, venue, organizer, number of players, price and description,
   plus whether you can still join.
3. **Join and leave games.** You can join only an open game that has free spots and has not started. Leaving asks for confirmation.
   The server's rules are shown as messages, for example "No spots left in this game".
4. **Venues.** A searchable list of places to play. Each venue page lists its upcoming games.
5. **Add a venue.** A form for name, address, district, surface and description, with validation.
6. **Organize a game, also offline.** A game is created as a **draft** that is saved on the phone.
   The draft form has sport, level, date and time pickers, a venue picker, duration, players, price and
   description. **Publish** hands the draft to a background job: it is sent when the device is online,
   and a notification reports the result.
7. **Drafts list.** Edit or delete your drafts and see their status: *Draft*, *Publishing…*, or *Not published* with the reason.
8. **Account.** Sign up, sign in, sign out. The session survives app restarts.
9. **Profile.** Your name, email, level, bio and member-since date, loaded from the server.
10. **My games.** Upcoming games you **joined** and games you **organized**, in two tabs.

## Guests and signed-in users

Users create their own accounts in the app. There is no demo user and no built-in account.

| What | Guest | Signed-in user |
|---|:---:|:---:|
| Browse and search games, filter by sport | ✓ | ✓ |
| Open a game, see free spots, price and organizer | ✓ | ✓ |
| Browse venues and their upcoming games | ✓ | ✓ |
| Sign up, sign in | ✓ | – |
| Join a game / leave a game | – | ✓ |
| Organize a game (drafts, offline publishing) | – | ✓ |
| Add a venue | – | ✓ |
| Profile, My games, sign out | – | ✓ |

How the restricted functionality is protected:

* **In the app.** The *Organize*, *Profile*, *My games* and *Add venue* screens are wrapped in an auth gate.
  A guest sees "Sign in required" with a **Sign in** button instead of the screen.
  On a game, a guest sees **Sign in to join** instead of **Join**.
  After signing in, the user returns to the screen they came from.
* **On the server.** These endpoints require a valid JWT and answer `401` without one.
  The server also enforces ownership, for example only the player can leave the game.
* **Expired or revoked session.** If the server answers `401` to a request that carried the saved
  token, the app removes the token and the user's cached data. The user becomes a guest and sees
  "Your session has expired. Please sign in again." This happens when the token expires or after a
  logout on another device.
* **Sign-out** calls `POST /api/auth/logout`, which revokes the token on the server. The app then removes it from the phone.

## Screenshots

| Screen | File |
|---|---|
| Games: list, search and sport filter | ![Games](screens/games.png) |
| Game details: guest ("Sign in to join") | ![Game, guest](screens/game-guest.png) |
| Game details: signed in (Join / Leave) | ![Game, user](screens/game-user.png) |
| Venues | ![Venues](screens/venues.png) |
| Venue details with upcoming games | ![Venue](screens/venue.png) |
| Add a venue | ![Add venue](screens/add-venue.png) |
| Sign in | ![Sign in](screens/sign-in.png) |
| Sign up (with validation errors) | ![Sign up](screens/sign-up.png) |
| Organize: drafts list with statuses | ![Drafts](screens/drafts.png) |
| New game form (draft editor) | ![Draft editor](screens/draft-editor.png) |
| Profile | ![Profile](screens/profile.png) |
| My games (Joined / Organized) | ![My games](screens/my-games.png) |
| "Sign in required" (guest on a protected tab) | ![Sign in required](screens/sign-in-required.png) |
| Offline banner with cached data | ![Offline](screens/offline.png) |

## Offline work, network, notifications and background tasks

### Local cache (Room)

Everything the app receives from the server is saved in a Room database. Screens never show
network results directly. They observe the database through `Flow`, so every change, from the
server or from the user, reaches the UI automatically.

| Table | Contents |
|---|---|
| `games` | Games from the lists and detail pages, with venue and organizer info copied in |
| `venues` | Venues |
| `my_games` | Which cached games are the user's (`player` or `organizer`). Foreign key to `games` with `ON DELETE CASCADE` |
| `profile` | The signed-in user's profile from `GET /api/auth/me` |
| `game_drafts` | Games being organized, stored per user; added in database version 2 |

* **Relationships:** a venue has many games (`VenueWithGames` with `@Relation`, used by the venue screen).
  A user's game is a row in `my_games` that points to `games` (an `INNER JOIN` query).
* **Refresh when a screen opens and on demand.** Every list asks the server again when the screen opens
  and when a filter changes, and also on pull-to-refresh and with the **Retry** button.
  A fresh list replaces the cached one for the same filter, so games that were cancelled or deleted on the server disappear.
* **Offline access.** Without a connection, every screen shows what was loaded before, with an
  *"You are offline. Showing saved data"* banner. If nothing was cached yet, the screen shows an error with **Try again**.
* **Survives restarts.** The cache and drafts are stored in Room, and the session (token, user id, name) in DataStore.
* **Migrations.** The database is at version 2. `MIGRATION_1_2` creates the `game_drafts` table and keeps the cached data.
  There is no destructive fallback, so a missing migration fails loudly instead of deleting drafts.
  Room exports the schema of each version to `android/app/schemas/` during the build; commit these files.

### Offline feature: organize a game without a connection

1. **Organize → New game.** Fill in the form. Sport, level, date, time, venue (from cached venues), duration,
   players, price and description all work offline.
2. **Save draft** keeps it on the phone (only a title is required). **Publish** checks every field with the same limits as the backend.
   For example, the start time must be in the future and the number of players must be 2–30.
3. Publishing sets the draft to *Publishing…* and enqueues a WorkManager job.
4. When the device is online, the job sends `POST /api/games`. On success, the draft is removed,
   the game appears in the games list and in *My games → Organized*, and a notification says "Game published".

### Network (Retrofit + Coroutines)

* All API calls are `suspend` functions of one Retrofit interface (`PickUpApi`) with kotlinx.serialization.
* `apiCall { }` converts every outcome into `Outcome.Success` or `Outcome.Failure(AppError)`:
  no connection or timeout → `Network`; `401` → `Unauthorized`; `422` → `Validation` with a message per field;
  anything else → `Server` with the server's `detail` text.
  Form screens show field errors under the inputs and other errors above the button. Lists show them in a banner with **Retry**.
* An OkHttp interceptor adds `Authorization: Bearer <token>` and detects revoked or expired tokens.
* **Retries:** the user retries with **Retry** or pull-to-refresh, and lists refresh again when the connection returns.
  The publishing job retries on its own with exponential backoff (see below).
* **No unnecessary requests:**
  * search waits for a 400 ms pause in typing;
  * nothing is sent while offline;
  * ViewModels keep their data on rotation, so rotating the screen does not reload anything;
  * the venue screen loads the venue and its games in parallel.

### Background work (WorkManager)

`PublishDraftWorker` is a `CoroutineWorker` that publishes one draft.

* **Constraint:** `NetworkType.CONNECTED`. The job waits for a connection, and it survives app restarts and reboots.
* **One job per draft:** a unique work name, so the same draft is never sent twice in parallel.
  Editing or deleting a draft cancels its job.
* **Failure handling:**
  * **Temporary errors** (no connection, `5xx`): `Result.retry()` with exponential backoff starting at 30 s.
    After 5 attempts the draft is marked *Not published* with the reason.
  * **Errors the user must fix** (`4xx`, for example the start time has passed or the venue was deleted):
    the job stops (`Result.failure()`), and the draft shows the server's message so the user can fix it and publish again.

### Notifications

* The notifications are about real events: a game was published, or it could not be published and why.
  Tapping a notification opens the app.
* A notification channel, *Game publishing*, is created when the app starts.
* On Android 13+ the app asks for `POST_NOTIFICATIONS` the first time the user taps **Publish**,
  when a notification is about to become relevant. If the user refuses, publishing still works.
  The result is visible in the drafts list, and the app checks the permission before every notification.

## Technologies

| Area | Library | Version |
|---|---|---|
| Language | Kotlin | 2.0.21 |
| Build | Gradle / Android Gradle Plugin / KSP | 8.9 / 8.7.2 / 2.0.21-1.0.28 |
| SDK | compileSdk / targetSdk / minSdk | 35 / 35 / 26 (Android 8.0) |
| UI | Jetpack Compose (BOM), Material 3, material-icons-core | 2024.10.01 |
| Navigation | Navigation Compose with type-safe `@Serializable` routes | 2.8.4 |
| State | Lifecycle ViewModel, `StateFlow`, `collectAsStateWithLifecycle` | 2.8.7 |
| Network | Retrofit + kotlinx.serialization converter, OkHttp | 2.11.0, 4.12.0 |
| JSON | kotlinx.serialization | 1.7.3 |
| Database | Room (with KSP) | 2.6.1 |
| Session | DataStore Preferences | 1.1.1 |
| Background | WorkManager | 2.9.1 |
| Backend | Python 3.12, FastAPI, SQLAlchemy 2, PostgreSQL 16, JWT (PyJWT), bcrypt, Docker Compose | see `backend/requirements.txt` |

All library versions are written directly in `android/app/build.gradle.kts` and the plugin versions in `android/build.gradle.kts`.

## Architecture

MVVM with repositories. Dependencies are created by hand in one place, `AppContainer`, so the project has no DI framework.

```
UI (Compose screens)
  │  collectAsStateWithLifecycle()        events: onJoin(), onSearchChange(...)
  ▼
ViewModel ── StateFlow<UiState> ──────────────────────────────────────────────┐
  │  calls                                                                     │
  ▼                                                                            │
Repository ── Flow<List<Game>> from Room (single source of truth) ────────────┘
  │                       ▲
  │ Retrofit (suspend)    │ Room DAO (Flow / suspend)
  ▼                       │
PickUp REST API ──DTO──► mapper ──Entity──► Room ──Entity──► mapper ──Domain──► UI
```

* **Three model layers:** `data/remote/dto` (JSON), `data/local/entity` (tables) and `domain/model`
  (what the UI uses). Mappers in `data/mapper` convert between them, and the UI never sees a DTO or an entity.
* **ViewModels:**
  * each screen has its own ViewModel with one `StateFlow<…UiState>`;
  * state is built with `combine` from Room flows, refresh state, connectivity and the session;
  * UI events are plain function calls.
* **Configuration changes:**
  * ViewModels keep data and running requests across rotation;
  * form text, password visibility and open dialogs use `rememberSaveable`;
  * reusable Composables are stateless, and their state is hoisted to the caller.
* **Lifecycle-aware collection:** `collectAsStateWithLifecycle` stops collecting when the screen is in the background.
  Shared flows use `WhileSubscribed(5 s)`, so a rotation does not restart them.
* **No duplicated logic:**
  * `RefreshTracker` runs all "load into cache" requests;
  * `RefreshableContent` draws the loading, empty, error and content states of every list;
  * `FormUiState` holds the state of every form;
  * `Validators` contains every client-side rule.

```
android/app/src/main/java/com/pickup/mobile/
├── PickUpApp.kt, MainActivity.kt, AppContainer.kt
├── domain/        model (Game, Venue, User, GameDraft, enums, Outcome/AppError), validation
├── data/
│   ├── remote/    PickUpApi (Retrofit), DTOs, AuthInterceptor, apiCall (error mapping)
│   ├── local/     PickUpDatabase (+ MIGRATION_1_2), entities, DAOs, SessionStore (DataStore)
│   ├── mapper/    DTO → Entity → Domain
│   ├── network/   ConnectivityObserver
│   └── repository/ AuthRepository, GameRepository, VenueRepository, DraftRepository
├── work/          PublishDraftWorker, PublishScheduler (WorkManager)
├── notification/  AppNotifier (channel, permission check)
└── ui/
    ├── app/       PickUpRoot (bottom bar, snackbar), AppViewModel (session), shared UI state helpers
    ├── navigation/ routes, NavHost, auth gate
    ├── components/ reusable Composables: cards, form fields, chips, state views, banners, dialogs
    ├── theme/     Material 3 color scheme (light and dark)
    └── screens/   games, gamedetail, venues, venuedetail, addvenue, auth, profile, mygames, drafts, drafteditor
```

### API endpoints the app uses

| Method and path | Used for |
|---|---|
| `POST /api/auth/register`, `POST /api/auth/login` | Sign up, sign in (returns the JWT and the user) |
| `POST /api/auth/logout` | Sign out (revokes the token on the server) |
| `GET /api/auth/me` | Profile |
| `GET /api/games?sport&search&size` | Games list |
| `GET /api/games/{id}` | Game details |
| `POST /api/games` | Publishing a draft (background job) |
| `POST /api/games/{id}/participants`, `DELETE /api/games/{id}/participants/{userId}` | Join, leave |
| `GET /api/users/me/games?role=player\|organizer&when=upcoming` | My games |
| `GET /api/venues?search&size`, `GET /api/venues/{id}`, `GET /api/venues/{id}/games` | Venues, venue details |
| `POST /api/venues` | Add a venue |

The backend is the same API as the PickUp web project. Its other endpoints (comments, game management,
account settings) are documented in Swagger at `/docs`.

## Installation and configuration

Requirements:

* Docker with Docker Compose, for the backend;
* Android Studio with JDK 17 and Android SDK Platform 35 (Android Studio offers to install a missing platform);
* an emulator or a phone with Android 8.0 or newer.

### 1. Start the backend

```
cp .env.example .env
```

Edit `.env` and set your own `POSTGRES_PASSWORD` and `JWT_SECRET` (at least 32 characters).
`.env` is ignored by git, and no secrets are stored in the repository.

```
docker compose up --build
```

* The API is at `http://localhost:8000/api`, and Swagger is at `http://localhost:8000/docs`.
* `JWT_EXPIRE_MINUTES` (7 days in the example) sets how long a sign-in lasts.
* The database starts empty. Create an account in the app, add a venue, then organize games.

### 2. Point the app to the backend

The address is read from `android/local.properties`. Android Studio creates this file, and it is not committed.
Add this line:

```
pickup.apiBaseUrl=http://10.0.2.2:8000/api/
```

* **Emulator:** `10.0.2.2` is the computer that runs the emulator. This is also the default if the line is missing.
* **Phone on the same Wi-Fi:** use the computer's local address, for example `http://192.168.1.20:8000/api/`.
* The address must end with `/api/`. If you change `API_PORT` in `.env`, change the port here too.

Debug builds may use plain HTTP to reach a local backend. Release builds allow only HTTPS (see `res/xml/network_security_config.xml`).

### 3. Run the app

1. Open the `android/` folder in Android Studio and wait for the Gradle sync.
   The Gradle wrapper downloads Gradle 8.9.
2. Select an emulator or a device and press **Run**.

### Trying the offline feature

1. Sign in and open **Venues** once while online, so the venues are cached.
2. Turn on airplane mode. The lists still show the saved data with the offline banner.
3. **Organize → New game:** fill in the form and tap **Publish**. The draft shows *Publishing…*.
4. Turn airplane mode off. Within a few seconds the job publishes the game and the "Game published" notification appears.
   The game is then in **Games** and in **Profile → My games → Organized**.

## How the requirements are covered

| Requirement | Where |
|---|---|
| Kotlin + Jetpack Compose, Material 3, consistent UI, reusable Composables | One theme in `ui/theme`; shared Composables in `ui/components` (cards, fields, chips, state views, banners, dialogs) used by every screen |
| ≥ 3 functional screens, Navigation Compose, meaningful navigation | 11 screens, bottom navigation (Games, Venues, Organize, Profile), type-safe routes with arguments (`GameDetailRoute(gameId)`, …) |
| ≥ 3 meaningful features | Browse/search games, join/leave, venues, organize games offline, profile and My games |
| Loading, empty, success, error states; validation; feedback | `RefreshableContent` (loading / error + Try again / empty / content); field validation on the device and from the server; snackbars, banners, confirmation dialogs, button spinners |
| User input, events, interactive state; `remember`, `rememberSaveable`, state hoisting | Forms, chips, pickers, pull-to-refresh; `rememberSaveable` for form text, password visibility and dialogs; stateless components with hoisted state |
| Sign-up, sign-in, logout on own backend; session persists | `AuthRepository` + `backend/`; the token is kept in DataStore and restored on start; logout revokes the token on the server |
| Profile with remote user info | `ProfileScreen` ← `GET /api/auth/me` (cached in Room) |
| Guest and authenticated roles, protected functionality, auth errors | [Guests and signed-in users](#guests-and-signed-in-users): auth gate, server-side `401`, expired-session handling |
| Retrofit + Coroutines; loading, network errors, responses, retries | `PickUpApi`, `apiCall`, `AppError`; Retry and pull-to-refresh; WorkManager backoff |
| Room cache, refresh on visit and manually; entities, DAOs, relationships, UI-driven CRUD | 5 entities, 5 DAOs, `@Relation` and a foreign key; drafts are created, read, updated and deleted from the UI |
| Flow updates the UI automatically | DAOs return `Flow`; ViewModels `combine` them into `StateFlow` |
| Offline feature, offline access, preserved across restarts, sync, migrations | Offline drafts published by WorkManager; cached lists; Room + DataStore; stale-data cleanup on refresh; `MIGRATION_1_2` |
| Notifications from real events, permission and channels | `AppNotifier`: channel at startup, runtime permission on Android 13+, publish result |
| WorkManager with constraints and failure handling | `PublishDraftWorker` + `PublishScheduler`: network constraint, unique work, exponential backoff, attempt limit, rejected drafts marked with the reason |
| MVVM + Repository; ViewModel, StateFlow, lifecycle-aware collection; DTO / Entity / Domain | [Architecture](#architecture) |
| Correct behavior on configuration changes | ViewModels and `rememberSaveable`; no reload on rotation |
| No hardcoded demo data, no credentials, no demo users | Data comes only from the API; the backend address comes from `local.properties` and secrets from `.env`, and neither is committed; users register themselves |
