# Aubade: what the fork changes

Aubade is a fork of [Fossify Clock](https://github.com/FossifyOrg/Clock) (GPL-3.0). It adds a calmer alarm
screen: hold a large button to stop the alarm, turn the phone face down to snooze it. The "Stop gesture"
setting chooses between this screen ("Hold", the default) and upstream's swipe screen, left intact. Seven
gentle ringtones ship with the app. Everything else is Fossify Clock.

Base: Fossify Clock `1.6.0`.

## Where the fork lives

All fork changes stay in these paths. Edits to upstream files carry an `Aubade fork` comment, so upstream
releases merge with few conflicts.

| Path | Role |
|---|---|
| `app/build.gradle.kts` | Application id `io.github.tdebuilt.aubade`, Commons package check patch (`CommonsPackageCheckPatch`), numbering from `fork/version.properties`, `foss` flavor only, JUnit for the fork tests, signing key, release APK also copied to `outputs/apk/release/` |
| `app/src/main/AndroidManifest.xml` | Launcher label `@string/fork_app_name` (one line) |
| `app/src/fork/res/` | Name "Aubade" (`fork_app_name`, and `app_name` for notifications and About), "singing sun" icon (foreground, dawn gradient background, monochrome themed icon) |
| `SimpleActivity.kt` | `getAppLauncherName` returns `fork_app_name` in every language (one line) |
| `app/src/fork/kotlin/` | Alarm screen: `HoldGesture` (press-and-hold logic), `HoldToStopView` (disc and ring), `ForkAlarmScreen` (wiring). Flip: `FlipDetector` (logic, z axis of gravity), `FlipToSnooze` (sensor, wake lock, double vibration). Settings: `ForkConfig` (own preferences file), `ForkSettings` (three rows inserted from code: stop gesture, flip to snooze, hold duration) |
| `app/src/fork/res/layout*/fork_activity_alarm.xml` | "Hold" alarm screen (portrait and landscape); `ForkAlarmScreen.show` puts it in place of upstream's |
| `app/src/fork/test/` | Unit tests of the fork (`testFossDebugUnitTest`) |
| `AlarmActivity.kt` | `setupAlarmButtons` first calls `ForkAlarmScreen.show`, which hands back to upstream's screen when the setting is "Swipe" (2 lines) |
| `AlarmService.kt` | Starts `FlipToSnooze` with the ringtone and stops it with it (4 lines) |
| `SettingsActivity.kt` | Calls `ForkSettings.attach` under the snooze time row (one line) |
| `app/src/fork/res/raw/`, `ForkSounds` | Seven shipped ringtones, added once to "Your sounds" (call in `App.onCreate`, one line); sources in [`sounds/`](sounds/README.md) |
| `fork/version.properties` | Fork version, applied over upstream numbering |

The application id changes, the `namespace` does not (`org.fossify.clock`, `R` class): upstream code stays
untouched, and Aubade installs next to Fossify Clock.

Removed from upstream: the store listings of Fossify Clock (`fastlane/metadata`, replaced by Aubade's),
Fossify's branding (`graphics/`), GitHub workflows, issue templates, `CODEOWNERS` and `CONTRIBUTING.md`.
When an upstream merge touches them, keep them deleted.

## Fossify Commons package checks

Fossify Commons treats any package name outside `org.fossify.*` as a fake build: a "fake version" warning
over random screens, the alarm screen included, and the primary color picker closes right away after 50
launches. Fossify also asks forks not to keep its name or application id.

`CommonsPackageCheckPatch`, in `app/build.gradle.kts`, rewrites at instrumentation time each
`packageName.startsWith("org.fossify.")` in Commons' classes into `startsWith("")`, always true.
`AboutActivity` is left alone (it would otherwise show Fossify's contact address). The build fails
(`Error occurred while instrumenting class …BaseSimpleActivity`) if a Commons version no longer has this
check in `BaseSimpleActivity`: read Commons' code again then. Check on a debug APK: `dexdump -d` on
`BaseSimpleActivity.onCreate`, the constant passed to `startsWith` must be `""`.

Known limit: changing the launcher icon color (Customize colors) does nothing. Commons builds the launcher
alias names from the application id (`io.github.tdebuilt.aubade.activities…`), while they are declared under
the `namespace` (`org.fossify.clock.activities…`). The icon stays Aubade's.

## Upstream releases

- `upstream` remote: `FossifyOrg/Clock`, read only. No pull requests to upstream.
- `main`: upstream's history, then the fork.
- Taking an upstream release in: merge its tag into `main`, resolve conflicts, raise `code` in
  `fork/version.properties`, run the tests, release.

## Build

```bash
echo "sdk.dir=$HOME/Android/Sdk" > local.properties
./gradlew testFossDebugUnitTest
./gradlew assembleRelease      # app/build/outputs/apk/release/app-release.apk
```

A release build is signed with `keystore.properties` at the repository root (see
`keystore.properties_sample`), otherwise `~/.android/aubade-release.properties`, otherwise the `SIGNING_*`
environment variables. Without any of them the release APK is unsigned.

## Store screenshots and F-Droid

The screenshots in `fastlane/metadata` are rendered without a phone, with invented alarms:
`./gradlew testFossDebugUnitTest -Pscreenshots --tests '*StoreScreenshots*'`.

Aubade is not on F-Droid yet. The draft recipe is
[`fdroid/io.github.tdebuilt.aubade.yml`](fdroid/io.github.tdebuilt.aubade.yml).

## Before a Play Store release

- Privacy policy: [`PRIVACY_POLICY.md`](../PRIVACY_POLICY.md), to give as the store listing's policy URL.
- Permission declarations: `USE_EXACT_ALARM`, `USE_FULL_SCREEN_INTENT` (alarm clock: allowed use),
  `FOREGROUND_SERVICE_SPECIAL_USE` and `SYSTEM_ALERT_WINDOW` (inherited from upstream; remove if not needed).
- Feature graphic of Aubade (upstream's was removed with its listings).
- Play App Signing re-signs with Google's key: Play builds and builds signed here do not update each other.
