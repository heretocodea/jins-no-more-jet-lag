# Jin's No-more-jet-lag for Android

Native Android app with the same light purple, cream, peach, and rose palette as the iOS app. Supports Android 8.0 (API 26) and newer. Built with Java 17, Android Gradle Plugin 8.7.3, Gradle 8.9, and Android SDK 35.

## Install the APK on a phone

1. Download `Jin-No-more-jet-lag-Android.apk` on your Android phone.
2. Open the downloaded file and follow Android's installation prompt. If prompted, allow installation from the download app you are using, then turn that allowance off afterward.
3. Open **Jin's No-more-jet-lag** from your launcher.

The supplied APK is a debug-signed testing build, not a Google Play release. Do not disable Play Protect. To publish the app, create your own release signing key and signed Android App Bundle using Android Studio. Never commit signing keys or passwords.

## Open and build in Android Studio

Open this `android` folder as the project, not the parent iOS folder. Let Android Studio sync Gradle and install SDK 35 if prompted. Select a phone or emulator and choose Run. Java 17 is recommended for the Gradle JDK.

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

On Windows, use `gradlew.bat`. The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

## Features

- Three native screens: My plan, Trips, and You.
- Search sample flights across 12 airports by route, departure date, and optional flight number.
- Enter real flight numbers, departure times, and arrival times manually in each airport's local time zone.
- Name and save multiple trips, switch plans, and delete with confirmation.
- Eight-day plans with two pre-departure days, arrival day, and five days after arrival.
- See bright light, see some light, avoid light, go to sleep, take a nap, and nap if you can.
- Expand advice cards for guidance.
- Independent caffeine and melatonin toggles, disabled by default.
- Customize normal bedtime, wake time, and early/balanced/late body-clock preference.
- Local persistence, configuration-change recovery for trip-entry drafts, and corrupt-data warnings.
- No accounts, analytics, internet permission, or app backups. Uninstalling removes local data.

## Boundaries

**Sample flight search is fictional, not live flight availability.** Sample flight numbers are DB 100, DB 101, and DB 102. Use your ticket to manually enter a real flight. The app supports one flight leg per trip and the 12 listed airports, not connections, return itineraries, or bookings.

**This is a wellness prototype, not a clinically validated treatment or an equivalent of Timeshifter's clinical algorithms.** Plans use a simple time-zone and routine-shifting heuristic. They cannot guarantee jet-lag relief or faster adaptation. Large shifts can take more than the five post-arrival days shown. Light guidance is for daylight and ordinary light, not light-box treatment.

Melatonin guidance is optional, contains no dose, and is intended only for adults who have discussed suitability and interactions with a clinician or pharmacist. Seek advice especially when pregnant, breastfeeding, managing a health condition, or taking medicines. Caffeine guidance ends at least eight hours before planned sleep. Never follow advice that conflicts with driving, airline instructions, adequate rest, or safe travel.

Arrival-day advice uses destination time for the whole day, including times before landing. Skip conflicting steps. Manual flight duration must be positive and at most 36 hours. Nonexistent DST ticket times are rejected; repeated fall-back times use the earlier offset. Preferences apply to every trip. Supplement and body-clock changes save immediately; sleep-time edits require Save.

## Validation

The APK builds with `assembleDebug`. The project includes 28 tests: 17 planning/model tests and 11 Robolectric Android Activity tests, including API 28 and API 35. Tests cover all advice kinds, time-zone direction, date-line crossings, half-hour offsets, DST gaps/repeats, every airport pair, sleep windows, caffeine cutoff, sample search, manual flight validation, trip creation, advice toggles, deletion confirmation, persistence, draft recovery, and corrupt storage.

Robolectric tests exercise the real `MainActivity` entry point and render native Android screens with its native graphics backend. These are framework tests, not a real-phone or emulator session. The emulator could not start in the build environment because hardware virtualization is unavailable. **Real-device installation, touch behavior, keyboard behavior, and performance remain unverified.**

The runtime uses only the Android framework. JUnit and Robolectric are test-only dependencies and are not included in the APK.
