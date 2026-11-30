# BookTracker

BookTracker is an offline-first Android reading journal built with Kotlin and Jetpack Compose. It helps you organize a personal library, track reading progress and sessions, capture notes and quotes, set reading goals, receive daily reminders, and keep a compact reading overview on the home screen.

<p align="center">
  <img src="docs/Reading_library_page.jpg" alt="BookTracker library screen" width="280">
  <img src="docs/Stats_Overview_Page.jpg" alt="BookTracker reading insights overview" width="280">
  <img src="docs/Widget.jpg" alt="BookTracker Android widget" width="280">
</p>

## Highlights

- Manage books across **Want to Read**, **Currently Reading**, and **Completed** shelves
- Search by title, author, or genre
- Update page progress manually or with a focused reading timer
- Add cover colors or cover image URLs
- Record ratings, start dates, finish dates, reading sessions, notes, and quotes
- View streaks, completion totals, pages read, minutes read, and a 12-month activity heatmap
- Configure yearly, daily-page, and daily-minute goals
- Schedule a daily reading reminder
- Add a responsive Jetpack Glance home-screen widget
- Export and restore library data as JSON
- Work completely offline with Room and local preferences
- Automatically update the widget after data changes

## Screenshots

### Library

The library uses swipeable reading shelves, search, cover cards, quick progress updates, editing, and completion actions.

<img src="docs/Reading_library_page.jpg" alt="Library screen with reading shelves" width="360">

### Reading insights

The overview brings streaks and key reading totals together with today's progress and the yearly goal.

<img src="docs/Stats_Overview_Page.jpg" alt="Reading insights overview" width="360">

### Activity map

The activity view shows daily page activity across the last year as a GitHub-style heatmap.

<img src="docs/Stats_Overview_Activity_Map.jpg" alt="Reading activity heatmap" width="360">

### Goals and reminders

Set yearly and daily targets, then schedule a local reminder for a chosen time.

<img src="docs/Stats_Goal_Page.jpg" alt="Reading goals and daily reminder settings" width="360">

### Home-screen widget

The Glance widget adapts to compact, medium, expanded, and tall Android widget sizes.

<img src="docs/Widget.jpg" alt="BookTracker home-screen widget" width="360">

## Core Features

### Library management

- Three reading statuses: **Want to Read**, **Currently Reading**, and **Completed**
- Live search over title, author, and genre
- Add, edit, delete, and mark books as complete
- Track current page against total pages
- Select a cover color or provide a cover image URI
- Quick-add page controls on library cards

### Reading details

- Dedicated book detail view
- Progress ring and custom page updates
- Quick page increments
- Reading timer that logs duration and pages
- Session history for each book
- Separate note and quote collections
- Optional tags and page numbers for marginalia
- Half-step ratings

### Statistics and goals

- Current reading streak
- Completed and total book counts
- Total pages and reading time
- Today's page and minute progress
- Reading activity from the previous 12 months
- Yearly book target
- Daily pages and minutes targets
- JSON export and import through Android's Storage Access Framework

### Widget and notifications

- Streak, daily progress, current book, weekly activity, and reading progress in responsive widget layouts
- Widget taps open stats or the current book
- Daily reminder scheduling through `AlarmManager`
- Reminder re-arming on boot, time changes, timezone changes, and package replacement
- Android 13+ notification permission handling

## Tech Stack

| Area | Technology |
|---|---|
| Language | Kotlin 2.0.21 |
| UI | Jetpack Compose / Material 3 |
| Architecture | MVVM with repositories and dependency container |
| Navigation | Jetpack Navigation Compose |
| Database | Room 2.6.1 with WAL mode |
| Preferences | Jetpack DataStore Preferences |
| Async | Kotlin Coroutines and Flow |
| Images | Coil Compose |
| Widget | Jetpack Glance App Widget |
| Background work | WorkManager |
| Serialization | Kotlin Serialization |
| Build | Gradle Kotlin DSL, Android Gradle Plugin 8.7.3 |
| Minimum Android | API 26 (Android 8.0) |
| Target Android | API 35 |
| Java compatibility | Java 17 |

## Project Structure

```text
app/src/main/java/com/openshelf/booktracker/
├── data/
│   ├── backup/                 # JSON backup payload models
│   ├── local/
│   │   ├── dao/                # Room data access objects
│   │   ├── database/           # Room database definition
│   │   └── entity/             # Book, session, and note entities
│   └── repository/             # Book and preferences repositories
├── di/                         # Application dependency container
├── notifications/              # Reminder scheduling and notification receiver
├── ui/
│   ├── components/             # Reusable Compose components
│   ├── navigation/             # Navigation routes and bottom bar
│   ├── screens/                # Library, detail, and stats screens
│   └── theme/                  # Material theme, colors, and typography
├── util/                       # Image utilities and ViewModel factory
└── widget/                     # Glance widget and widget update worker

docs/                           # Project screenshots
```

