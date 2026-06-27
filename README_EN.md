<p align="center">
  <img src="assets/logo.png" width="128" height="128" alt="IronPulse Logo" />
</p>

<h1 align="center">IronPulse</h1>
<p align="center"><i>Kotlin Multiplatform Mobile App</i></p>
<p align="center"><a href="README.md">Spanish</a></p>


This is a personal and open-source hobby project developed to explore cross-platform mobile development and improve workout tracking. Although a hobby project, it is designed under professional software engineering standards to ensure clean, readable, and scalable code.

The application is built with **Kotlin Multiplatform (KMP)** and **Compose Multiplatform**, sharing over 85% of both user interface and business logic between Android and iOS, while integrating platform-specific APIs for notifications and background rest timers.

---

## Screenshots

Visual walk-through of the application screens in action:

| Recovery Status | Calendar & History | Strength Tracker |
| :---: | :---: | :---: |
| ![Recovery Status](assets/dashboard.png) | ![History and Calendar](assets/calendar.png) | ![Strength Workout](assets/workout_tracker.png) |

| Cardio HIIT Timer | Background Rest Notification |
| :---: | :---: |
| ![Cardio HIIT](assets/cardio_timer.png) | ![Rest Notification](assets/rest_notification.png) |

---

## Key Features

*   **Muscle Recovery Tracking:** Graphically visualize the fatigue levels of your muscle groups. The app features an interactive anatomical map (front and back views) that changes color based on muscle recovery status: fatigued (red, less than 24 hours), recovering (yellow), or ready to train (grey).
*   **Strength Set Logging:** Progressive set logging for strength routines. Check off sets as you complete them, view target reps, and manage rest periods in an organized manner.
*   **Cardio HIIT Timer:** A circular timer designed specifically for high-intensity interval training. Pause, add extra time (+5 seconds), or skip the warmup phase depending on your workout pace.
*   **Workout History:** Interactive monthly calendar that displays your active workout days alongside a detailed list containing the exact duration of each recent session.
*   **Background Rest Timers:** The countdown timer continues running if you exit the app or lock your device, sending a native system notification as soon as you need to start your next set.

---

## Project Architecture

Shared code within the `shared` directory follows **Clean Architecture** principles and is organized using a **Feature-First** structure:

*   **`core/`** ([shared/src/commonMain/kotlin/com/example/gym/core](./shared/src/commonMain/kotlin/com/example/gym/core)): Time formatting utilities, extensions, and the cross-platform notification manager (`TimerNotificationManager`).
*   **`data/`** ([shared/src/commonMain/kotlin/com/example/gym/data](./shared/src/commonMain/kotlin/com/example/gym/data)): Repositories and local database storage for workout logs and muscle recovery status.
*   **`domain/`** ([shared/src/commonMain/kotlin/com/example/gym/domain](./shared/src/commonMain/kotlin/com/example/gym/domain)): Domain data models and pure business logic.
*   **`feature/`** ([shared/src/commonMain/kotlin/com/example/gym/feature](./shared/src/commonMain/kotlin/com/example/gym/feature)): Screen modules (dashboard, calendar, strength, cardio, settings) with their respective ViewModels and Compose UI components.
*   **`di/`** ([shared/src/commonMain/kotlin/com/example/gym/di](./shared/src/commonMain/kotlin/com/example/gym/di)): Dependency injection configurations.

---

## KMP Project Structure

Shared code organization using standard modular conventions:

*   **`/shared`** ([/shared/src](./shared/src)): Contains all common logic and Compose Multiplatform views.
    *   `commonMain`: Central entry point for Android and iOS.
    *   `iosMain`: Apple system notification configurations and Live Activity links.
*   **`/iosApp`** ([/iosApp](./iosApp/iosApp)): Native SwiftUI wrapper for iOS.
*   **`/androidApp`**: Android application entry point.

---

## How to Run the App

### Prerequisites
*   **Development**:
    *   **Android Studio** (Koala or higher) with the Kotlin Multiplatform plugin.
    *   **Xcode** (needed only for building and running on iOS).
    *   Java Development Kit (JDK) 17 or higher.
*   **Execution Device (Android)**:
    *   **Minimum Version**: Android 7.0 (API 24 - Nougat) or higher.
    *   **Target & Compile Version**: Android 16 (API 36).

### Running on Android
To compile and pack the Android debug application, run in your terminal:
```bash
./gradlew :androidApp:assembleDebug
```

### Running on iOS

> [!WARNING]
> The iOS version **has not been tested** on real devices or local simulators. Development of this hobby project has been primarily focused on the Android version.

Open the `/iosApp` directory in Xcode to run on a simulator or device:
1. Open Xcode.
2. Select **Open project or file** and navigate to the `/iosApp` directory.
3. Choose your target testing device/simulator and press `Cmd + R` to build and run.

To learn more about this development workflow, refer to the official [Kotlin Multiplatform documentation](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html).

---

## Special Credits

This project uses concepts and logic inspired by the [MuscleMap](https://github.com/melihcolpan/MuscleMap) repository for muscle recovery heat map rendering and calculation. Special thanks to its creator for sharing their work with the open-source community!

---

## Contribution and License

This is an open-source project and contributions of any kind (suggestions, bug reports, code improvements) are welcome. If you want to contribute:
1. Fork this repository.
2. Create a branch for your feature (`git checkout -b feature/new-improvement`).
3. Submit a Pull Request for review.

The application is available under the **MIT** license. Feel free to use, modify, and distribute it as you wish.
