# Headphone Battery Popup

An Android application that displays a beautiful, iOS-style battery popup whenever your Bluetooth headphones (optimized for Sony WF-1000XM5) connect to your phone.

## Features

- **Automatic Background Monitoring**: Runs as a foreground service to detect connections even when the app is closed.
- **Boot Auto-Start**: Automatically starts monitoring when your phone restarts.
- **Sony Optimized**: Specifically filters out duplicate Low Energy (LE) connections common with Sony headphones.
- **Real-time Battery Info**: Shows individual battery percentages for Left Earbud, Right Earbud, and the Charging Case using Fast Pair metadata.
- **Modern UI**: Dark-themed popup with circular progress indicators, matching the modern Android and Sony aesthetic.
- **Low Impact**: Lightweight service designed to have minimal impact on battery life.

## How it Works

1. **Bluetooth Receiver**: Listens for the `ACL_CONNECTED` event from the Android system.
2. **Foreground Service**: Ensures the app stays alive in the background.
3. **Metadata Fetching**: Uses reflection to access hidden Bluetooth metadata APIs (Fast Pair) to pull individual component battery levels.
4. **Overlay Activity**: A transparent activity that slides up from the bottom to show the information.

## Permissions Required

- `BLUETOOTH_CONNECT`: To communicate with your headphones.
- `POST_NOTIFICATIONS`: For the background service status.
- `SYSTEM_ALERT_WINDOW`: To show the popup on top of other apps.
- `RECEIVE_BOOT_COMPLETED`: To start automatically on restart.

## Setup

1. Build and install the APK.
2. Open the app and click "Start Service".
3. Grant the **Display over other apps** (Overlay) permission when prompted.
4. Connect your headphones and enjoy!

---
*Developed as a custom solution for Sony WF-1000XM5 users on Android.*