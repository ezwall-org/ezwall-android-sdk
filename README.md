# Ezwall Android SDK

Lightweight Android library (`minSdk 24`, `compileSdk 36`, Kotlin + Java/Unity compatible) for opening the hosted Ezwall offerwall (Offers, Surveys and My account) inside Android games and apps.

## Features

- **Zero heavy UI dependencies** — only `androidx.browser:browser` (Chrome Custom Tabs) and `play-services-ads-identifier` (optional GAID).
- **Two launch modes:**
  - **Quick launch:** `Ezwall.showOfferwall(activity, placementId, externalUserId)` — no backend session endpoint required.
  - **Secure session:** `Ezwall.showOfferwallWithSessionUrl(activity, sessionUrl)` — uses a single-use `#s=` URL minted on your server via `POST /api/v1/partner/sessions`.
- **Clean external handoff:** Offer and survey redirects open in Chrome Custom Tabs / Google Play so players return directly to your app.
- **Privacy-aware optional GAID:** Reads Advertising ID off the main thread, automatically drops opted-out / all-zeros IDs, and supports `collectGaid = false` for child-directed apps.
- **Edge-to-edge safe areas** for Android 15/16+ and R8/ProGuard consumer rules bundled.

## Gradle installation

Add JitPack in `settings.gradle.kts`:

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}
```

Add the dependency in your app module `build.gradle.kts`:

```kotlin
implementation("com.github.ezwall-org:ezwall-android-sdk:1.0.0")
```

## Quick launch (Kotlin)

```kotlin
Ezwall.configure(EzwallConfig(baseUrl = "https://ezwall.org"))
Ezwall.showOfferwall(
    activity = this,
    placementId = "11111111-1111-4111-8111-111111111111",
    externalUserId = "{external_user_id}",
    options = EzwallOptions(view = EzwallView.ALL),
    listener = object : EzwallListener {
        override fun onOpened() {}
        override fun onClosed() {}
        override fun onError(error: EzwallError) {}
    },
)
```

## Secure server session (recommended)

Request a one-time URL on your game server with `POST /api/v1/partner/sessions` (omit `embed_origin` for Android App placements), then pass `iframe_url` to the SDK:

```kotlin
Ezwall.configure(EzwallConfig(baseUrl = "https://ezwall.org"))
Ezwall.showOfferwallWithSessionUrl(
    activity = this,
    sessionUrl = sessionUrlFromServer,
)
```

## Google Play Data Safety

When targeting Android 13+, the SDK declares `com.google.android.gms.permission.AD_ID`. In **Google Play Console → App content → Data safety**, disclose:

- **Data type:** Device or other IDs (Advertising ID)
- **Collected & shared:** Yes (ephemeral session use, encrypted in transit over HTTPS)
- **Purposes:** Advertising or marketing; Fraud prevention, security and compliance
- **Optional:** Yes (users can opt out in Android settings, or disable with `EzwallConfig(collectGaid = false)`)

## Building locally

```powershell
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
.\gradlew.bat :ezwall-sdk:testDebugUnitTest :ezwall-sdk:assembleRelease :sample-app:assembleDebug
```
