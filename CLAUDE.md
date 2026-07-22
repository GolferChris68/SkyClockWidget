# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

SkyClock Widget: a minimal Android home-screen widget (classic `AppWidgetProvider` + `RemoteViews`, not Compose Glance) showing local time, date, location, temperature, and sky condition. The background is a dynamic vertical gradient reflecting time-of-day bucket, weather condition group, and temperature band. No paid weather API — uses Open-Meteo (no API key).

The full product/technical spec is in `docs/specs/weather-clock-widget.md` — read it before making UI, data-model, or behavior changes; it documents exact color palettes, typography sizes, acceptance criteria (AC-01..AC-23), and the night-mode/gradient rules in more detail than is worth duplicating here.

## Commands

```powershell
.\gradlew assembleDebug      # build debug APK
.\gradlew test               # run JVM unit tests (app/src/test)
.\gradlew connectedAndroidTest # run instrumented tests (app/src/androidTest), needs device/emulator
adb install app\build\outputs\apk\debug\app-debug.apk
```

Run a single JVM test class:
```powershell
.\gradlew test --tests "com.example.skyclockwidget.domain.SkyBackgroundMapperTest"
```

There is no lint/ktlint config in this repo currently.

## Architecture

Package root: `com.example.skyclockwidget`, four layers:

- **`data/`** — I/O and persistence. `LocationRepository` (FusedLocationProviderClient + permission/enabled checks), `OpenMeteoApi`/`OpenMeteoClient` (Retrofit + Moshi client for the Open-Meteo forecast endpoint), `WeatherRepository` (fetches + maps API response into `WidgetState`), `WidgetStateStore` (SharedPreferences cache of `WidgetState`), `WidgetState` (the single cached presentation model — see below).
- **`domain/`** — pure functions/mappers, no Android framework dependencies (why they're unit-testable on the JVM). `NightModeResolver` (is-it-night from sunrise/sunset), `TimeOfDayBucket`/`TimeOfDayResolver` (DAWN/DAY/DUSK/NIGHT from ±45min windows around sunrise/sunset), `ConditionGroup` (WMO weather_code → group like CLEAR/RAIN/SNOW), `SkyConditionMapper` (code + isNight → label + icon resource), `SkyBackgroundMapper` (time bucket + condition group + temperature → `SkyBackgroundStyle` gradient colors and light/dark text choice).
- **`widget/`** — rendering. `WidgetRenderer` builds `RemoteViews` from `WidgetState`, calling `SkyBackgroundMapper` if colors aren't cached, and generates the gradient as a `Bitmap` (via `WidgetGradientBitmap`) since RemoteViews can't apply arbitrary drawables. `SkyClockWidgetProvider` is the `AppWidgetProvider`; it renders from cache immediately on `onUpdate`/`onEnabled` then kicks off an async refresh — the widget should never show blank while waiting on network/GPS.
- **`work/`** — scheduling and the refresh pipeline. `WidgetRefreshCoordinator` is the **single shared refresh path** used by both `MainActivity` (foreground) and `WidgetUpdateWorker` (background WorkManager) — don't duplicate its permission/location/fetch/fallback logic elsewhere. `WidgetUpdateScheduler` manages a 45-minute periodic `WorkManager` job plus one-shot immediate refreshes. `SunsetSunriseScheduler` sets `AlarmManager` alarms (sunrise, sunset, midnight) that re-trigger a refresh so day/night flips promptly instead of waiting for the next 45-minute tick. `BootReceiver` re-registers everything after device reboot.

### Key data flow

`WidgetRefreshCoordinator.refresh()` is the important function to understand: it checks location permission → checks location services enabled → gets a fresh (or falls back to last-known cached) location → calls `WeatherRepository` → on any failure at any stage, falls back to the last cached `WidgetState` (marking `isStale = true`) rather than showing nothing, and always writes through `WidgetStateStore` + calls `WidgetRenderer.updateAll()`. Background workers cannot get a fresh GPS fix without `ACCESS_BACKGROUND_LOCATION` (not requested), so background refreshes rely on last-known coordinates cached in `WidgetState`.

`WidgetState` (`data/WidgetState.kt`) is the single serialized cache record — it holds not just weather data but also the *computed* gradient colors (`backgroundTopColor`/`backgroundBottomColor`/`backgroundScrimColor`/`useLightText`) so the widget can re-render offline without recomputing from scratch. Time and date are intentionally **not** stored — they render live from `TextClock`/device clock.

### Night/gradient logic

Night is derived, not measured: `isNight = now < sunrise || now >= sunset`, using per-location sunrise/sunset from Open-Meteo (`timezone=auto`). `TimeOfDayBucket` further splits day/night into DAWN/DAY/DUSK/NIGHT using 45-minute windows around sunrise/sunset for golden-hour gradient treatment. Text/icon color (light vs dark) is chosen automatically from computed background luminance (`< 0.45` → light text), not from the time bucket directly — see `SkyBackgroundMapper.LUMINANCE_THRESHOLD`.

## Conventions from the spec worth preserving

- Fahrenheit only for v1 (`temperatureF`); no unit toggle.
- Max three visual text tiers in the widget layout (time; temp; date+location) — time must stay visually dominant.
- Prefer showing last-known cached state over a blank/error widget in every failure path (no permission, no network, malformed response, etc).
- `docs/specs/weather-clock-widget.md` §8 assigns file ownership per subsystem (data/domain/widget/work/test) for multi-agent work — useful context if changes span layers, to know which subsystem "owns" a given file.