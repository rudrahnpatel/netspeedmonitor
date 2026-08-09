# NetSpeed Monitor

A lightweight, modern, and privacy-focused Android application designed to track and display your real-time internet upload and download speeds directly from your status bar, notification drawer, and interactive app UI.

Built using Kotlin, Jetpack Compose, and Material Design 3, it provides a feature-rich speed monitoring experience with expressive themes, speed test tools, and customization options.

---

## Features

* **Real-time Speed Monitoring**: Tracks live network traffic and provides real-time speed updates.
* **Speed Test Suite**: Integrated network benchmark to measure download speed, upload speed, ping, and jitter with interactive graphs and test history logs. ![New](https://img.shields.io/badge/-New-3B82F6)
* **Notification & Status Bar Display**: Custom status bar indicators and notification layout customization showing live speed breakdown. ![Updated](https://img.shields.io/badge/-Updated-3B82F6)
* **Quick Settings Integration**: Toggle monitoring instantly from the Android Quick Settings tile with Android 13+ Tile Placement API support.
* **Privacy-Focused**: Zero telemetry, no external trackers, no analytics, and minimal local resource usage.

---

## Interface Overview

1. **Dashboard**: Live speed meter, real-time bandwidth graph, maximum session speeds, and quick service toggle.
2. **Speed Test**: Interactive speed testing with live performance charts, ping/jitter metrics, and historical test log persistence. ![New](https://img.shields.io/badge/-New-3B82F6)
3. **Settings**: Unit selection (MBps vs Mbps), notification style options. ![New](https://img.shields.io/badge/-New-3B82F6)
4. **Quick Settings Tile & Persistent Notification**: Low-overhead service running in the background with customizable status bar speed icon options.

---

## Tech Stack

* **Language**: [Kotlin](https://kotlinlang.org/)
* **UI Framework**: [Jetpack Compose](https://developer.android.com/compose)
* **Design System**: [Material Design 3 (M3)](https://m3.material.io/)
* **Navigation**: [AndroidX Navigation 3](https://developer.android.com/guide/navigation)
* **Architecture**: MVVM, Repository pattern, Kotlin Coroutines, and StateFlows for reactive updates.

---

## How to Build & Run

### Prerequisites
* Android Studio (Koala or newer)
* JDK 17
* Android SDK 24+ (Min SDK 24, Target SDK 36)

### Building via Command Line
To run tests:
```bash
./gradlew test
```

To build a debug APK:
```bash
./gradlew assembleDebug
```
The APK will be generated at `app/build/outputs/apk/debug/app-debug.apk`.

To build a release APK:
```bash
./gradlew assembleRelease
```
The APK will be generated at `app/build/outputs/apk/release/app-release-unsigned.apk`.

---

## Contribution & Support

Feel free to fork the repository, open issues, or submit pull requests for new features.

* **Author**: [Rudra Patel](https://github.com/rudrahnpatel)

---

## License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.
