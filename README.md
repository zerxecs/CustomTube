# CustomTube

CustomTube is an independent Android video browsing app with locally enforced metadata filters. It is not affiliated with YouTube or Google.

## Version 0.10.0 — native playback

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
4. Restrict the key to the Android app package `com.customtube.android` and the signing certificate SHA-1 used by your build. Restrict API access to YouTube Data API v3.
5. Open CustomTube → **You** → **YouTube connection**, paste the key, and tap **Connect YouTube**.

The API key is saved locally in app preferences and is not sent to a CustomTube server. An Android API key is extractable from an installed app, so it must be restricted in Google Cloud. Search requests consume YouTube Data API quota.

## Native playback notes

- The YouTube Data API returns video metadata and IDs, not direct media URLs. NewPipe Extractor resolves supported public video streams; Media3 plays the resulting stream.
- Stream availability is not guaranteed. YouTube changes its delivery systems, and some videos may fail to resolve or play due to age restrictions, regional restrictions, sign-in requirements, anti-bot checks, unavailable formats, or upstream changes.
- This app does not implement Google account sign-in, personalized recommendations, subscriptions, likes, uploads, or watch-history sync.
- The Shorts tab remains a vertical presentation of available feed items; it does not guarantee Shorts-only results.
- Filters apply to the CustomTube feed and search metadata only. They do not inspect video frames, audio, captions, transcripts, or content inside the official YouTube app.
- Use of YouTube-related services and extracted streams may be subject to third-party terms and policies. Review applicable terms before distributing or using the app.

## Licensing

CustomTube is distributed under **GNU General Public License v3.0 or later (GPL-3.0-or-later)**. See [LICENSE](LICENSE).

CustomTube includes NewPipe Extractor v0.27.1, also licensed under GPL-3.0-or-later. See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for attribution and dependency details. Media3 and AndroidX dependencies retain their respective upstream licenses.

## Build locally

Requires JDK 17, Android SDK Platform 35, and Gradle 8.9.

```bash
gradle testDebugUnitTest assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`

## GitHub Actions

Open the repository's **Actions** tab and download the `customtube-debug-apk` artifact after a successful run. The APK is unsigned and intended for local testing.

## Package

`com.customtube.android`

## Owner control room

- Open **You** → **Terms & policies** and tap the CustomTube version label seven times.
- First access creates a 4–12 digit PIN. Later access requires that PIN.
- The PIN is stored as a salted PBKDF2-HMAC-SHA256 hash.
- This is a casual-access barrier, not protection against a rooted device or app-data extraction.
