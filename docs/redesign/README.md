# FeedBlocker — a quieter way to take back time

FeedBlocker 1.5 is a single-activity Compose app. Its home screen, its full-screen setup guide and its status notifications now share one visual system. There is no new app flow or backend: the original service, time accounting, five-minute pause and system permission destinations remain in place.

## The redesign in one view

| Shipped home, Russian | Temporary access | Shipped home, English |
|---|---|---|
| ![Russian home screen in dark theme](screenshots/home-ru-dark.png) | ![Temporary access countdown](screenshots/home-paused.png) | ![English home screen in light theme](screenshots/home-en-light.png) |

The [screenshot gallery](gallery.png) shows the working UI in both languages and themes, zero usage, small and landscape viewports, 160% font scaling, the setup guide and proposed budget states.

## What existed, and what changed

| Existing surface | Audit finding | Redesign |
|---|---|---|
| `MainActivity` → `MainScreen.kt` | One vertically stretched column; stats card centred in leftover space; primary control pinned at the bottom. Activity knew whether the service was enabled, but the screen did not receive it. | Scrollable, inset-aware, centred column with a 624dp maximum width. Pass the existing state as `ProtectionState`; show active, paused and off separately. No new toggle or permission bypass. |
| Screen-time “card” | Today, week, month and year are four independent running totals in `ScreenTimeCounter`. The values are incremented by fixed five-minute allowances, not stopwatch measurements or daily history. | A single “feed time” ledger. Today is the display number; the other intervals are labelled horizontal measures on the same 0–50-hour linear window, not normalised bars or invented goals. The five-minute accounting rule is explained next to the figure. |
| Setup help dialog | One card with five dense steps and three action buttons inside a modest dialog. | `SetupGuide.kt`: a full-height setup workspace, readable numbered steps, manufacturer-specific hint inside step five, a persistent single scroll container and the same three permission/settings destinations. |
| Existing five-minute pause | One call to `PauseController.start` both starts the pause and adds five minutes to all counters; it cannot be extended or ended manually. | One high-contrast mint action with intent and duration split into two lines. Active access becomes a warm-amber progress panel with a live countdown and an explicit automatic-return note. No cancel or extra time control exists. No pause logic was touched. |
| Notifications | UI copy was hardcoded Russian inside the service-adjacent notification helper. | Same channel ID, notification ID, actions and scheduling. Only the human-facing title, body, action and channel copy moved to string resources in Russian and English. |
| System permission and OEM screens | Intents owned by Android/OEMs; the old guide linked to them. `AutoStartHelper` also returned localized Russian prose and used the default device locale for package matching. | Intents untouched. The helper now selects resources; manufacturer matching uses `Locale.ROOT`. UI translation is separate from the accessibility service's TikTok/YouTube recognition text. |

**Not present in the audited application:** a persisted daily budget, a budget editor, a confirmation flow, a manual lift of the day's lock, or per-day history. The redesign does not pretend any of those exist.

## Design decisions

### Time, with a scale you can read

The eye lands on three things in order: **is protection on → how much feed time today → when / how can I open the feed**. The protection strip uses dot plus wording, not colour alone. The time ledger is an editorial number, not a pie chart or synthetic streak. Actual weekly, monthly and yearly totals are visible alongside their proportional measures. A year can legitimately exceed the display window; the bar stops at 50h while its printed value continues to show the real total. A non-zero total never disappears just because it is small on that shared scale.

The interface says **feed time**, not device-wide screen time. The note beneath the total explicitly says that each feed opening counts as a five-minute allowance, in both languages. This is the least misleading presentation of the current data without changing its measurement.

### A real control hierarchy

The daily budget is a core promise of FeedBlocker, so its future place is on the home screen. In production it is a **non-interactive, clearly labelled “In development”** panel with no buttons, fields, switches, sliders, fake limit, or fake progress. A configured budget model exists only as an internal UI contract for previews; production `MainScreen` always renders `NotConfigured` and has no budget data parameter. The five-minute button uses the existing mint accent but is subordinate to the time ledger and upcoming budget. The paused state removes the action entirely because automatic expiry is real existing behaviour.

