# CustomTube

CustomTube is an independent Android video browsing app with locally enforced metadata filters. It is not affiliated with YouTube or Google.

## Phone app version 0.10.1 — native playback

- YouTube Data API v3 supplies public video metadata, thumbnails, search results, and comments.
- NewPipe Extractor resolves playable media streams from supported public video URLs.
- AndroidX Media3 / ExoPlayer handles native in-app video playback and player controls.
- The home feed, search, categories, comments view, and owner control room remain part of the existing app.
- Legacy keyword filters and Smart Topics (Phone, AI, and Politics by Philippines/Global region) remain local and unchanged.
- Filtering is still metadata-only: title, channel name, and description.

## Connect YouTube metadata

1. Create or select a project in [Google Cloud Console](https://console.cloud.google.com/).
2. Enable **YouTube Data API v3**.
3. Create an API key under **APIs & Services → Credentials**.
4. Restrict the key to the Android app package `com.customtube.android` for phone, or `com.customtube.android.tv` for Android TV. Restrict each key to the matching app signing certificate (SHA-1). Restrict API access to YouTube Data API v3.
5. Open CustomTube → **You** → tap the version label seven times → unlock the **Owner Control Room** → **YouTube connection**, paste the key, and tap **Connect YouTube**.

The API key is saved locally in app preferences and is not sent to a CustomTube server. An Android API key is extractable from an installed app, so it must be restricted in Google Cloud. Search requests consume YouTube Data API quota.

## Android TV app

The repository also builds a separate **CustomTube TV** app from the `:tv` module. It has a remote-first 10-foot interface, landscape playback, D-pad focus navigation, its own package ID (`com.customtube.android.tv`), and its own local preferences/PIN/API key. It does not share settings or data with the phone app. Download the `customtube-tv-debug-apk` artifact from GitHub Actions to install it on an Android TV device.

Both apps support locally saved Light and Dark appearance settings. The YouTube API key is only editable inside each app's private Owner Control Room.\n\n## Native playback notes

- The YouTube Data API returns video metadata and IDs, not direct media URLs. NewPipe Extractor resolves supported public video streams; Media3 plays the resulting stream.
- Stream availability is not guaranteed. YouTube changes its delivery systems, and some videos may fail to resolve or play due to age restrictions, regional restrictions, sign-in requirements, anti-bot checks, unavailable formats, or upstream changes.
- This app does not implement Google account sign-in, personalized recommendations, subscriptions, likes, uploads, or watch-history sync.
- The Shorts tab remains a vertical presentation of available feed items; it does not guarantee Shorts-only results.
- Filters apply to the CustomTube feed and search metadata only. They do not inspect video frames, audio, captions, transcripts, or content inside the official YouTube app.
- Use of YouTube-related services and extracted streams may be subject to third-party terms and policies. Review applicable terms before distributing or using the app.

## Licensing

CustomTube is distributed under **GNU General Public License version 3 only (GPL-3.0-only)**. See [LICENSE](LICENSE).

CustomTube includes NewPipe Extractor v0.27.1, also licensed under GPL-3.0-or-later. See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for attribution and dependency details. Media3 and AndroidX dependencies retain their respective upstream licenses.

## Build locally

Requires JDK 17, Android SDK Platform 35, and Gradle 8.9.

```bash
gradle :app:testDebugUnitTest :app:assembleDebug :tv:testDebugUnitTest :tv:assembleDebug
```

Phone APK: `app/build/outputs/apk/debug/app-debug.apk`

TV APK: `tv/build/outputs/apk/debug/tv-debug.apk`

## GitHub Actions

Open the repository's **Actions** tab and download `customtube-debug-apk` (phone) or `customtube-tv-debug-apk` (Android TV) after a successful run. The APK is unsigned and intended for local testing.

## Packages

- Phone: `com.customtube.android`
- Android TV: `com.customtube.android.tv`

## Owner control room

- Phone: open **You** → **Terms & policies** and tap the CustomTube version label seven times. YouTube API key settings are inside the unlocked room.
- TV: open **You** → tap the version label seven times. The TV app has its own PIN and API key settings.
- First access creates a 4–12 digit PIN. Later access requires that PIN.
- The PIN is stored as a salted PBKDF2-HMAC-SHA256 hash.
- This is a casual-access barrier, not protection against a rooted device or app-data extraction.
