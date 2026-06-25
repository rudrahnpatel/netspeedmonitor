# ⚡ NetSpeed Monitor

A lightweight, modern, and privacy-focused Android application designed to track and display your real-time internet upload and download speeds directly from your status bar and Quick Settings drawer. 

Built using **Kotlin**, **Jetpack Compose**, and **Material Design 3**, it ensures visual excellence and a seamless user experience.

---

## ✨ Features

* **⚡ Real-time Speed Monitoring**: Tracks live network data speeds and keeps you updated.
* **📊 Elegant Speed Gauge**: A custom circular gauge built from scratch using Compose Canvas that animates smoothly.
* **⚙️ Quick Settings Integration**: Add a Quick Settings tile to toggle speed monitoring instantly with a single tap.
* **🎯 Automatic Tile Addition**: Supports Android 13+ Tile Placement API for effortless one-click tile addition.
* **🎨 Material 3 Design**: Fully responsive layout with edge-to-edge display and dynamic accent colors.
* **🔒 Privacy-Focused**: No analytics, no tracker scripts, no internet permissions for background tracking (only local bandwidth collection), and zero telemetry.

---

## 📸 Preview & UI Tour

1. **Dashboard**: Features a clean speed meter demonstrating active speed status, maximum speed recorded in the session, and a status toggle.
2. **Notification Channel**: A subtle, low-priority persistent status notification displaying the current download and upload speeds.
3. **Quick Settings Tile**: A fast "Net Speed" action tile for your notification drawer.

---

## 🛠️ Tech Stack

* **Language**: [Kotlin](https://kotlinlang.org/)
* **UI Framework**: [Jetpack Compose](https://developer.android.com/compose)
* **Design System**: [Material Design 3 (M3)](https://m3.material.io/)
* **Navigation**: [AndroidX Navigation 3](https://developer.android.com/guide/navigation)
* **Architecture**: MVVM, Repository pattern, and Kotlin StateFlows for reactive state updates.

---

## 🚀 How to Build & Run

### Prerequisites
* Android Studio (Koala or newer)
* JDK 17
* Android SDK 24+ (Min SDK 24, Target SDK 36)

### Building via Command Line
To build and check tests, run:
```bash
./gradlew test
```

To build a debug APK:
```bash
./gradlew assembleDebug
```
The APK will be generated at `app/build/outputs/apk/debug/app-debug.apk`.

To build an unsigned release APK:
```bash
./gradlew assembleRelease
```
The APK will be generated at `app/build/outputs/apk/release/app-release-unsigned.apk`.

---

## 🤝 Contribution & Support

Feel free to fork the repository, open issues, or submit pull requests for new features! 

* **Author**: [Rudra Patel](https://github.com/rudrahnpatel)

---

## 📄 License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.