### Premium means restrained, not decorative

- **Palette.** Two semantic palettes share one structure. Deep green-black ink and soft mint for dark mode; warm paper, deep teal control and fine sage rules for light mode. Amber means temporary access, terracotta means protection off or exhausted, mint means an available control or healthy status. No rainbow progress states.
- **Type.** One family, Manrope, for Latin and Cyrillic. Four static weights (400, 500, 600, 720) derived from the OFL-licensed variable font because the variable weight API used here is still experimental on the current Compose release. Regular display numerals use tabular digits. All app type uses `sp`; contrast is built from size, weight and spacing. Small all-caps labels are used sparingly for orientation, not body copy.
- **Space.** 24dp page gutters; 8dp internal rhythm; 18–26dp between sections; 26dp card radius; 20dp for the primary control; inner padding 20–24dp. Corner radii have a purpose (surfaces, actions, status strips) rather than becoming a stack of rounded pill shapes.
- **Surfaces.** No drop shadows or gradient ornaments. One surface per layer, a 1dp rule where it helps define a boundary, and thin section rules inside the ledger. Most content is typography and space; brand leaf, help glyph, status dot and countdown wave are the only decoration.
- **Motion.** One subtle data-change animation on proportional measures (`FastOutSlowIn`, 650–800ms as bars enter), with the pause panel swapping immediately to avoid a misleading transient value/overlap. The one-second countdown already updates two semantic values: the visible clock and progress. Avoid animation on every tick; no decorative looping. System reduced-motion policy is not explicitly queried in this Compose version; movement is limited to a brief entrance transition and the essential countdown update.
- **Accessibility.** Controls are at least 48dp high; the mint access button and setup primary action are at least 56–80dp. Headings and status are grouped for screen readers; progress has a localized accessible value; time values are announced with words and units instead of raw digits. Colour is never the only state signal. At 160% text, the help control becomes an icon-only 56dp target with the same localized accessible name, preserving room for the whole wordmark; wordmark itself may scale down on very narrow viewports. Main content and all setup content scroll vertically. No confirmation is implied by a decorative element.

### Internationalization

`values/strings.xml` is Russian; `values-en/strings.xml` is English. They have the same 84 keys and matching format placeholders, including Russian plural categories for hours and minutes. Locale-sensitive countdown digits use `Locale.ROOT` to keep the clock format stable. Setup tomorrow/reset copy is intentionally day-based rather than a brittle hour countdown. English strings avoid assuming a particular sentence length fits on one line. Accessibility service descriptions are resources; recognition rules (`Рекомендации`, `Друзья`, YouTube view ID) were not edited and stay separate.

Manrope is licensed under SIL OFL 1.1; the license accompanies the APK at `assets/fonts/Manrope-OFL.txt`. No font, networking, chart, animation or UI-test dependency was added to the app's runtime dependency list.

## Planned daily budget: UI contract, not working behaviour

The previewed `BudgetPreview.Configured` model describes interface needs only:

| State | Intended presentation |
|---|---|
| No limit configured | Current shipped state: “In development”, with a clear explanation of the intended shared allowance. |
| Configured and healthy | Remaining time is the number; used, limit, progress and “Locked until tomorrow” are visible. Mint progress. |
| Nearly exhausted | Warning when at most five minutes **or** five percent remains, whichever comes first. Amber. |
| Exhausted | Zero remaining is never printed as a negative. Used/limit confirms the overspend if the allowance was exceeded. Terracotta presentation; no managed pause action is offered by the design contract in this state. |
| Next day | The budget returns to the full limit, is locked for the new day, and has an empty usage bar with explicit new-budget wording. It does not show yesterday's totals. |

