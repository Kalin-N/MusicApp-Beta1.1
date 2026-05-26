# Music++ - Version 1.6

A powerful, cross-platform music player built with Jetpack Compose Multiplatform.

## What's New in v1.6
- **Windows Desktop Application**: Now fully operational! Experience Music++ on your PC with a native Windows build.
- **Cross-Platform Foundation**: Shifted to a Multiplatform architecture (`commonMain`, `androidMain`, `desktopMain`) for better code sharing and future expansions.
- **Improved Firebase Integration**: Added robust initialization logic for Firebase with fallback options for multi-platform compatibility.
- **YouTube Extraction**: Integrated extraction capabilities to access and play content directly.
- **Enhanced UI Utils**: Platform-specific UI optimizations for a seamless experience on both Android and Windows.
- **Modern Tech Stack**: Updated to use Ktor 3.0, Kotlin 2.1+, and latest Jetpack Compose versions.

## Key Features
- **Cross-Platform**: Run on Android and Windows from a single codebase.
- **Persistent Library**: Local caching for quick access.
- **Smart Playlists**: Automatically categorizes music by mood and recent activity.
- **Advanced Audio Management**: Intelligent pause/resume for calls and other apps.
- **System Media Controls**: Full integration with Android and Windows media sessions.
- **Sleep Timer**: Features a smooth fade-out.
- **Lyrics & Identification**: Fetch lyrics and identify songs (experimental).

## Technical Details
- **UI**: Jetpack Compose Multiplatform (Material 3)
- **Networking**: Ktor Client
- **Persistence**: Multiplatform Settings
- **Audio**: ExoPlayer (Android) / JLayer (Desktop)
- **Language**: Kotlin
- **Architecture**: MVVM with Lifecycle ViewModels

---
*Developed with Sigma energy.*