## Requirements

- Android Studio with Android SDK 35
- JDK 17
- An Android 8.0+ device or emulator
- Android SDK location configured in `local.properties` or the Android Studio SDK manager

## Getting Started

1. Clone or open the repository in Android Studio.

```bash
git clone <your-repository-url>
cd BookTracker
```

2. Open the project and let Gradle sync.

3. Verify that Android SDK 35 is available.

4. Run the app on a device or emulator:

```bash
./gradlew assembleDebug
./gradlew installDebug
```

Alternatively, select **Run > Run 'app'** in Android Studio.

## Debug Builds

Debug builds seed a few sample books the first time the database is empty. This seeding is disabled in release builds.

The sample title list includes:

- The Pragmatic Programmer
- Atomic Habits
- Deep Work

## Data and Storage

BookTracker is local-first and does not require an account or remote API.

- Books, reading sessions, and notes are stored in Room database `booktracker.db`
- Reading goals and reminder settings are stored in DataStore preferences
- Backup files contain books, reading sessions, and notes as JSON
- Deleting a book cascades to its reading sessions and notes
- Cover URIs and cover colors are stored locally with the book record

## Backup and Restore

1. Open **Stats**.
2. Tap the overflow menu.
3. Choose **Export backup** to save a JSON file.
4. Choose **Import backup** to replace current database content from a JSON file.

The backup payload includes a schema version and exported timestamp. Import validates enum values and date fields before restoring supported records.

## Release Build

The release build enables code shrinking and resource shrinking. Signing configuration is read from environment variables or Gradle properties.

Set credentials outside source control, for example:

```bash
export RELEASE_STORE_FILE=/absolute/path/to/booktracker-release.jks
export RELEASE_STORE_PASSWORD='your-store-password'
export RELEASE_KEY_ALIAS='your-key-alias'
export RELEASE_KEY_PASSWORD='your-key-password'

./gradlew assembleRelease
```

The release APK or AAB will be created in:

- `app/build/outputs/apk/release/`
- `app/build/outputs/bundle/release/`

Do not commit keystores or signing passwords. The repository ignores `.jks`, `.keystore`, `gradle.properties`, and `.p12` files.

## Widget

After installing or rebuilding the app:

1. Long-press an empty area on the Android home screen.
2. Open **Widgets**.
3. Add **Reading Insight**.
4. Resize the widget to switch between compact and expanded layouts.

Widget content refreshes after book, session, or note writes and can also be refreshed by the app's update worker.

## Permissions

| Permission | Purpose |
|---|---|
| `POST_NOTIFICATIONS` | Show the optional daily reading reminder on Android 13+ |
| `RECEIVE_BOOT_COMPLETED` | Re-arm reminders after a device reboot |
| `SCHEDULE_EXACT_ALARM` | Schedule reminder delivery near the selected local time |

The app requests notification permission at launch on Android 13 and newer. Backups use system document pickers and do not require broad storage permissions.

## Development Commands

```bash
# Debug APK
./gradlew assembleDebug

# Release APK
./gradlew assembleRelease

# Lint checks
./gradlew lint

# Clean build outputs
./gradlew clean

# Inspect Gradle tasks
./gradlew tasks
```

There are currently no checked-in unit or instrumented test source sets. The project is ready for tests under:

- `app/src/test/` for local JVM tests
- `app/src/androidTest/` for instrumented Android tests

## Architecture Overview

```text
Compose Screen
      │ collectAsStateWithLifecycle
      ▼
ViewModel
      │ coroutines / Flow
      ▼
Repository
      ├── Room DAOs ── Room database
      └── DataStore ── user preferences

Repository data changes
      │ callback
      ▼
WidgetUpdateWorker
      │
      ▼
Glance widget refresh
```

The app follows an offline-first MVVM structure. Screens observe state flows, ViewModels coordinate repository operations, and repositories provide a typed boundary over Room and DataStore. The application container creates repositories once and shares them through ViewModel factories.

## Contributing

1. Create a branch for your change.
2. Keep UI, ViewModel, repository, and database responsibilities separate.
3. Use Kotlin coroutines and Flow for asynchronous work.
4. Add or update Compose components when changing shared UI.
5. Run `./gradlew assembleDebug` and `./gradlew lint` before submitting.
6. Do not include keystores, passwords, API keys, or machine-specific SDK paths.

## Version

- Current version: **1.5.2**
- Version code: **7**

## License

No license file is currently included. Add an explicit license before redistributing the project publicly.
