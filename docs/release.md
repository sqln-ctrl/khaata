# Building a Khaata release

Release builds support Android 7.0 (API 24) and later. The default APK is universal: ABI splits are not enabled.

Use the existing release signing key if one has already been used to distribute Khaata. A different key cannot update an installation signed with that key. A release key also cannot update the debug-signed app; preserve and export its data before any uninstall, because uninstalling removes app-private records.

Store the release keystore and passwords securely outside the repository. Back up the key: losing it can prevent future updates. Do not commit keys or passwords. Set these environment variables locally in a private terminal session, without pasting secrets into source files or chat:

- `KHAATA_RELEASE_STORE_FILE`: absolute path to the existing release keystore.
- `KHAATA_RELEASE_STORE_PASSWORD`: keystore password.
- `KHAATA_RELEASE_KEY_ALIAS`: signing key alias.
- `KHAATA_RELEASE_KEY_PASSWORD`: signing key password.

Run `./gradlew :app:assembleRelease :app:testDebugUnitTest --no-configuration-cache` (on Windows use `.\gradlew.bat`). Disable the configuration cache for signed builds so signing configuration is not saved in a cache entry. The APK is written to `app/build/outputs/apk/release/`. Without these variables, Gradle produces an **unsigned** release APK; it is not installable until signed. Partial signing configuration fails the build.

Verify the signature with Android SDK `apksigner verify --verbose <apk>`, and test installation, upgrade, launch, offline operation, backup and restore, PIN, biometrics, and core workflows on supported devices before distribution. Retain the versioned mapping file from `app/build/outputs/mapping/release/` if generated.
