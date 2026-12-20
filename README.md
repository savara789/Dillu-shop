# DILLU SHOP 3.1 — Native Android source project

This is the development source (not an APK yet). It uses native Android Java views with no third-party app runtime or WebView. Based on the 8-listing v2 catalog, with search, store/category filters, product detail dialogs, on-device favourites and direct seller-page links.

## Build prerequisites

Use Android Studio on a development computer, with Android SDK Platform 36, SDK Build Tools 35.0.0 or the version required by Android Studio, Java/JDK 17 or a compatible bundled JDK, and Gradle 8.13. Android Gradle Plugin 8.13.2 is specified.

1. Extract this ZIP. Open the `dillu-android` directory in Android Studio.
2. Let Android Studio sync the Gradle project. No Gradle wrapper binary is included; use a local Gradle 8.13 installation, or generate a wrapper with `gradle wrapper --gradle-version 8.13`.
3. Choose Build > Build Bundle(s) / APK(s) > Build APK(s), or run `./gradlew :app:assembleDebug` after generating the wrapper.
4. The debug output should be `app/build/outputs/apk/debug/app-debug.apk`.
5. Test using the Android Studio emulator or approved Android device testing setup before distributing.
6. A production release requires a signing key securely managed by an eligible developer, current store-policy review, and an Android release build. Do not publish private signing keys.

The Android SDK, Gradle and emulator were unavailable in the environment that created this source. The Android project has **not been compiled, signed or device-tested**. The ZIP is not installable as an APK.

## Catalog and privacy

Edit `app/src/main/assets/catalog.json` to maintain the manually sourced listings. The source URLs were found in marketplace search results on 20 Dec 2026. No current price or stock is asserted. Category icons are illustrative. The app requests no device permissions; the catalog can be browsed locally and uses an external browser or marketplace app for links. No live product updates or AI agents, analytics, ads, or commissions are implemented. Permission to use authorized feeds or retailer photos must be obtained before republishing them.

## Test checklist before release

- Verify first launch with airplane mode and load all eight starter products.
- Check Flipkart/Meesho, category and combined search filters.
- Save a product, close/reopen, verify it remains saved, then remove it.
- Open a product detail and tap seller link; ensure the exact listing opens outside the app.
- Confirm results when searching a term with no match.
- Rotate the device and test display/font scaling.
- Verify privacy screen and that package requests no permissions.
- Verify with actual Android device after successful build.

## Optional cloud build

A manually triggered GitHub Actions configuration is included at `.github/workflows/build-debug.yml`. In an eligible GitHub repository that has Actions enabled, use the project contents as the repository root. The workflow has read-only repository permissions and is designed to build a debug APK and publish it as a private build artifact, subject to repository settings and available runner quota. It has not been executed here. Review service eligibility, costs, and settings before using any build service.

## Mobile-only workflow (recommended)

The separate DILLU_SHOP_Android_Source.zip is a complete source archive. Upload
it intact to the root of your GitHub repository; do not extract it on the phone.
Then create the outer workflow at .github/workflows/build-apk.yml using the
provided build-apk.yml.txt contents. That workflow extracts this archive on
the runner, validates the source and builds an APK. The internal workflow is
for conventional repository layouts where the source is extracted at the root.
A green workflow run is required before an APK is available.

Catalog URLs have had their query strings removed; their live availability
has not been independently checked in this revision. No live pricing or
automated catalog feed is included.
