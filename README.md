# Ihsan (إحسان)

An Islamic companion app for Android, built natively with Kotlin and Jetpack Compose.

> **Status:** under active development.

## Features

- **Prayer** — location-based prayer times (Adhan library), Qibla direction, prayer journal and reminders.
- **Quran** — surah list, reader, audio playback (Media3) and memorization tracking.
- **Daily worship** — azkar, duas, hadith, the Names of Allah, tasbih counter, fasting and Ramadan tools, Islamic calendar.
- **Learning content** — episode-based learning sections with favorites, watch-later lists and search.
- **Ihsan** — charity and help-request flows.
- **App-wide** — onboarding, global search, statistics, profile, Arabic RTL interface, light and dark themes.

## Tech stack

| Area | Libraries |
|---|---|
| Language & UI | Kotlin 2.1 · Jetpack Compose (BOM 2024.12) · Material 3 · Navigation Compose |
| Async & state | Coroutines · StateFlow |
| Data | Room · DataStore · kotlinx.serialization |
| Dependency injection | Koin |
| Platform | WorkManager · Media3 · Play Services Location · Coil |
| Testing | JUnit · MockK · kotlinx-coroutines-test |

## Architecture

```
app/            → entry point, navigation, dependency-injection setup
feature/        → app features, each split into data / domain / presentation
designsystem/   → shared theme, design tokens and Compose components
```

- Unidirectional data flow: ViewModels expose `StateFlow` UI state, and screens render it.
- Repositories live in `data`, use cases in `domain`, and dependencies are provided with Koin.

## Testing and CI

- About 200 unit-test files, including architecture checks and database-migration tests.
- A [GitHub Actions workflow](.github/workflows/android-quality.yml) is set up to build the debug app, build an R8-minified release, and run the unit tests on pushes to `main` and on pull requests.

## Getting started

Requirements: Android Studio, JDK 17, Android SDK 35 (min SDK 25).

```bash
./gradlew :app:assembleDebug
```

## Screenshots

_Coming soon._

## Author

**Molham Alnaeb** — [Portfolio](https://ahmadmol.github.io/molham_portfolio/) · [LinkedIn](https://linkedin.com/in/ahmad-molham-alnaeb)
