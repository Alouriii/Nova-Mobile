# Contributing

Thanks for helping improve Nova Media. Keep changes focused, preserve the
privacy and lawful-access principles in the README, and open an issue before a
large architectural change.

## Development

1. Install Android Studio, Android SDK 35, and JDK 17+.
2. Open the project and allow Gradle sync.
3. Run `./gradlew testDebugUnitTest` and `./gradlew assembleDebug`.
4. On an emulator/device, run `./gradlew connectedDebugAndroidTest`.
5. Describe user-visible changes and include focused tests where practical.

TMDB is an optional metadata integration. Use your own API Read Access Token
from the app's Settings for manual testing. Never add it to local Gradle files
that are tracked by Git or include it in bug reports.

Do not commit API keys, personal viewing data, media files, or links to media
that you are not authorized to distribute. Provider integrations must consume
documented data APIs only and must never execute downloaded code.
