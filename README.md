# Nova Media

**Developed by Yousef Alouri**
Open Source. Built for Android.

Nova Media is an Android-first media library and player foundation. This first
release provides an original dark Compose interface, clearly labeled sample
catalog data, local library and playback-state persistence, user-selected local
video playback, and a safe manifest registry for data providers.

## What works today

- Home, Discover, Details, Search, Library, Sources, and Settings screens.
- Demo movie and series catalog (sample data is not provider data).
- Persistent favorites, watched state, progress, and provider manifests in Room.
- Media3 playback for a video selected through Android's document picker and
  for an explicitly entered HTTP(S) URL. HTTPS is recommended; use only media
  you are authorized to access. HTTP(S) stream URLs are not stored in viewing
  history, avoiding persistence of links that may contain access tokens.
- Source manifests are retrieved as JSON data only. The app never downloads or
  executes APK, DEX, JavaScript, or other provider code.
- Dark/light appearance preference is persisted with DataStore; Arabic and
  English resources are included and Android follows the device locale.

Catalog discovery from third-party providers, episode catalogs, subtitle file
selection, account sync, and provider-specific playback are not implemented yet.
The source registry validates a public manifest endpoint; it does not pretend
that registering a provider automatically supplies a catalog.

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
No API key is required for the sample catalog. A metadata provider integration
may be added later; keep any user-owned API keys out of source control.

## Add a data source

Open **Sources**, paste the HTTPS URL of a provider's documented JSON manifest,
and choose **Add source**. Nova Media fetches and validates the manifest's `id`
and `name` fields, then stores its metadata and enabled state locally. Manifests
are treated as data, not executable extensions. Only add providers you trust
and are authorized to use. This registry currently does not implement a
provider catalog/search protocol; contributions should document and test any
future protocol adapter before claiming compatibility.

## Architecture

The Android app is organized by platform/data, repository, and feature UI
responsibilities. Compose screens use a Hilt-provided ViewModel and repository;
Room stores user state and sources; DataStore stores display preferences; Media3
owns playback. Package: `com.yousefalouri.novamedia`.

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md). Please include tests for behavioral
changes and never commit credentials, copyrighted media, or unauthorized
stream links.

## License

Licensed under Apache-2.0; see [LICENSE](LICENSE). Third-party dependencies
retain their respective licenses.
