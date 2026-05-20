# Music++ VERY SIGMA - Beta v1.1

A modern, simple, and elegant music player built with Jetpack Compose.

## New in Beta 1.1
- **Persistent Library**: Songs are now cached locally. No need to scan every time you open the app.
- **Smart Playlists**: Automatic categorization of music based on mood (Fun, Sad, Chill, Workout) and Recently Added.
- **Advanced Audio Management**: 
    - Automatically pauses when you receive a call or open apps like Instagram.
    - Smart Resume: Remembers if it was playing before the interruption.
- **Media Controls Fix**: Fully integrated with Android system media controls (Quick Settings and Notification shade) using `MediaSessionCompat`.
- **UI Refinement**: Merged Widgets and Settings into a unified, cleaner navigation flow.
- **Shuffle All**: One-tap shuffle functionality for all song lists.

## Features
- Audio and Video playback support.
- Custom Equalizer and Bass Boost.
- Sleep Timer with fade-out support.
- User account system (local) for Favorites and Playlists.
- Folder, Artist, and Album views.
- Song identification (Shazam style - experimental).
- Lyrics fetching (via Lyrics.ovh API).

## Technical Details
- **UI**: Jetpack Compose (Material 3)
- **Service**: Foreground Service with `MediaSessionCompat`
- **Architecture**: MVVM with `AndroidViewModel`
- **Persistence**: SharedPreferences with JSON serialization
- **Language**: Kotlin
