# Mudra Link - Android App

A fully functional Android application for the **Mudra Link** neural gesture wristband by [Wearable Devices Ltd](https://www.wearabledevices.co.il/).

## Features

- **BLE Device Scanning** - Discover and connect to Mudra Link devices
- **Gesture Recognition** - Real-time detection of Mid Tap, Index Tap, Thumb, Twist gestures
- **Fingertip Pressure** - Live pressure sensing with visual feedback
- **IMU Orientation** - 3D cube visualization from quaternion IMU data
- **Air Mouse** - Navigate using hand movements
- **Battery Monitoring** - Live battery level display
- **Calibration** - Personalized gesture calibration workflow
- **Settings** - Configure email, HID output, mouse sensitivity

## Prerequisites

1. **Android Studio** (Hedgehog 2023.1+ recommended)
2. **Android SDK 34** (API level 34)
3. **A Mudra Link device** from [mudra-band.com](https://mudra-band.com/products/mudra-link)
4. **Mudra SDK auth token** from [Wearable Devices GitHub](https://github.com/wearable-devices/AndroidSDK)

## Setup

### Option A: JitPack (recommended)

1. Get your JitPack auth token from Wearable Devices (contact support@mudra-band.com)
2. Edit `gradle.properties` and replace `YOUR_JITPACK_TOKEN_HERE` with your token
3. Open in Android Studio and sync Gradle

### Option B: Local AAR

1. Download `MudraAndroidSDK.aar` from https://github.com/wearable-devices/AndroidSDK/releases
2. Place it in `app/libs/`
3. In `app/build.gradle`, comment out the JitPack dependency and uncomment the local AAR line
4. Open in Android Studio and sync Gradle

## Build & Install

```bash
# From the MudraLink directory:
./gradlew assembleDebug

# Install directly to connected phone:
./gradlew installDebug

# Or find the APK at:
# app/build/outputs/apk/debug/app-debug.apk
```

## Project Structure

```
MudraLink/
├── app/src/main/
│   ├── AndroidManifest.xml
│   ├── java/com/mudralink/app/
│   │   ├── connection/      # BLE scanning & device connection
│   │   │   ├── ConnectActivity.kt
│   │   │   └── DeviceAdapter.kt
│   │   ├── home/            # Main dashboard
│   │   │   └── MainActivity.kt
│   │   ├── calibration/     # Gesture calibration
│   │   │   └── CalibrationActivity.kt
│   │   ├── settings/        # App settings
│   │   │   └── SettingsActivity.kt
│   │   └── model/           # 3D rendering
│   │       ├── Cube.kt
│   │       └── CubeRenderer.kt
│   └── res/
│       ├── layout/          # UI layouts
│       ├── drawable/        # Icons & drawables
│       ├── values/          # Colors, strings, themes
│       └── menu/            # Action bar menus
├── build.gradle             # Project-level Gradle
├── app/build.gradle         # App-level Gradle
├── settings.gradle          # Gradle settings (JitPack repo)
└── gradle.properties        # Auth token goes here
```

## SDK Documentation

- Official SDK Docs: https://wearable-devices.github.io/
- GitHub: https://github.com/wearable-devices
- MDK Program: https://www.wearabledevices.co.il/mudra-dev-kit-program

## Mudra SDK API

The app uses these SDK callbacks:

| Feature | SDK Method | Data |
|---------|-----------|------|
| Gestures | `setOnGestureReady()` | GestureType enum |
| Pressure | `setOnPressureReady()` | Float 0.0-1.0 |
| Air Mouse | `setOnAirMousePositionChanged()` | Float[2] delta X/Y |
| IMU | `setOnImuQuaternionReady()` | Float[4] quaternion |
| Battery | `setOnBatteryLevelChanged()` | Int percentage |

## License

See LICENSE file in the repository root.
