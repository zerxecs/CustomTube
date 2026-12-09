# CustomTube

CustomTube is an Android-first prototype for configurable video metadata filtering.

## Current prototype

- Native Android app built with Kotlin and Jetpack Compose.
- YouTube-inspired dark interface (independent branding; not affiliated with YouTube or Google).
- Local demonstration feed so the filtering engine can be tested without API credentials.
- Editable blocked-keyword list.
- Toggle filtering for titles, channel names, and descriptions.
- Search, Home, Shorts-style demo feed, Subscriptions demo, and settings screens.
- Restriction count and explanation for blocked demo items.
- GitHub Actions builds a debug APK on every push and on manual dispatch.

## Important limitations

This first build does **not** connect to YouTube, sign into Google, play YouTube videos, retrieve recommendations, or filter the official YouTube app. Video cards are demonstration data. YouTube integration must be designed separately around the current YouTube API and player policies; this project does not extract streams or bypass the official player.

## Build locally

Requires JDK 17, Android SDK Platform 35, and Gradle 8.9.

```bash
gradle assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`

## GitHub Actions

Open the repository's **Actions** tab, select **Build Android APK**, and choose **Run workflow**. After a successful run, download the `customtube-debug-apk` artifact from the run summary. The APK is unsigned and intended for local testing only.

## Package

`com.customtube.android`


## Version 0.2.0 owner controls

- Restriction controls have been removed from ordinary settings.
- Open **You** → **Terms & policies** and tap the small CustomTube version label seven times to open the owner PIN prompt.
- First access creates a 4–12 digit owner PIN. Later access requires that PIN.
- The PIN is stored as a salted PBKDF2-HMAC-SHA256 hash; the PIN itself is not stored.
- Lock the room with the lock icon when finished.

This is a casual-access barrier, not a guarantee against a rooted device, app-data extraction, or someone who knows the PIN.

The feed still uses local sample content. Live YouTube metadata and compliant playback are not implemented in this version.
