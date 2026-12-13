# Aubade

[![Latest release](https://img.shields.io/github/v/release/tdebuilt/aubade)](https://github.com/tdebuilt/aubade/releases/latest)
[![License: GPL-3.0](https://img.shields.io/github/license/tdebuilt/aubade)](LICENSE)

A gentle Android alarm clock, easy to stop half asleep. Aubade is a fork of
[Fossify Clock](https://github.com/FossifyOrg/Clock) and keeps all of it: alarms, clock, stopwatch, timer
and widget, offline, without ads or tracking.

What Aubade adds:

- **Hold to stop**: a large round button stops the alarm when held, so a sleepy tap cannot dismiss it by
  mistake. Upstream's swipe screen is still available in the settings ("Stop gesture").
- **Turn over to snooze**: lay the phone face down and the alarm snoozes.
- **Seven gentle ringtones**: dawn chorus, brook, calm waves, rain and crickets (public domain
  recordings), music box, marimba and bells (original synths).

<p>
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" alt="Ringing alarm" width="180">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" alt="Alarms" width="180">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" alt="Clock" width="180">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5.png" alt="Settings" width="180">
</p>

## Install

Aubade needs Android 8.0 or later. It is not on Google Play or F-Droid: it is distributed as an APK in this
repository's [releases](https://github.com/tdebuilt/aubade/releases).

### With Obtainium (recommended, automatic updates)

[<img src="https://raw.githubusercontent.com/ImranR98/Obtainium/main/assets/graphics/badge_obtainium.png" alt="Get it on Obtainium" height="54">](https://apps.obtainium.imranr.dev/redirect.html?r=obtainium://add/https://github.com/tdebuilt/aubade)

1. Install [Obtainium](https://github.com/ImranR98/Obtainium).
2. Tap the badge above on your phone, or in Obtainium tap **Add app** and paste
   `https://github.com/tdebuilt/aubade`.
3. Tap **Install**. Obtainium then checks for new releases and offers updates.

To also receive release candidates (versions like `1.2.0-rc1`), turn on **Include prereleases** in the
app's settings in Obtainium.

### By hand

1. Open the [latest release](https://github.com/tdebuilt/aubade/releases/latest) on your phone and
   download `aubade-<version>.apk`.
2. Open the file. Android asks once to allow installs from your browser or file manager: allow it, then
   tap **Install**.
3. For an update, install the newer APK the same way: alarms and settings are kept.

### Check the APK (optional)

Every release is signed with the same key. Its SHA-256 certificate fingerprint is:

```
40:BA:C6:F0:47:21:58:F0:FE:0B:08:01:70:54:9E:74:F2:20:A3:7A:EF:28:E7:C5:B3:1B:ED:3A:78:0D:35:24
```

`apksigner verify --print-certs aubade-<version>.apk` prints it, and Obtainium or AppVerifier can compare
it. Android refuses an update signed with another key.

## First steps

- On first launch, allow **notifications**: Android needs them to ring alarms and show timers.
- Set an alarm in the **Alarm** tab, then pick its ringtone: Aubade's seven sounds are listed under
  **Your sounds**.
- In **Settings**, choose the **Stop gesture** (Hold or Swipe), whether **turning the phone over** snoozes
  the alarm, and how long to hold the button.
- If an alarm ever rings late, exclude Aubade from battery optimisation (Android settings → Apps →
  Aubade → Battery → Unrestricted); some phones stop background apps aggressively.

### Coming from Fossify Clock

Aubade installs next to Fossify Clock and does not share its data. To bring your alarms and timers over:
in Fossify Clock, **Settings → Export alarms and timers**; in Aubade, **Settings → Import alarms and
timers** and pick the exported file. Then turn off the alarms in Fossify Clock, or uninstall it, so they do
not ring twice.

## Privacy

Aubade has no internet permission: it collects nothing, has no account, no ads and no tracking. Alarms,
timers and settings stay on the phone. See [`PRIVACY_POLICY.md`](PRIVACY_POLICY.md).

## Build from source

See [`fork/README.md`](fork/README.md): what the fork changes, build, signing and upstream releases.

## License

GPL-3.0, like Fossify Clock: see [`LICENSE`](LICENSE). Fossify Clock © Fossify. Aubade changes © 2026
tdelix. Aubade is not affiliated with Fossify.

More from the same author: [github.com/tdebuilt](https://github.com/tdebuilt).
