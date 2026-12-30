# FeedBlocker

FeedBlocker lets you keep TikTok for messaging friends while blocking the endless recommendation feed. It also blocks YouTube Shorts and automatically backs out when it detects a feed, using Android's **AccessibilityService**.

It works offline without an account, analytics, ads or trackers, and processes accessibility information only on the device. The interface is available in Russian and English, and TikTok feed detection includes both Russian and English UI labels.

## Screenshots

The images below are captured from FeedBlocker (English UI); estimated feed usage counts granted temporary-access time rather than actual viewing time.

| Main screen | Daily Feed Budget |
|:---:|:---:|
| ![FeedBlocker home screen showing active protection and estimated feed usage statistics](docs/screenshots/home.png) | ![FeedBlocker Daily Feed Budget showing the shared TikTok and YouTube Shorts limit and remaining time](docs/screenshots/daily-budget.png) |
| *Active protection, estimated usage for day/week/month/year, and the daily budget card.* | *Shared TikTok and YouTube Shorts budget with remaining time (normally 5 minutes per grant, or less near the limit).* |

| Temporary access | Setup guide |
|:---:|:---:|
| ![FeedBlocker temporary access with an automatic countdown](docs/screenshots/temporary-access.png) | ![FeedBlocker setup guide with Android 13+ restricted settings and permission instructions](docs/screenshots/setup-guide.png) |
| *Temporary access with an automatic countdown; protection resumes when it ends.* | *Step-by-step setup, including Android 13+ restricted settings, accessibility, notifications, battery, and auto-start.* |

| Permissions guide |
|:---:|
| ![FeedBlocker permissions guide with accessibility, notification, battery, and auto-start instructions](docs/screenshots/permissions-guide.png) |
| *Additional permissions guidance for reaching Android accessibility and app settings.* |

## Features

- Blocks the TikTok recommendation feed ("Рекомендации" / "For You") by switching to the Friends tab or going back.
- Blocks YouTube Shorts and backs out of the Shorts player.
- Automatic protection through AccessibilityService while the service is enabled in Android settings.
- Temporary feed access — normally 5 minutes, or only the remaining budget when less than 5 minutes remain. It ends automatically.
- One shared **Daily Feed Budget** for TikTok recommendations and YouTube Shorts, configurable from 0 to 180 minutes (default 120).
- Estimated feed usage statistics for **day / week / month / year**, based on granted temporary-access time rather than actual viewing time.
- Russian and English interface.
- Russian and English keyword support for TikTok feed detection.
- Simple, minimal interface with light and dark theme.
- No internet permission, account, analytics, advertising or tracking SDKs.

## How it works

FeedBlocker uses Android's **AccessibilityService** — the same system API that powers screen readers for visually impaired users. The [Security & Privacy](#security--privacy) section explains what this permission allows and what FeedBlocker actually does with it.

The service is configured (via `accessibility_service_config.xml`) to receive events only from TikTok (`com.zhiliaoapp.musically`) and YouTube (`com.google.android.youtube`); events from other packages are ignored. Within those apps it inspects the active window's accessibility node tree for specific interface markers. When it detects the TikTok recommendation tab — "Рекомендации" or "For You" — it switches you to the Friends tab ("Друзья" or "Friends"), or, if that fails, performs the system Back action. When it detects the YouTube Shorts player container, it performs Back immediately.

Detection is based on visible text labels and view IDs, so it is heuristic. Russian and English keywords are included for TikTok; YouTube Shorts detection uses its view ID. Other interface languages, redesigned layouts or future app versions may not be recognised until the markers in the code are updated. TikTok and YouTube periodically change their internal layout; if blocking stops working after an update, that's expected. PRs with updated IDs or keywords are welcome.

## Daily Feed Budget

FeedBlocker 1.7.0 keeps a single daily budget shared by TikTok recommendations and YouTube Shorts.

