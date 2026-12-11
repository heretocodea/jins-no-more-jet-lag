# Jin's No-more-jet-lag

A native SwiftUI jet-lag planning app for iPhone and iPad. iOS 17+, Xcode 15 or newer. No third-party app dependencies.

The app's display name and visible branding are **Jin's No-more-jet-lag**. Internal project, scheme, bundle identifiers, and storage keys retain `Daybreak` to preserve compatibility with existing saved trips.

## Android version

The native Android app is in [`android/`](android/). Open that folder in Android Studio. It supports Android 8.0+ and includes a Gradle wrapper, planning tests, and Android framework UI tests. See the [Android setup guide](android/README.md) for building and installing its APK.

## Run in Xcode

1. Open `Daybreak.xcodeproj` on a Mac.
2. Select the **Daybreak** scheme and an iPhone simulator.
3. Choose **Product → Run**.
4. For a physical device, choose your development team under **Signing & Capabilities** and change `com.example.Daybreak` to your own unique bundle identifier. Do the same for the test target if needed.
5. Choose **Product → Test** to run the included XCTest suite.

Command-line equivalent (choose a simulator installed on your Mac):

```sh
xcodebuild -project Daybreak.xcodeproj -scheme Daybreak \
  -destination 'platform=iOS Simulator,name=iPhone 16' test
```

## Features

- Light, native three-tab interface with purple accents, warm cream backgrounds, and peach, lavender, and rose highlights: My plan, Trips, and You.
- Search fictional sample flights by route, date, and optional flight number across 12 airports. Select a result and name your trip.
- Enter real flights manually using departure and arrival times in each airport's local time zone. Arrival dates and elapsed flight duration are validated.
- Save multiple trips, switch between their plans, and delete with confirmation.
- Eight-day plans: two days before departure, arrival day, and five days afterward.
- Expandable advice cards: **see bright light**, **see some light**, **avoid light**, **go to sleep**, **take a nap**, and **nap if you can**.
- Independent, opt-in caffeine and melatonin guidance. No supplement doses.
- Personalized usual bedtime, wake time, and early/balanced/late body-clock preference. Plans update when preferences change.
- Local persistence, no account, no analytics, and no network calls. Includes a UserDefaults privacy manifest.
- Dynamic Type-compatible layouts, VoiceOver labels, and scrollable content.

## Important boundaries

**Flight search is a demo catalog, not live flight availability.** Flight numbers and schedules are fictional and labeled throughout the app. Use manual entry with ticket information for real trips. To enable live search, replace `SampleFlights.search` with a licensed provider through a backend; do not embed provider secrets in the iOS app. This version supports one flight leg per trip, not connections or return itineraries. Airport selection is limited to the included 12 airports.

**This is a wellness prototype, not a clinically validated Timeshifter equivalent.** The planner uses a simple time-zone and routine-shifting heuristic, not a measured circadian phase-response model. It does not guarantee relief or faster adaptation. Large shifts can require more than the five post-arrival days shown. Light cards describe daylight/ordinary lighting, not light-box treatment.

Melatonin guidance is for adults who have discussed suitability with a clinician or pharmacist. It contains no dose recommendation. Caffeine is optional and ends at least eight hours before the scheduled next sleep window. People with medical conditions, pregnancy, medication interactions, or sensitivity to light should seek appropriate advice. Never follow advice that conflicts with safe travel, driving, airline instructions, or adequate rest. The arrival-day plan uses destination time for the entire day and may include times before landing; skip conflicting steps.

All preferences apply globally to saved trips. Sleep-time edits require Save; supplement and chronotype changes save immediately. Data lives in the app's UserDefaults container and may participate in the device's normal backups. No reminders, HealthKit integration, booking, or server are included.

## Architecture

| File | Role |
| --- | --- |
| `Models.swift` | Codable trips, flights, preferences, and local-time helpers |
| `Planner.swift` | Deterministic advice generation and sample flight catalog |
| `Store.swift` | Observable state and local persistence |
| `RootView.swift` | Daily plan, expandable cards, and trip management |
| `AddTripView.swift` | Flight search, manual entry, and trip creation |
| `PreferencesView.swift` | Sleep rhythm, advice toggles, and safety information |
| `Theme.swift` | Colors and shared native components |

## Validation

The project was created in a Linux environment without Swift, Xcode, or an iOS simulator. All 9 Swift files passed tree-sitter grammar parsing. All 48 Xcode project objects and source references, shared scheme XML, privacy manifest, asset catalogs, and the opaque 1024 × 1024 app icon passed structural checks. These checks are not Swift type checking. **Compilation, execution of the 17 XCTest tests, and real UI behavior must be verified on a Mac**.

The light-theme update passed grammar parsing for all five changed Swift files, theme-reference checks, icon checks, and whitespace checks. Fifteen explicit text/icon and background color pairs passed a 4.5:1 contrast check; the lowest measured ratio was 4.71:1. Simulator appearance and interaction testing remain unverified.

The XCTest target covers route direction, half-hour offsets, different DST dates, date-line crossings, plan dates and zones, all advice categories, independent toggles, overnight and daytime sleep, all airport pairs, caffeine cutoff, chronotype changes, spring-forward time resolution, sample search, persistence, deletion, and corrupt storage.

### Simulator acceptance checklist

- Fresh install → Plan your first trip → search JFK to LHR → select DB 100 → name trip → Create my plan.
- Confirm all eight day buttons change the date and local time-zone label. Expand every kind of advice card.
- In You, enable caffeine only, then melatonin only, then both. Verify the cards reflect each state.
- Save a different valid sleep schedule and body-clock preference. Confirm plan times change. Invalid sleep windows must not save.
- Add a real manual flight with arrival in another time zone. Try same airport, missing number, arrival before departure, and over-36-hour duration.
- Search an unknown sample flight number and verify the empty state. Change route/date after searching and verify old results clear.
- Add a second trip, switch plans from My plan and Trips, force quit, and reopen to verify persistence.
- Cancel deletion, then confirm it. Remove the final trip and verify the welcome state returns.
- Test large text, VoiceOver, landscape, iPad, and an international date-line trip.
- Verify the light theme on all three tabs, trip-entry sheets, pickers, selected day buttons, and expanded advice cards. Device dark mode must not change the app's light appearance.