The preview model deliberately does not implement budget scheduling, persistence, debit, reset or blocking. **Before enabling any configured state in production:** define a monotonic daily key using the same local-day semantics as the counter; persist limit and usage; atomically debit a shared allowance for full-feed entry and the existing `PauseController.start` action; reject a debit without a confirmed exception from the service; ensure pause expiry cannot roll over into an unrelated new-day balance; make the serverless data format backward compatible; and then write integration tests around midnight and interrupted clocks. Do not wire the preview directly to preferences.

## Code map

| File | Responsibility |
|---|---|
| `ui/MainScreen.kt` | Home composition, internal preview states, setup visibility. Production entry point has no budget state. |
| `ui/HomeSections.kt` | Masthead, protection strip, time ledger, budget UI states and access/paused control. `ProtectionState` and the preview-only budget contract live here. |
| `ui/SetupGuide.kt` | Modal wrapper and independently previewable content. Permission callbacks remain supplied by the activity. |
| `ui/FeedComponents.kt` | Reusable card, mark, glyph, status marker, wave and proportion bar. |
| `ui/FeedText.kt` | Locale-aware duration parts, compact form and spoken duration building blocks. No counter mutations. |
| `ui/theme/` | Semantic palettes, type scale, shapes, window bar contrast and spacing tokens. |
| `MainActivity.kt` | Only UI wiring changed: pass the state already read by the activity and use system chrome. Existing callbacks are preserved. |
| `AutoStartHelper.kt` | Existing OEM intent discovery untouched; only the manufacturer hint lookup became a resource selector. |
| `NotificationHelper.kt` | Existing notification mechanics untouched; copy comes from resources. |

## Verification and boundaries

- `:app:assembleDebug` completed; v2 signature validated with `apksigner`. Debug output is `app/build/outputs/apk/debug/FeedBlocker_v1.5.apk`.
- `:app:testDebugUnitTest`: **7 tests, 0 failures** (the original unit test plus six new presentation contract tests). They cover protection-state precedence, positive/negative countdowns, configured preview phases, invalid fixture inputs and arithmetic overflow boundaries. The original instrumented stub belongs to a separate test suite. No unit test claims to exercise the real accessibility service.
- `:app:lintDebug`: completed, no blocking errors. Remaining warnings are dependency/version and pre-existing resource/KTX advice. No baseline suppression was added.
- Resource validation: equal RU/EN key sets and identical placeholders; no mojibake in UI source. APK resource table inspected for the font resources and en/ru strings.
- **Rendered UI verification:** 16 real Compose previews were rendered with Google's Compose Preview Screenshot Testing renderer (`0.0.1-alpha16`) in a **scratch copy** using an isolated Gradle cache. That experimental plugin and test source were not added to the production build. Render checks covered 360dp normal, 320dp narrow, 640×330dp compact landscape and 160% font scaling, Russian/English, light/dark, active/paused/off protection, setup, and all four configured budget stages. Rendered PNGs are retained here. During this pass I found and fixed a corrupted English separator/encoding sequence, a clipped wordmark at 160%, a placeholder rendered literally on step five, and duplicated reset wording. The scratch harness is outside the delivered source and can be recreated using the same preview functions; no running emulator or phone is required by that harness. These are layout-engine renders, not Android device screenshots.
- **Device boundary:** the available AVD did not boot with hardware acceleration disabled, and this host lacks virtualization support; it was stopped. I could not confirm live permission screens, OEM auto-start destinations, notification taps, real accessibility blocking, rotation at runtime, or touch exploration on hardware. Callback wiring and intent targets were reviewed against the previous activity, not executed on device. The preview renderer also does not show system status bars. Use the debug APK on a physical device for release acceptance of those items.

### Reproduce the build checks

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug --offline --console=plain
```

The offline flag is used because this machine already had the project's dependencies cached; a clean checkout may resolve the unchanged declared dependencies from its normal repositories.