- **Shared budget.** TikTok recommendations and YouTube Shorts draw from the same daily allowance.
- **Configurable range.** The daily limit can be set from **0 to 180 minutes**, in **5-minute increments** (slider steps of 5 minutes). The default is **120 minutes**.
- **Editable until the first grant.** You can change the limit until the first successful temporary-access grant of the current local calendar day. After that first successful grant, the budget is locked until the next local calendar day.
- **Temporary access grants.** A standard request grants **5 minutes**. If less than 5 minutes remain, only the remaining amount is granted. Every successful grant immediately consumes its full granted duration; unused granted time is not refunded.
- **Zero or exhausted budget.** A 0-minute limit (or a fully used budget) prevents temporary access. Protection remains active.
- **Automatic resume.** Protection automatically resumes when the temporary-access window expires. There is no "resume early" button.
- **Daily reset.** The budget resets by the device's local calendar date; a new day starts with the default 120-minute limit, zero used time and editing enabled again.
- **What is counted.** The budget counts **temporary-access time granted**, not actual time spent watching feeds. The same granted duration is added to the Estimated feed usage counter (normally 5 minutes, or less when the remaining budget is below 5 minutes).
- **Device-local limitation.** Changing the device clock or timezone can change the local date and affect budget reset/lock state or temporary-access expiry. This is a device-local convenience budget, not tamper-proof enforcement.

## Setup and permissions

