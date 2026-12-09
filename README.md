# CustomTube

CustomTube is an Android video browser prototype with local metadata restrictions.

## Version 0.3.0 — live YouTube browsing

- Live popular-video feed for the Philippines using YouTube Data API v3.
- Live video search using YouTube Data API v3.
- Real YouTube thumbnails, titles, channel names, descriptions, view counts and durations.
- Playback through YouTube's official embedded player (no stream extraction or playback circumvention).
- Local keyword/phrase filtering is applied to live video title, channel and description metadata before items appear.
- Owner restriction controls remain behind the seven-tap Terms & policies entry and PIN gate.
- Demo feed remains available until an API key is configured.

## Connect YouTube

1. Create or select a project in [Google Cloud Console](https://console.cloud.google.com/).
2. Enable **YouTube Data API v3** for the project.
3. Create an API key under **APIs & Services → Credentials**.
4. Restrict the key to the Android app package `com.customtube.android` and the signing certificate SHA-1 for the build you install. Also restrict API access to YouTube Data API v3.
5. Open CustomTube → **You** → **YouTube connection**, paste the key, and tap **Connect YouTube**.
6. Return to Home. Popular videos should load; use Search for live search results.

The API key is saved in the app's local preferences and is not sent to a CustomTube server. An Android app API key is still extractable from a device, so it must be restricted in Google Cloud; it is not a secret credential. Search requests consume YouTube Data API quota (the Search endpoint is more expensive than the popular-video request).

## Current limitations

- Google account sign-in and personalized subscriptions are not implemented. The Subscriptions tab currently explains this.
- The Shorts tab is a vertical presentation of the available feed; it does not yet request or guarantee Shorts-only results.
- No personalized recommendations, comments, likes, uploads, history sync, or account actions.
- Some videos disallow embedding, are age/region restricted, or require YouTube sign-in; those may not play in the embedded player.
- YouTube Data API quota and Google/YouTube API policies apply.
- Filtering only applies to metadata returned by the API. It cannot inspect video frames, spoken words, captions, or content inside the official YouTube app.
- CustomTube is an independent app and is not affiliated with YouTube or Google.

## Build locally

Requires JDK 17, Android SDK Platform 35, and Gradle 8.9.

```bash
gradle assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`

## GitHub Actions

Open the repository's **Actions** tab, select **Build Android APK**, and download the `customtube-debug-apk` artifact after a successful run. The APK is unsigned and intended for local testing.

## Package

`com.customtube.android`

## Owner control room

- Open **You** → **Terms & policies** and tap the small CustomTube version label seven times.
- First access creates a 4–12 digit PIN. Later access requires that PIN.
- The PIN is stored as a salted PBKDF2-HMAC-SHA256 hash.
- This is a casual-access barrier, not protection against a rooted device or app-data extraction.
