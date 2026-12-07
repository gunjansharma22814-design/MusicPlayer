Music Player (Android)

A local music player for Android that plays songs from device storage, keeps playing in the background, and records play history (last played date/time and play count) in a Room database.

Built with Kotlin, Jetpack Compose, Media3 (ExoPlayer + MediaSession) and Room, following an MVVM architecture.

<!-- Add screenshots to /docs and update the paths below -->
Songs	History	Notification
Songs	History	Notification
Features
Lists audio files from device storage using MediaStore
Play / Pause
Play Next / Previous
Background playback with a media notification, lock-screen controls and headset/Bluetooth button support
Seek bar and "now playing" bar
Play history stored in Room: song, last played date & time, number of plays
History screen that updates live
Handles permission denial, empty library, unreadable files and rotation
Tech stack
Area	Library / Approach
Language	Kotlin
UI	Jetpack Compose (Material 3)
Playback	Media3 ExoPlayer, MediaSessionService, MediaController
Persistence	Room (Entity, DAO, Flow)
Async	Kotlin Coroutines and Flow
Architecture	MVVM with a repository layer
Min SDK	26
Architecture
Compose UI ──► MainViewModel ──► MediaController ──► PlaybackService
     │               │                                  (ExoPlayer + MediaSession)
     │               │                                        │
     │               ├──► SongRepository ──► MediaStore       │
     │               │                                        ▼
     │               └──────────── Flow ◄────────────── Room (play_history)
     └── Permission handling

Key decisions:

The service owns the player. Playback survives the UI being closed or rotated.
The UI never touches ExoPlayer directly. It talks to a MediaController, which keeps the UI decoupled and makes notification and lock-screen controls work.
History is recorded in the service, in Player.Listener.onMediaItemTransition, so it covers taps, Next/Previous and auto-advance, even when the UI is gone.
Project structure
app/src/main/java/com/example/musicplayer/
├── PlaybackService.kt        # MediaSessionService: ExoPlayer, MediaSession, history recording
├── data/
│   ├── Db.kt                 # PlayHistory entity, HistoryDao, HistoryDb
│   └── SongRepository.kt     # MediaStore query, Song model
└── ui/
    ├── MainActivity.kt       # Compose screens and permission handling
    └── MainViewModel.kt      # MediaController connection, UI state
Play history

Table play_history (one row per song):

Column	Type	Description
songId (PK)	Long	MediaStore ID
title	String	Song title
artist	String?	Artist
uri	String	Content URI
lastPlayedAt	Long	Epoch millis, formatted in the UI
playCount	Int	Number of plays

HistoryDao.record() runs in a single @Transaction: it increments the count and updates the timestamp if the row exists, otherwise inserts a new row with count 1.

Definition of a "play": a track counts as played when it becomes the current item (tap, Next/Previous, or auto-advance). Replaying the same song increments the count again.

Permissions
Permission	Why
READ_MEDIA_AUDIO (API 33+)	Read audio files
READ_EXTERNAL_STORAGE (API ≤ 32)	Read audio files on older Android
POST_NOTIFICATIONS (API 33+)	Show the playback notification. Playback still works if denied
FOREGROUND_SERVICE and FOREGROUND_SERVICE_MEDIA_PLAYBACK	Keep playing in the background
Getting started

Requirements: Android Studio (latest stable), JDK 17, an emulator or device running Android 8.0 (API 26) or higher with some audio files on it.

bash
git clone <your-repo-url>
cd MusicPlayer
Open the project in Android Studio and let Gradle sync.
Add audio files to the device. On an emulator, drag .mp3 files onto it, or push them with adb push song.mp3 /sdcard/Music/.
Run the app configuration.
Grant the audio and notification permissions when prompted.

If the song list is empty on an emulator, open the Files app once or restart the emulator so MediaStore indexes the files.

Testing
bash
./gradlew test                    # unit tests (ViewModel, logic)
./gradlew connectedAndroidTest    # instrumented tests (Room DAO)

Manual test checklist:

[ ] Play, pause, next and previous work
[ ] Music continues after pressing Home and after locking the screen
[ ] Music continues after swiping the app from recents
[ ] Notification and lock-screen controls work
[ ] Unplugging headphones pauses playback
[ ] History shows correct counts and timestamps, including after auto-advance
[ ] Denying permissions does not crash the app
[ ] Rotating the screen does not restart the song
Assumptions
"Internal storage" means audio available on the device through MediaStore (not network or SD-card-only sources).
A "play" is counted when a track becomes the current item.
At the end of the queue, playback follows the configured repeat mode (documented in the code).
Known limitations
No playlists, shuffle persistence or album art caching yet
History does not de-duplicate files that were moved or re-indexed (a new MediaStore ID creates a new row)
Tested on a limited set of devices and Android versions
Possible improvements
Shuffle and repeat controls in the UI
Album art and a richer player screen
Dependency injection with Hilt
Search and sorting
Clear history option and history export
References
Media3 background playback
Media3 MediaSession
Foreground service types
Room
Runtime permissions
Querying media (MediaStore)
Compose state and lifecycle
License

Add a license of your choice (for example MIT) in a LICENSE file.
