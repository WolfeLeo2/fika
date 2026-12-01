# Notifications & Live Activities — Current State and Upgrade Path

## 1. Current State

### Android Notifications

1. **Foreground Location Tracking Notification (`LocationService`)**
   - **Where:** `androidApp/src/main/kotlin/com/wolfeleo2/fika/LocationService.kt`
   - **Channel:** `tracking` (`Delivery tracking`), `NotificationManager.IMPORTANCE_LOW`.
   - **Behavior:** Persistent ongoing notification (`setOngoing(true)`, `FOREGROUND_SERVICE_IMMEDIATE`, `NOTIFICATION_ID = 1`) required for `FOREGROUND_SERVICE_TYPE_LOCATION`.
   - **Content:**
     - Title: `Delivering to {customerFirstName}`
     - Body: `Sharing your location with the customer`
     - Tap action: Opens `MainActivity` (`FLAG_ACTIVITY_SINGLE_TOP`).
   - **Lifecycle:** Started when tracking starts for an `on_the_way` order (`ACTION_START`); removed when `LocationService` stops (`delivered`, `returned`, `cancelled`, `signOut`, or when `rider_report_position` reports a non-`on_the_way` status).
   - **Permissions:** `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE`, and `FOREGROUND_SERVICE_LOCATION` declared in `androidApp/src/main/AndroidManifest.xml` and requested alongside location in `TrackingPermissions.android.kt` on first *Start delivery*.

2. **Google Navigation SDK Service**
   - **Where:** Bundled by `com.google.android.libraries.navigation:navigation` (`NavigationService` in the merged manifest, `foregroundServiceType="location"`).
   - **In-app UI:** Google's default navigation header and ETA card are turned off (`setHeaderEnabled(false)`, `setEtaCardEnabled(false)` in `InAppNavigation.android.kt`). Instead, `NavigationRoute.kt` renders a custom turn banner and bottom sheet fed by `NavInfoService` (`TurnByTurnManager`) and `NavigationProgress`.

3. **Remote Push Notifications (FCM / APNs)**
   - **Status:** Not implemented.
   - **Current mechanism:** Order updates arrive via Supabase Realtime (`postgres_changes` on `orders`) while the app is active, plus refetches on resume and pull-to-refresh.

### Live Activities & Live Updates

1. **iOS Live Activities (`ActivityKit` / `WidgetKit`)**
   - **Status:** Not implemented.
   - **Context:** iOS is an unshipped non-goal for v1 (`CLAUDE.md`, `docs/mobile/PRD.md`). `iosApp/iosApp/Info.plist` contains no `NSSupportsLiveActivities` key and there is no WidgetKit extension target.

2. **Android Live Updates (Android 16 / API 36 `ProgressStyle` / Promoted Ongoing Notifications)**
   - **Status:** Not implemented.
   - **Context:** `minSdk` is `31` (Android 12) targeting mid-range Android devices. `LocationService` uses a standard `Notification.Builder` ongoing notification.

---

## 2. Why Nothing More Is Needed for v1

- **Audience:** Fika Rider is used by riders, not customers (customers follow deliveries via the web tracking link `/{shop}/t/{token}`).
- **Active screen:** During a delivery, the rider's primary surface is the full-screen `NavigationRoute` turn-by-turn view, so a richer lock-screen or Dynamic Island widget adds little value when the app is already foregrounded on a mount.
- **OS coverage:** Android Live Updates require Android 16 (API 36+), which most mid-range rider phones will not run yet, and iOS is not shipped in v1.

---

## 3. When an Upgrade Will Be Needed

| Upgrade | Trigger / Condition to Build | Notes |
| --- | --- | --- |
| **Rich Android ongoing notification** (ETA, landmark, quick actions) | Riders regularly leave `NavigationRoute` during deliveries (e.g., switching to external Google Maps, WhatsApp, or locking the screen) and need to see ETA or tap *Call* / *Open delivery* without switching back to Fika. | Works on all supported versions (`minSdk = 31`) by updating `LocationService`'s existing notification from `NavigationProgress` and adding `Notification.Action` buttons. Does not require Live Updates. |
| **Android 16 Live Updates** (`ProgressStyle` / promoted ongoing) | A large share of riders are on Android 16+ **and** telemetry/feedback shows glanceable lock-screen/status-bar progress chips reduce missed turns or screen-on battery drain while outside the app. | Progressive enhancement on API 36+; must keep the standard `LocationService` foreground notification as the fallback for older Android versions. |
| **iOS Live Activities** (`ActivityKit` + `WidgetKit`) | The iOS rider app moves into active scope and ships. | Higher priority on iOS than Live Updates are on Android, because iOS has no persistent foreground-service notification (only the blue location pill when `UIBackgroundModes: ["location"]` is active). |
| **Push Notifications** (FCM / APNs) | Riders miss newly assigned orders, cancellations, or reassignments because the app was killed or backgrounded by the OS (where Supabase Realtime sockets are paused). | Separate from Live Activities; solves background wakeups/alerts rather than ongoing delivery progress. |
