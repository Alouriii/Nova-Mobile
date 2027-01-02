# Changelog

## Unreleased

- Avoid installing the removed Android SDK `tools` package in CI.

## 0.2.2 - 2027-01-02

- Extract playback progress rules for tested resume and watched behavior.
- Restart completed playback from the beginning and preserve valid resume positions.
- Add Android instrumentation test runner and Espresso dependencies.

## 0.2.1 - 2027-01-02

- Preserve custom-list title, poster, and kind metadata across catalog changes and app restarts.
- Add the Room 2 to 3 migration and cover it with instrumentation coverage.
- Persist the selected app language through DataStore.
- Correct source refresh controls and expand manifest URL validation tests.

## 0.2.0 - 2027-01-01

- Add optional TMDB metadata catalogs, search, details, seasons, and episodes.
- Encrypt user TMDB access tokens and playback URLs with Android Keystore.
- Persist custom lists and recent searches; migrate existing Room databases.
- Add external SRT/WebVTT subtitle selection and player seek/fullscreen controls.
- Add artifact upload to the Android CI workflow.

## 0.1.0 - 2027-01-01

- Initial Android Compose app structure and original Nova Media visual identity.
- Home, Discover, Details, Search, Library, Sources, Settings, and Media3 player.
- Room persistence for favorites, watched state, playback position, and sources.
- DataStore persistence for appearance preference.
- English and Arabic UI resources and locale switching.
- Safe HTTPS JSON manifest registration without executable add-ons.
- Gradle build and unit test workflow.
