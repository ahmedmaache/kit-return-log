# Kit Return Log

Kit Return Log is an offline Android app for equipment handovers. Create a record, enter kit items, mark each item returned, damaged, or missing, and save a CSV report through Android's file picker. Records and notes stay in private local app storage. Android opens the privacy website or support email in the corresponding system app when those links are configured.

## Development

Open the project in Android Studio with a JDK 17 Gradle runtime and install Android SDK Platform 36 and Build Tools 36.0.0. The app uses native Kotlin and Android platform UI, with API 26 as the oldest supported Android version. The Gradle Wrapper pins Gradle 9.3.1 and the Android Gradle Plugin is pinned to 9.1.1.

From the project root in Windows PowerShell:

```powershell
.\gradlew.bat :app:lintDebug :app:testDebugUnitTest :app:assembleDebug
```

GitHub Actions runs lint, tests, and debug and release builds. For review, run the actual app on a physical device as well as an emulator. The manual test and submission steps are in the [Google Play release checklist](play/release-checklist.md).

## Play release

1. Use a unique and permanent application ID under a name controlled by your publisher. Confirm the package in Play Console before the first upload.
2. Use your real public publisher name and support email to render [the policy template](site/privacy.html). Host the rendered HTML at a public HTTPS address and verify that it opens without signing in.

   ```powershell
   .\scripts\render-privacy.ps1 -PublisherName '<publisher name>' -SupportEmail '<public email>'
   ```

3. Create an upload keystore using Android Studio's **Build → Generate Signed Bundle / APK** flow or use the registered upload key for this package. Keep the key in a private directory outside the repo and back it up securely. Build and verify the signed AAB with the same publisher and support details as the hosted policy.

   ```powershell
   .\scripts\build-release.ps1 `
     -ApplicationId '<publisher application ID>' `
     -PublisherName '<publisher name>' `
     -SupportEmail '<public email>' `
     -PrivacyUrl '<public HTTPS policy URL>' `
     -UploadKeystore '<path outside the repo>' `
     -UploadKeyAlias '<key alias>'
   ```

4. Upload `app/build/outputs/bundle/release/app-release.aab` to the internal test track and install it from Google Play. Use the [listing draft](play/store-listing.md) and [testing notes](play/testing-notes.md) as you work through the [release checklist](play/release-checklist.md). Increment `versionCode` in `app/build.gradle.kts` for each subsequent artifact uploaded under the same package.
