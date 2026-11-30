# Garage

Garage is an Android app for keeping a car’s important details and maintenance history in one place. It is built with Kotlin and Jetpack Compose, and stores its data locally on the device.

## Features

- Add and edit a vehicle profile, including purchase details, current mileage, fuel tank capacity, and service intervals.
- Track fuel fill-ups, odometer readings, fuel economy, spending, and monthly trends.
- Record service jobs, costs, workshops, and notes.
- Monitor tyre tread health and pressure for each wheel.
- Keep track of insurance, licence, roadworthy, and warranty dates.
- View vehicle health and ownership statistics from the dashboard.
- Use an onboarding intro, animated splash, and custom dashboard illustrations.

## Tech

- Kotlin, Jetpack Compose, and Material 3
- Room for the local database, with a version 1 to 2 migration
- Hilt for dependency injection
- Kotlin Coroutines and Flow for asynchronous data and live database updates
- Navigation Compose for app navigation

## Build and run

1. Open this project in Android Studio.
2. Install Android SDK 37 if prompted.
3. Sync the Gradle project.
4. Select the `:app` run configuration and run it on an emulator or Android device.

The app's minimum Android version is API 26. To build a debug APK from a terminal:

```sh
./gradlew :app:assembleDebug
```

## Project layout

```
app/src/main/java/com/potplant/garage/
├── data/        Room entities, DAOs, migrations, and repositories
├── di/          Hilt database bindings
├── domain/      App models and calculations
└── ui/          Compose screens, navigation, animations, and theme
```

The Room database is named `garage.db`. Vehicle records and their fuel logs, service records, tyre readings, and renewal dates are stored locally. Deleting a vehicle also deletes its related records.
