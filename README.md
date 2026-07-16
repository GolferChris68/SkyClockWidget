# SkyClock Widget

Minimal Android home-screen widget showing local time, date, location, temperature, and sky conditions (day/night aware via Open-Meteo sunrise/sunset).

## Spec

See [docs/specs/weather-clock-widget.md](docs/specs/weather-clock-widget.md).

## Build

```powershell
.\gradlew assembleDebug
.\gradlew test
```

## Install

```powershell
adb install app\build\outputs\apk\debug\app-debug.apk
```

Open the app once to grant location, then add **SkyClock** from the home-screen widget picker.
