# FeedBlocker

An Android app that blocks the recommendation feeds in TikTok (For You) and YouTube Shorts — without an account or an internet connection, and without analytics, ads or trackers. Accessibility information is inspected on the device only to recognise the feeds.

Helps you avoid endless scrolling: as soon as the app detects that you've opened a recommendation feed, it automatically backs out of it.

## How it works

FeedBlocker uses Android's **AccessibilityService** — the same system API that powers screen readers for visually impaired users. The [Security & Privacy](#security--privacy) section explains what this permission allows and what FeedBlocker actually does with it.

The service is configured (via `accessibility_service_config.xml`) to receive events only from TikTok and YouTube; events from other packages are ignored. Within those apps it inspects the active window's accessibility node tree for specific interface markers. When it detects the "Рекомендации" ("For You") tab in TikTok, it switches you to the Friends tab (or, if that fails, simply goes back); when it detects the YouTube Shorts player container, it goes back immediately.

**Note**: TikTok and YouTube periodically change their internal layout with app updates. If blocking stops working after an update, that's expected — the view IDs and text labels in `FeedBlockerAccessibilityService.kt` need to be updated to match the new version. I'll try to keep it up to date; PRs with updated IDs are very welcome.

## Turning it on and off

- **Automatic protection** — protection is always on while the FeedBlocker accessibility service is enabled in system settings. There is no separate in-app toggle; the app does not switch protection on or off by itself.
- **"i" button** — opens a short setup guide with two dedicated buttons: one opens system **Accessibility settings** (required once, Android won't let apps enable this permission programmatically), the other opens the app's own **Settings page** (for battery/autostart exceptions on MIUI, Huawei, Oppo, etc.).
- **"Turn off blocking for 5 minutes"** — a quick pause, also available as an action on the persistent notification, for when you genuinely need to watch something in the feed. One action starts the pause **and** adds exactly 5 minutes to the Estimated feed usage counter. The pause always ends by itself — there is no "resume early" button, and the notification quietly flips back to "FeedBlocker active" when the 5 minutes are over (scheduled via `AlarmManager`).
- **Estimated feed usage** — a card in the middle of the home screen (Apple-style minimalism) showing estimated feed usage in hours and minutes for **day / week / month / year**. The counter adds the duration of each successfully granted temporary access (normally 5 minutes, or less when the remaining daily budget is below 5 minutes). It does not measure actual viewing time. Counters are stored locally (`SharedPreferences`) and reset strictly at local midnight for the day, at midnight of Sunday→Monday for the week, at midnight of the 1st for the month, and on January 1st for the year.

If Accessibility isn't enabled yet, the home screen shows a short reminder pointing at the "i" button — protection won't silently fail without an explanation.

## Security & Privacy

This section describes FeedBlocker 1.5 as implemented in this repository. It explains what the AccessibilityService permission allows in Android, what FeedBlocker actually does, and where those claims can be checked in the source. It is not a security certification.

### Why FeedBlocker needs AccessibilityService

FeedBlocker's task is to recognise a specific screen — TikTok's "For You" feed or the YouTube Shorts player — and immediately leave it. Android's app-usage statistics can tell an app which app is in the foreground and for how long, but not which tab or screen is open. FeedBlocker therefore has to inspect on-screen interface elements, and AccessibilityService is the Android API for this.

This approach leaves the rest of TikTok and YouTube usable. FeedBlocker does not block or replace those apps; it acts only when its interface checks find the feed markers it looks for. Android does not restrict an AccessibilityService to recommendation feeds: the permission and its configuration allow access to window content, and matching is heuristic. What narrows FeedBlocker's actual behaviour is the package filter and the code described below.

### How AccessibilityService is used

- **Target apps.** Events are requested only for the main TikTok package (`com.zhiliaoapp.musically`) and the main YouTube package (`com.google.android.youtube`). These are set in the service configuration and checked again in code. Events from other packages are ignored. Package variants such as TikTok Lite are not covered.
- **Events.** `TYPE_WINDOW_STATE_CHANGED`, `TYPE_WINDOW_CONTENT_CHANGED` and `TYPE_VIEW_SCROLLED` — window state and content changes, and scrolling.
- **UI information.** The service has window-content retrieval enabled (`canRetrieveWindowContent`). On a qualifying event it takes `rootInActiveWindow` — the accessibility node tree of the active window — and searches it by text and by view ID. It does not take screenshots or use the screen-capture API. The configuration also enables `flagRetrieveInteractiveWindows`, but the code does not call `getWindows()`; it reads only the active window.
- **What it looks for.** In TikTok: the Russian labels "Рекомендации" and "Друзья", and a few TikTok view IDs. In YouTube: the `reel_player_page_container` view ID. These are fixed interface markers in the code; the service only matches them and does not interpret the meaning of the text.
- **What happens.** When TikTok's "Рекомендации" is present, the service tries to click the Friends tab; if that fails, it performs the system Back action. When YouTube's Shorts container is present, it performs Back. No other control actions are used.
- **Scope of the check.** Detection runs against the accessibility tree of the active TikTok/YouTube window, not only a specially recognised feed screen. The same checks run throughout those apps, so the same label or ID appearing in another element — for example, the word "Рекомендации" in a message — could also match. The tree is not stored.

### Data collection and privacy

FeedBlocker has no account, no server and no analytics, advertising or tracking SDKs.

- **Local processing only.** Accessibility information — node text and structure, view IDs, package name and event type — is used in the service's memory to decide whether to click or go Back. It is not used for advertising, profiling or analytics.
- **Not stored.** The node tree and text are not written to app storage, preferences, files or a database. The app does not take or save screenshots.
- **Not transmitted by the app.** The merged manifest declares no `INTERNET` or network-state permission; the declared dependencies contain no analytics, advertising, networking or tracking SDKs; and the app code contains no HTTP, socket or WebView calls. This build has no channel for sending accessibility information off the device.
- **Logs.** The service writes short diagnostic messages to Android's system log (Logcat): fixed status messages about starting, stopping and detection, not text taken from the inspected screen. Debug builds only also log package name, event type and duration for a slow event.
- **What is stored locally.** Two app-private `SharedPreferences` files:
  - `feed_blocker_prefs` — `pause_until`, the end time of the current five-minute pause.
  - `screen_time_prefs` — four numeric counters and four period keys (local day, ISO week, month, year) for the Estimated feed usage display (day/week/month/year). The counter adds exactly five minutes when a pause is started; it does not record what you viewed or measure actual viewing time.
- **Android backup.** The manifest sets `allowBackup="true"` and defines no backup exclusions, so Android may include those two preference files in a device backup when backup is enabled. This is an operating-system feature, not a network transmission by FeedBlocker, and the files contain no accessibility information.

**Permissions.** The source manifest declares only:

| Permission | Used for |
|---|---|
| `POST_NOTIFICATIONS` | The ongoing protection notification and its five-minute pause action. |
| `RECEIVE_BOOT_COMPLETED` | Restoring that notification after a reboot. |

The accessibility service is protected by `android:permission="android.permission.BIND_ACCESSIBILITY_SERVICE"`. That is a service-level guard that allows only Android (or a component holding that permission) to bind it, not a runtime permission granted to the app. You enable the service in system Accessibility settings. The merged manifest also contains `com.example.feedblocker.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`, a signature-level permission generated by AndroidX for internal use; you do not grant it.

There is no `INTERNET`, `ACCESS_NETWORK_STATE`, `SYSTEM_ALERT_WINDOW` or `FOREGROUND_SERVICE` permission. FeedBlocker needs neither an account nor an internet connection to work.

### Open-source transparency

The full source is public at [github.com/ivanovichtor-crypto/FeedBlocker](https://github.com/ivanovichtor-crypto/FeedBlocker). Anyone can inspect the AccessibilityService implementation and check the claims above against it. The most relevant files are:

| File | What it shows |
|---|---|
| [`FeedBlockerAccessibilityService.kt`](https://github.com/ivanovichtor-crypto/FeedBlocker/blob/master/app/src/main/java/com/example/feedblocker/FeedBlockerAccessibilityService.kt) | Events, what the service reads, and how it reacts. |
| [`accessibility_service_config.xml`](https://github.com/ivanovichtor-crypto/FeedBlocker/blob/master/app/src/main/res/xml/accessibility_service_config.xml) | Target packages, event types and service capabilities. |
| [`AndroidManifest.xml`](https://github.com/ivanovichtor-crypto/FeedBlocker/blob/master/app/src/main/AndroidManifest.xml) | Declared permissions and components. |
| [`app/build.gradle.kts`](https://github.com/ivanovichtor-crypto/FeedBlocker/blob/master/app/build.gradle.kts) and [`gradle/libs.versions.toml`](https://github.com/ivanovichtor-crypto/FeedBlocker/blob/master/gradle/libs.versions.toml) | Declared dependencies and versions. |
| [`PrefsHelper.kt`](https://github.com/ivanovichtor-crypto/FeedBlocker/blob/master/app/src/main/java/com/example/feedblocker/PrefsHelper.kt) and [`ScreenTimeCounter.kt`](https://github.com/ivanovichtor-crypto/FeedBlocker/blob/master/app/src/main/java/com/example/feedblocker/ScreenTimeCounter.kt) | What the app stores locally. |

Reading the code yourself, or asking an independent developer or security researcher to do so, is the most direct way to verify these privacy statements. Open source makes the behaviour inspectable; it is not by itself a security guarantee.

### Independent verification

Independent analysis is welcome. You can, for example, examine an APK with [Exodus Privacy](https://exodus-privacy.eu.org/en/), which reports the permissions and trackers it detects, or with [MobSF](https://github.com/MobSF/Mobile-Security-Framework-MobSF), a framework for static and dynamic mobile-app analysis.

These are possible ways to check the app, not audits that FeedBlocker has completed. FeedBlocker does not claim to have passed either tool, and no third-party security audit or certification is claimed. If you find a discrepancy between this documentation and the code, please open an [Issue](https://github.com/ivanovichtor-crypto/FeedBlocker/issues).

## Безопасность и конфиденциальность

В этом разделе описана FeedBlocker 1.5 в том виде, в каком она реализована в этом репозитории. Он объясняет, что разрешение AccessibilityService позволяет в Android, что FeedBlocker делает на самом деле и где это можно проверить по исходному коду. Это не аттестация безопасности.

### Зачем FeedBlocker нужен AccessibilityService

Задача FeedBlocker — распознать конкретный экран (ленту «Рекомендации» в TikTok или плеер YouTube Shorts) и сразу выйти из него. Статистика использования приложений в Android показывает, какое приложение находится на переднем плане и как долго, но не сообщает, какая вкладка или экран открыты. Поэтому FeedBlocker приходится проверять элементы интерфейса на экране; для этого используется AccessibilityService — штатный API Android.

Такой подход оставляет остальные функции TikTok и YouTube доступными. FeedBlocker не блокирует и не заменяет эти приложения, а срабатывает, только когда проверка интерфейса находит признаки ленты. При этом Android не ограничивает AccessibilityService только лентами рекомендаций: разрешение и конфигурация допускают доступ к содержимому окон, а распознавание основано на совпадениях. Область работы FeedBlocker сужают фильтр пакетов и код, описанный ниже.

### Как используется AccessibilityService

- **Целевые приложения.** События запрашиваются только для основного пакета TikTok (`com.zhiliaoapp.musically`) и основного пакета YouTube (`com.google.android.youtube`). Они указаны в конфигурации сервиса и дополнительно проверяются в коде. События других пакетов игнорируются. Варианты вроде TikTok Lite не охватываются.
- **События.** `TYPE_WINDOW_STATE_CHANGED`, `TYPE_WINDOW_CONTENT_CHANGED` и `TYPE_VIEW_SCROLLED` — изменение состояния окна и его содержимого, а также прокрутка.
- **Информация об интерфейсе.** В сервисе включён доступ к содержимому окна (`canRetrieveWindowContent`). По подходящему событию он получает `rootInActiveWindow` — дерево узлов доступности активного окна — и ищет в нём по тексту и по view ID. Скриншоты не делаются, API захвата экрана не используется. В конфигурации также включён `flagRetrieveInteractiveWindows`, но код не вызывает `getWindows()` и читает только активное окно.
- **Что ищется.** В TikTok — русские подписи «Рекомендации» и «Друзья» и несколько view ID TikTok. В YouTube — view ID `reel_player_page_container`. Это заданные в коде метки интерфейса; сервис лишь сопоставляет их и не анализирует смысл текста.
- **Что происходит.** Если в TikTok есть «Рекомендации», сервис пытается нажать вкладку «Друзья»; если это не удалось, он выполняет системное действие «Назад». Если найден контейнер Shorts в YouTube, он выполняет «Назад». Других действий управления нет.
- **Область проверки.** Проверка идёт по дереву доступности активного окна TikTok или YouTube, а не только по отдельно распознанному экрану ленты. Те же проверки работают по всему приложению, поэтому такая же подпись или ID в другом элементе — например, слово «Рекомендации» в сообщении — тоже может совпасть. Дерево не сохраняется.

### Какие данные обрабатываются и хранятся

У FeedBlocker нет аккаунта, сервера, а также SDK аналитики, рекламы или трекинга.

- **Обработка только на устройстве.** Информация об интерфейсе — текст и структура узлов, view ID, имя пакета и тип события — используется в памяти сервиса, чтобы решить, нажать ли элемент или вернуться назад. Она не используется для рекламы, профилирования или аналитики.
- **Что не сохраняется.** Дерево узлов и текст не записываются в хранилище приложения, настройки, файлы или базу данных. Приложение не делает и не сохраняет скриншоты.
- **Что не передаётся.** В объединённом манифесте нет разрешения `INTERNET` и доступа к состоянию сети; среди объявленных зависимостей нет SDK аналитики, рекламы, сетевых библиотек или трекинга; в коде приложения нет HTTP-, сокетных вызовов и WebView. В этой сборке отсутствует канал для отправки информации об интерфейсе за пределы устройства.
- **Журнал.** Сервис пишет в системный журнал Android (Logcat) короткие служебные сообщения: фиксированные строки о запуске, остановке и срабатывании, а не текст с проверяемого экрана. Только в отладочной сборке при медленной обработке дополнительно записываются имя пакета, тип события и длительность.
- **Что хранится локально.** Два приватных файла `SharedPreferences` приложения:
  - `feed_blocker_prefs` — `pause_until`, время окончания текущей пятиминутной паузы.
  - `screen_time_prefs` — четыре числовых счётчика и четыре ключа периода (локальные день, ISO-неделя, месяц, год) для показателя «Оценка использования ленты» за день/неделю/месяц/год. При успешной выдаче временного доступа счётчик увеличивается на выданную продолжительность (обычно 5 минут или меньше, если остаток дневного бюджета меньше 5 минут). Он не измеряет фактическое время просмотра.; он не записывает, что вы смотрели, и не измеряет фактическое время просмотра.
- **Резервное копирование Android.** В манифесте указано `allowBackup="true"` и не задано исключений для резервного копирования, поэтому Android может включить эти два файла настроек в резервную копию устройства, если резервное копирование у вас включено. Это функция операционной системы, а не передача данных по сети самим FeedBlocker; информации об интерфейсе в этих файлах нет.

**Разрешения.** Исходный манифест объявляет только:

| Разрешение | Зачем нужно |
|---|---|
| `POST_NOTIFICATIONS` | Постоянное уведомление о защите и действие «пауза на 5 минут». |
| `RECEIVE_BOOT_COMPLETED` | Восстановление этого уведомления после перезагрузки. |

Сервис доступности защищён атрибутом `android:permission="android.permission.BIND_ACCESSIBILITY_SERVICE"`. Это разрешение уровня сервиса: привязаться к нему может только Android (или компонент с этим разрешением). Это не обычное разрешение, которое выдаётся приложению; сервис включается вами в системных настройках доступности. В объединённый манифест также попадает `com.example.feedblocker.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` — разрешение уровня signature, которое AndroidX создаёт для внутреннего использования; вы его не предоставляете.

Разрешений `INTERNET`, `ACCESS_NETWORK_STATE`, `SYSTEM_ALERT_WINDOW` и `FOREGROUND_SERVICE` нет. Аккаунт и подключение к интернету для работы FeedBlocker не нужны.

### Открытый исходный код

Полный исходный код открыт: [github.com/ivanovichtor-crypto/FeedBlocker](https://github.com/ivanovichtor-crypto/FeedBlocker). Любой желающий может изучить реализацию AccessibilityService и сверить с ней утверждения выше. Наиболее важные файлы:

| Файл | Что показывает |
|---|---|
| [`FeedBlockerAccessibilityService.kt`](https://github.com/ivanovichtor-crypto/FeedBlocker/blob/master/app/src/main/java/com/example/feedblocker/FeedBlockerAccessibilityService.kt) | События, что именно читает сервис и как он реагирует. |
| [`accessibility_service_config.xml`](https://github.com/ivanovichtor-crypto/FeedBlocker/blob/master/app/src/main/res/xml/accessibility_service_config.xml) | Целевые пакеты, типы событий и возможности сервиса. |
| [`AndroidManifest.xml`](https://github.com/ivanovichtor-crypto/FeedBlocker/blob/master/app/src/main/AndroidManifest.xml) | Объявленные разрешения и компоненты. |
| [`app/build.gradle.kts`](https://github.com/ivanovichtor-crypto/FeedBlocker/blob/master/app/build.gradle.kts) и [`gradle/libs.versions.toml`](https://github.com/ivanovichtor-crypto/FeedBlocker/blob/master/gradle/libs.versions.toml) | Объявленные зависимости и версии. |
| [`PrefsHelper.kt`](https://github.com/ivanovichtor-crypto/FeedBlocker/blob/master/app/src/main/java/com/example/feedblocker/PrefsHelper.kt) и [`ScreenTimeCounter.kt`](https://github.com/ivanovichtor-crypto/FeedBlocker/blob/master/app/src/main/java/com/example/feedblocker/ScreenTimeCounter.kt) | Какие данные приложение хранит локально. |

Самостоятельное чтение кода или обращение к независимому разработчику либо специалисту по безопасности — самый прямой способ проверить эти утверждения о приватности. Открытый код делает поведение доступным для проверки, но сам по себе не гарантирует безопасность.

### Независимая проверка

Независимый анализ приветствуется. Например, APK можно проверить через [Exodus Privacy](https://exodus-privacy.eu.org/en/) — инструмент показывает обнаруженные разрешения и трекеры, — или через [MobSF](https://github.com/MobSF/Mobile-Security-Framework-MobSF), фреймворк для статического и динамического анализа мобильных приложений.

Это возможные способы проверки, а не проведённые аудиты FeedBlocker. FeedBlocker не заявляет, что успешно прошёл Exodus Privacy или MobSF; сторонний аудит и сертификация также не заявляются. Если вы найдёте расхождение между этой документацией и кодом, пожалуйста, создайте [Issue](https://github.com/ivanovichtor-crypto/FeedBlocker/issues).

## What happens after a reboot

Android automatically re-binds an AccessibilityService that was already enabled in system settings — the app doesn't need to do anything for that. The only thing that doesn't survive a reboot is the ongoing notification (it's a regular notification, not tied to a foreground service), so `BootReceiver` quietly re-shows it if protection should be active. It never opens `MainActivity` on boot.

## Features

- Blocks the "For You" feed in TikTok
- Blocks YouTube Shorts
- 5-minute pause, from the app or from the notification; it always ends by itself (no "resume" button)
- Estimated feed usage (day / week / month / year) — each 5-minute pause adds exactly 5 minutes; it does not measure actual viewing time
- Simple, minimal interface, light and dark theme
- No internet permission, analytics, advertising or tracking SDKs

## Installation

1. Go to the [Releases](../../releases) section
2. Download the latest `.apk` file
3. Install it manually (you may need to allow "Install from unknown sources" for your file manager/browser)
4. Open the app and tap the **i** button for a step-by-step guide
5. Enable the Accessibility service and, if prompted, remove battery restrictions (especially important on Xiaomi/MIUI/HyperOS, Huawei, Oppo)

## Tech stack

- Kotlin
- Jetpack Compose (Material 3)
- AccessibilityService API
- No third-party dependencies beyond AndroidX/Compose — no networking, advertising or analytics SDKs

## Building from source

```bash
git clone https://github.com/ivanovichtor-crypto/FeedBlocker.git
cd FeedBlocker
./gradlew assembleDebug
```

Requires JDK 17+ and the Android SDK (`compileSdk 36`, `minSdk 26`). Gradle will pull dependencies from Google's and Maven Central's repositories on first run.

## Known limitations

- Detection is based on matching visible text ("Рекомендации", "Друзья") and view IDs, so it currently expects the TikTok/YouTube UI language and layout it was built against; if TikTok/YouTube ship a redesign or a different locale's wording, blocking may stop working until the app is updated.
- Some OEM battery managers (MIUI, EMUI, ColorOS, etc.) can still kill the accessibility service in the background regardless of in-app settings; the app can only point you to the right system screen, not force the OS to comply.

## Feedback

Found a bug, or did blocking stop working after a TikTok/YouTube update? Open an [Issue](../../issues) — I'll try to look into it.

## License

Open source — feel free to use, study, and suggest improvements.
