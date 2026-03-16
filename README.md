# My Rokid Experiments

Tests, experiments and demos for Rokid AR glasses (AI glasses with green waveguide displays).

Target device: **Rokid RG-glasses**

## Projects

### hello-rokid-glasses

A Hello World example app for Rokid glasses. Displays centered green text on a black background using Jetpack Compose.

### key-finder

An app for finding keys on unknown Bluetooth keyboards. Shows live key events with keycodes, scan codes, modifier combos, and device info. Tracks all unique keys and combinations pressed during a session. Useful for figuring out if/where a specific key (like Tab) is on a mini-keyboard.

## Build

Each subfolder is a standalone Android Gradle project. To build:

```bash
cd <project>
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Requires Android SDK with API 36 and Java 11+.