- **Automatic protection.** Protection is always on while the FeedBlocker accessibility service is enabled in system settings. There is no separate in-app on/off toggle; the app does not switch protection on or off by itself.
- **"i" button.** Opens a short setup guide with dedicated buttons: one opens system **Accessibility settings** (required once, Android won't let apps enable this permission programmatically), the other opens the app's own **Settings page** (for battery/autostart exceptions on MIUI, Huawei, Oppo, etc.).
- **Temporary access.** The home screen and the persistent notification offer temporary feed access. A successful grant starts the access window and adds the granted duration to Estimated feed usage. The access always ends by itself — there is no "resume early" button — and the notification quietly returns to "FeedBlocker active" when it expires (scheduled via `AlarmManager`).
- **Estimated feed usage.** A card on the home screen shows estimated feed usage in hours and minutes for **day / week / month / year**. The counter adds the granted duration each time temporary access is started (normally 5 minutes, or less when the remaining budget is below 5 minutes); it does not measure actual time spent watching. Counters are stored locally (`SharedPreferences`) and reset on period change: local midnight for the day, Sunday→Monday midnight (ISO week) for the week, the 1st of the month for the month, and January 1 for the year.

If Accessibility isn't enabled yet, the home screen shows a short reminder pointing at the "i" button — protection won't silently fail without an explanation.

**Android 13+ note:** because the APK is installed outside Google Play, Android may hide the accessibility switch. In App settings, open the three-dot menu and choose **Allow restricted settings** before enabling the service.

**Permissions.** FeedBlocker requests only `POST_NOTIFICATIONS` and `RECEIVE_BOOT_COMPLETED`, and binds its service with `BIND_ACCESSIBILITY_SERVICE`. It does not request internet, network-state, overlay or foreground-service permissions. See [Security & Privacy](#security--privacy) for details.

**Notification permission (Android 13+).** On the first launch of the app on Android 13 and later, FeedBlocker explains why it wants notifications (the ongoing protection status and its 5-minute pause action) and then opens Android's own permission dialog. Choosing **Not now** or denying the dialog is fine: feed blocking keeps working, only the status notification and its pause action are unavailable. FeedBlocker does not ask on every launch, and the home screen shows a persistent notice with an **Notification settings** button while notifications are off. The same notice appears when notifications or the FeedBlocker channel are disabled in Android settings. On Android 12 and lower no runtime permission is requested. If notifications are denied or the daily budget is exhausted, the notification is not shown (or is shown without the Pause action) rather than misreporting the state.

## Security & Privacy

This section describes FeedBlocker 1.7.0 as implemented in this repository. It explains what the AccessibilityService permission allows in Android, what FeedBlocker actually does, and where those claims can be checked in the source. It is not a security certification.

## Security Review

FeedBlocker 1.7.0 was scanned using **MobSF 4.7.2** on December 30, 2026.

**Results:**
- Security Score: **85/100 (Grade A — Low Risk)**
- High-severity findings: **0**
- Detected trackers: **0 out of 432 signatures**

### About Android Permissions

MobSF classifies `POST_NOTIFICATIONS` as a `dangerous` permission. This is an Android permission category, not an indication that notifications are harmful or that the application is malicious. Android requires explicit user consent before an app can post notifications on Android 13 and later.

FeedBlocker uses notifications only to display protection status and provide pause controls. It does not use this permission to read the user's notifications or messages.

`RECEIVE_BOOT_COMPLETED` is used to restore the protection status notification after device restart. Other detected permissions are related to AndroidX internal receiver protection.

### Privacy

FeedBlocker processes accessibility information locally on the device. It does not require an account, does not transmit screen content to a remote server, and does not include analytics or advertising trackers.

The scan is an automated static analysis, not a formal security certification or a guarantee that the application is vulnerability-free.

The original MobSF report is available in this repository.

### Why FeedBlocker needs AccessibilityService

FeedBlocker's task is to recognise a specific screen — TikTok's recommendation feed or the YouTube Shorts player — and immediately leave it. Android's app-usage statistics can tell an app which app is in the foreground and for how long, but not which tab or screen is open. FeedBlocker therefore has to inspect on-screen interface elements, and AccessibilityService is the Android API for this.

This approach leaves the rest of TikTok and YouTube usable. FeedBlocker does not block or replace those apps; it acts only when its interface checks find the feed markers it looks for. Android does not restrict an AccessibilityService to recommendation feeds: the permission and its configuration allow access to window content, and matching is heuristic. What narrows FeedBlocker's actual behaviour is the package filter and the code described below.

### How AccessibilityService is used

- **Target apps.** Events are requested only for the main TikTok package (`com.zhiliaoapp.musically`) and the main YouTube package (`com.google.android.youtube`). These are set in the service configuration and checked again in code. Events from other packages are ignored. Package variants such as TikTok Lite are not covered.
- **Events.** `TYPE_WINDOW_STATE_CHANGED`, `TYPE_WINDOW_CONTENT_CHANGED` and `TYPE_VIEW_SCROLLED` — window state and content changes, and scrolling.
- **UI information.** The service has window-content retrieval enabled (`canRetrieveWindowContent`) and view-ID reporting (`flagReportViewIds`). On a qualifying event it takes `rootInActiveWindow` — the accessibility node tree of the active window — checks that `root.packageName` matches the package of the current event, and only then searches it by text and by view ID. A null or foreign root is ignored without action. The configuration does not request `flagRetrieveInteractiveWindows`, because the code reads only the active window and never calls `getWindows()`. It does not take screenshots or use the screen-capture API.
- **What it looks for.** In TikTok: the Russian labels "Рекомендации" and "Друзья", the English labels "For You" and "Friends" (matched by accessibility text search, which is case-insensitive containment), and a few TikTok view IDs. In YouTube: the `reel_player_page_container` view ID. These are fixed interface markers in the code; the service only matches them and does not interpret the meaning of the text.
- **What happens.** When the TikTok recommendation marker is present, the service tries to click the Friends tab; if that fails, it performs the system Back action. When YouTube's Shorts container is present, it performs Back. No other control actions are used.
- **Scope of the check.** Detection runs against the accessibility tree of the active TikTok/YouTube window, not only a specially recognised feed screen. The same checks run throughout those apps, so the same label or ID appearing in another element — for example, the word "Рекомендации" in a message — could also match. The tree is not stored.

### Data collection and privacy

FeedBlocker has no account, no server and no analytics, advertising or tracking SDKs.

- **Local processing only.** Accessibility information — node text and structure, view IDs, package name and event type — is used in the service's memory to decide whether to click or go Back. It is not used for advertising, profiling or analytics.
- **Not stored.** The node tree and text are not written to app storage, preferences, files or a database. The app does not take or save screenshots.
- **Not transmitted by the app.** The merged manifest declares no `INTERNET` or network-state permission; the declared dependencies contain no analytics, advertising, networking or tracking SDKs; and the app code contains no HTTP, socket or WebView calls. This build has no channel for sending accessibility information off the device.
- **Logs.** The service writes short diagnostic messages to Android's system log (Logcat): fixed status messages about starting, stopping and detection, not text taken from the inspected screen. Debug builds only also log package name, event type and duration for a slow event.
- **What is stored locally.** Two app-private `SharedPreferences` files:
  - `feed_blocker_prefs` — `pause_until` and `pause_total` for the current temporary-access window (when it ends and the duration granted: normally 5 minutes, possibly less near the budget limit), plus the daily budget keys stored by `DailyBudgetStore`: `daily_budget_date` (local calendar date), `daily_budget_limit_minutes`, `daily_budget_used_minutes` and `daily_budget_locked`. A successful grant commits the updated budget state together with `pause_until` and `pause_total` in one `SharedPreferences` edit.
  - `screen_time_prefs` — four numeric usage totals (`st_day_value`, `st_week_value`, `st_month_value`, `st_year_value`) and four period keys (`st_day_period`, `st_week_period`, `st_month_period`, `st_year_period`: local day, ISO week, month, year) for the Estimated feed usage display (day/week/month/year). Each successful temporary-access grant adds the granted duration to these totals; the counter does not record what you viewed or measure actual viewing time.
- **Android backup.** The manifest sets `allowBackup="false"` and explicitly excludes every data domain from both Android's legacy backup (`android:fullBackupContent` → `res/xml/backup_rules.xml`) and Android 12+ cloud backup and device-to-device transfer (`android:dataExtractionRules` → `res/xml/data_extraction_rules.xml`). No FeedBlocker data is meant to leave the device through Android Backup, and there is no backup or migration feature. This is a best-effort configuration: `allowBackup` is honoured by AOSP, but Android/OEM device-to-device and vendor migration tools are not guaranteed to respect every declaration on every device. FeedBlocker does not claim that `allowBackup="false"` is enforced identically by all OEMs.

**Permissions.** The source manifest declares only:

| Permission | Used for |
|---|---|
| `POST_NOTIFICATIONS` | The ongoing protection notification and its temporary-access action. |
| `RECEIVE_BOOT_COMPLETED` | Restoring that notification after a reboot. |

The accessibility service is protected by `android:permission="android.permission.BIND_ACCESSIBILITY_SERVICE"`. That is a service-level guard that allows only Android (or a component holding that permission) to bind it, not a runtime permission granted to the app. You enable the service in system Accessibility settings. The merged manifest also contains `com.example.feedblocker.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`, a signature-level permission generated by AndroidX for internal use; you do not grant it.

There is no `INTERNET`, `ACCESS_NETWORK_STATE`, `SYSTEM_ALERT_WINDOW` or `FOREGROUND_SERVICE` permission. FeedBlocker needs neither an account nor an internet connection to work.

### Open-source transparency

The full source is public at [github.com/ivanovichtor-crypto/FeedBlocker](https://github.com/ivanovichtor-crypto/FeedBlocker). Anyone can inspect the AccessibilityService implementation and check the claims above against it. The most relevant files are:

| File | What it shows |
|---|---|
| [`FeedBlockerAccessibilityService.kt`](app/src/main/java/com/example/feedblocker/FeedBlockerAccessibilityService.kt) | Events, what the service reads, and how it reacts. |
| [`FeedKeywords.kt`](app/src/main/java/com/example/feedblocker/FeedKeywords.kt) | Russian and English TikTok labels used for feed detection. |
| [`accessibility_service_config.xml`](app/src/main/res/xml/accessibility_service_config.xml) | Target packages, event types and service capabilities. |
| [`AndroidManifest.xml`](app/src/main/AndroidManifest.xml) | Declared permissions and components. |
| [`DailyBudget.kt`](app/src/main/java/com/example/feedblocker/DailyBudget.kt) and [`DailyBudgetStore.kt`](app/src/main/java/com/example/feedblocker/DailyBudgetStore.kt) | Budget rules, locking, grant debit and local persistence. |
| [`PauseController.kt`](app/src/main/java/com/example/feedblocker/PauseController.kt) and [`ScreenTimeCounter.kt`](app/src/main/java/com/example/feedblocker/ScreenTimeCounter.kt) | Temporary-access grant flow and estimated usage counters. |
| [`PrefsHelper.kt`](app/src/main/java/com/example/feedblocker/PrefsHelper.kt) | Locally stored pause state. |
| [`app/build.gradle.kts`](app/build.gradle.kts) and [`gradle/libs.versions.toml`](gradle/libs.versions.toml) | Declared dependencies and versions. |

Reading the code yourself, or asking an independent developer or security researcher to do so, is the most direct way to verify these privacy statements. Open source makes the behaviour inspectable; it is not by itself a security guarantee.

### Independent verification

Independent analysis is welcome. You can, for example, examine an APK with [Exodus Privacy](https://exodus-privacy.eu.org/en/), which reports the permissions and trackers it detects, or with [MobSF](https://github.com/MobSF/Mobile-Security-Framework-MobSF), a framework for static and dynamic mobile-app analysis.

These are possible ways to check the app, not audits that FeedBlocker has completed. FeedBlocker does not claim to have passed either tool, and no third-party security audit or certification is claimed. If you find a discrepancy between this documentation and the code, please open an [Issue](../../issues).

## What happens after a reboot

Android automatically re-binds an AccessibilityService that was already enabled in system settings — the app doesn't need to do anything for that. AlarmManager alarms and the ongoing notification (a regular notification, not tied to a foreground service) do not survive a reboot, so `BootReceiver` reconciles them with the persisted state: it re-shows the active or paused notification when the service is enabled and notifications are allowed, and re-schedules the pause-end alarm while a pause is still active. It never opens `MainActivity` on boot.

## Installation

1. Go to the [Releases](../../releases) section.
2. Download the latest `.apk` file.
3. Install it manually (you may need to allow "Install from unknown sources" for your file manager/browser).
4. Open the app and tap the **i** button for a step-by-step guide.
5. On Android 13+, allow restricted settings if the accessibility switch is hidden (see [Setup and permissions](#setup-and-permissions)).
6. Enable the Accessibility service and, if prompted, allow notifications and remove battery restrictions (especially important on Xiaomi/MIUI/HyperOS, Huawei, Oppo).
7. On phones with a separate auto-start screen, allow FeedBlocker to start automatically.

## Building from source

```bash
git clone https://github.com/ivanovichtor-crypto/FeedBlocker.git
cd FeedBlocker
./gradlew assembleDebug
```

Requires JDK 17+ and the Android SDK (`compileSdk 36`, `minSdk 26`). Gradle will pull dependencies from Google's and Maven Central's repositories on first run.

**Release signing.** Release builds are signed with the existing FeedBlocker key and are not reproducible without its password, which is deliberately not stored in the repository. Put these in the user-level `~/.gradle/gradle.properties` (or the environment):

```properties
FEEDBLOCKER_KEYSTORE_PATH=<path to the existing keystore outside the repository>
FEEDBLOCKER_KEY_ALIAS=<existing key alias>
FEEDBLOCKER_KEYSTORE_PASSWORD=<keystore password>
FEEDBLOCKER_KEY_PASSWORD=<key password>
```

If any value is missing, `assembleRelease` fails with an explicit message instead of producing an unsigned or debug-signed file. Never commit a keystore or password. The release APK is written to `app/release/FeedBlocker_v1.7.0.apk`.

**Tech stack**

- Kotlin
- Jetpack Compose (Material 3)
- AccessibilityService API
- No third-party dependencies beyond AndroidX/Compose — no networking, advertising or analytics SDKs

## Known limitations

- Detection is heuristic: it matches visible UI text ("Рекомендации"/"For You", "Друзья"/"Friends") and view IDs, so it currently expects the TikTok/YouTube UI language and layout it was built against. Russian and English keywords are supported, but other languages, redesigns or app versions may not be recognised until the app is updated. Universal compatibility with every TikTok or YouTube language and version is not claimed.
- Only the main TikTok and YouTube packages are covered; variants such as TikTok Lite are not.
- Some OEM battery managers (MIUI, EMUI, ColorOS, etc.) can still kill the accessibility service in the background regardless of in-app settings; the app can only point you to the right system screen, not force the OS to comply.
- The Daily Feed Budget is a device-local convenience based on the device's local calendar date and clock. Changing the clock or timezone can affect budget reset/lock state or temporary-access expiry; this is not tamper-proof enforcement.
- Estimated feed usage counts **granted temporary-access time**, not actual viewing time.

## Feedback

Found a bug, or did blocking stop working after a TikTok/YouTube update? Open an [Issue](../../issues) — I'll try to look into it.

## License

FeedBlocker is licensed under the MIT License.
See the [LICENSE](LICENSE) file for details.
