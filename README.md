# Nova Media

**Developed by Yousef Alouri**
Open Source. Built for Android.

Nova Media is an Android-first media library and player. It includes a real
TMDB metadata adapter (opt-in), a clearly identified offline sample catalog,
local library persistence, user-selected media playback, and a safe manifest
registry. Metadata discovery is separate from playback: TMDB does not provide
playable media in this app.

## What works today

- Home, Discover, Details, Search, Library, Sources, and Settings screens.
- Trending, popular, and top-rated TMDB catalogs, multi-search, title details,
  seasons, episodes, poster/backdrop URLs, and paged catalog loading.
- Clearly labeled demo movie and series catalog when TMDB is not configured.
- Persistent favorites, watched state, playback progress, recent searches,
  custom lists, source manifests, and offline metadata cache in Room.
- TMDB v4 Read Access Token encrypted using Android Keystore and stored locally.
- Media3 playback for a video selected through Android's document picker and
  for an explicitly entered HTTP(S) URL. HTTP is allowed only for explicitly
  user-entered playback URLs; metadata APIs and manifests require HTTPS. Stream
  URLs are encrypted locally and never sent to TMDB.
- Media3 playback controls, resume position, track selection, speed control,
  fullscreen orientation, and user-selected SRT/WebVTT subtitles.
- Source manifests are retrieved as JSON data only. The app never downloads or
  executes APK, DEX, JavaScript, or other provider code.
- Dark/light appearance preference is persisted with DataStore; Arabic and
  English locale switching is available in Settings.

The source registry validates and records documented manifest metadata only;
it does not implement a provider's catalog/playback protocol or claim
Stremio-protocol compatibility. User-added sources do not execute code.

## Requirements

- Android Studio (current stable) with Android SDK Platform 35.
- JDK 17 or newer.
- Internet access for the first Gradle dependency resolution.

## Build and run

Open the repository in Android Studio and run the `app` configuration, or run:

```shell
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.
GitHub Actions also uploads it as the `nova-media-debug-apk` artifact after a
successful build. JDK 17, Android SDK Platform 35, and Android Build Tools
35.0.0 are used by CI.

## Configure TMDB metadata (optional)

1. Create your own TMDB account and obtain a **v4 API Read Access Token** from
   your TMDB account's API settings.
2. In Nova Media, open **Settings → Configure TMDB metadata** and paste the
   token. It is encrypted with an Android Keystore AES-GCM key and kept on the
   device. The token is sent only to `api.themoviedb.org` over HTTPS in the
   documented Bearer authorization header.
3. Remove or replace the token from the same settings dialog.

Do not put the token in source code, Gradle properties committed to Git, issues,
or screenshots. Read and comply with TMDB's current API terms and attribution
requirements. Metadata responses are cached locally for offline display; no
viewing history or playback link is sent to TMDB. When you use TMDB search,
the query text is sent to TMDB so it can return results.

## Add a data source

Open **Sources**, paste the HTTPS URL of a provider's documented JSON manifest,
and choose **Add source**. Nova Media fetches and validates the manifest's `id`,
`name`, optional `description`, and `version` fields, then stores the public
manifest metadata, host, and enabled state locally. Refresh updates connection
status and reports errors. Manifests are treated as data, not executable
extensions. Only add providers you trust and are authorized to use. This
registry currently does not implement a provider catalog/search protocol;
contributions should document and test any future protocol adapter before
claiming compatibility.

## Architecture

The Android app is organized by platform/data, repository, and feature UI
responsibilities. Compose screens use a Hilt-provided ViewModel and repository;
Room stores user state, custom lists, source manifests, and JSON catalog cache;
DataStore stores preferences and encrypted metadata/playback secrets; Media3
owns playback. Package: `com.yousefalouri.novamedia`.

## Current boundaries

- Catalog metadata requires a user-provided TMDB access token; sample titles
  remain available without one. The app never claims demo titles are real.
- Source manifests are a metadata registry, not executable add-ons and not a
  provider-powered content feed.
- Playback is limited to files/URLs selected or entered by the user. Nova Media
  does not bypass DRM, extract service media, or ship copyrighted video.
- No on-device playback integration test is claimed unless run on an emulator
  or physical Android device.

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md). Please include tests for behavioral
changes and never commit credentials, copyrighted media, or unauthorized
stream links.

## License

Licensed under Apache-2.0; see [LICENSE](LICENSE). Third-party dependencies
retain their respective licenses.
