# SkyClock Widget — Product & Technical Spec

**Version:** 1.2  
**Status:** Approved for implementation (v1.2 typography scale; v1.1 gradient remains)  

**Package:** `com.example.skyclockwidget`  
**Project path:** `C:\Users\devel\AndroidStudioProjects\SkyClockWidget`

---

## 1. Overview & Goals

### 1.1 Goal

Provide a clean, minimal Android home-screen widget that displays:

| Element | Description |
|---------|-------------|
| Time | Current local time, updating continuously via `TextClock` |
| Date | Current local date (e.g. `Wed, Jul 15`) |
| Location | City / area name from reverse geocoding |
| Temperature | Current temperature in Fahrenheit |
| Sky conditions | Human-readable condition + icon, day/night aware |
| Background | Subtle full-widget **sky gradient wash** reflecting time of day, condition, and temperature |

### 1.2 Non-goals

- Full weather forecast app (hourly/daily charts, radar, alerts)
- Manual city search / favorites (v1 uses device location only)
- Compose Glance widgets (use classic `AppWidgetProvider` + `RemoteViews`)
- Paid weather APIs or API keys

### 1.3 Success definition

A user can install the app, grant location, add the widget, and see accurate time, date, location, temperature, and sky condition. After sunset and before sunrise, icons, labels, and background gradient reflect night conditions. The background remains subtle and partially transparent so text stays readable on any home-screen wallpaper.

---

## 2. UI Specification

### 2.1 Layout wireframe (4×2 default)

```
┌─────────────────────────────────┐
│  10:42              ☀  72°F     │  ← dominant time | larger icon + temp
│  Wed, Jul 15                       │  ← date (secondary, upsized)
│  Portland, OR · Clear           │  ← location · condition (tertiary)
└─────────────────────────────────┘
```

Content should **fill the 4×2 cell** without looking cramped. Prefer increasing type and icon sizes over adding new UI elements. Vertical spacing stays tight (existing small margins); padding remains `12dp`.

### 2.2 Typography hierarchy (max 3 sizes)

**Goal:** Reduce empty space in the lower half by upsizing type, while keeping **time clearly dominant**. Condition icon and temperature in the top-right should also read larger.

#### 2.2.1 Implemented sizes (v1.2)

| Role | Dimens resource | Size | Weight | View ID |
|------|-----------------|------|--------|---------|
| Time | `widget_time_text` | **48sp** | Bold | `widget_time` (`TextClock`) |
| Temperature | `widget_temp_text` | **30sp** | Bold | `widget_temperature` |
| Condition icon | `widget_icon_size` | **40dp** | — | `widget_condition_icon` |
| Date | `widget_date_text` | **18sp** | Regular | `widget_date` |
| Location · condition | `widget_meta_text` | **15sp** | Regular | `widget_location_condition` |

#### 2.2.2 Hierarchy rules

| Rule | Detail |
|------|--------|
| Time dominance | Time remains the largest element (~1.6× temperature, ~2.7× date) |
| Top-right cluster | Icon `40dp` + temp `30sp` form a clear secondary cluster, subordinate to time |
| Secondary / tertiary | Date and location line grow enough to fill lower space but stay quieter (smaller weight + secondary color) |
| 4×1 resize | Same sizes; content may clip slightly on very short heights — prefer readability over fitting every line if space is extreme |
| No new tiers | Still max three visual text tiers: time; temp; date + location |

#### 2.2.3 Previous sizes (v1.0–1.1, for reference)

| Role | Old size |
|------|----------|
| Time | 36sp |
| Temperature | 22sp |
| Icon | 28dp |
| Date | 14sp |
| Location · condition | 12sp |

Delta: roughly **+25–40%** on primary elements; date/meta upsized enough to occupy the lower half without competing with time.

### 2.3 Text & icon colors (dynamic contrast)

Text and icon colors **auto-switch** based on background luminance so content stays readable on both light and dark gradients.

| Token | On light background | On dark background |
|-------|---------------------|--------------------|
| Primary text (time, temp) | `#1A1A1A` | `#F5F5F5` |
| Secondary text (date, location) | `#666666` | `#CCCCCC` |
| Icon tint | `#333333` | `#E0E0E0` |

**Contrast rule:** If computed background luminance (average of gradient stops after scrim) is **< 0.45**, use the dark-background (light text) palette. Otherwise use the light-background palette.

Static fallback (no weather data yet): neutral frosted panel `#F5F5F5` at 85% alpha with dark text.

### 2.4 Dynamic sky gradient background (Option A — selected)

The widget background is a **soft vertical gradient** (top → bottom) inside the existing rounded rectangle (16dp corner radius). The gradient reflects **time of day**, **sky condition**, and **temperature**. It must feel atmospheric but never compete with the text.

#### 2.4.1 Design principles

| Principle | Value |
|-----------|-------|
| Overall opacity | Gradient colors use **45–55% alpha** over the home-screen wallpaper |
| Scrim | Optional frosted overlay: **white @ 8%** (day) or **black @ 12%** (night) between gradient and text |
| Direction | Vertical linear gradient, top = sky, bottom = horizon/ground tone |
| Chrome | No borders, no photos, no heavy patterns |
| Resize | Gradient scales to fill widget bounds at 4×2 and 4×1 |

#### 2.4.2 Time-of-day buckets

Derived from local `now` and sunrise/sunset ISO timestamps:

| Bucket | When |
|--------|------|
| `DAWN` | From 45 minutes before sunrise until sunrise |
| `DAY` | After sunrise until 45 minutes before sunset |
| `DUSK` | From 45 minutes before sunset until sunset |
| `NIGHT` | After sunset until 45 minutes before next sunrise |

If sunrise/sunset unavailable, fall back to `DAY` / `NIGHT` from existing `isNight` flag only (no dawn/dusk).

#### 2.4.3 Condition groups (maps from WMO `weather_code`)

Same grouping as icon mapper:

| Group | Codes |
|-------|-------|
| `CLEAR` | 0 |
| `PARTLY_CLOUDY` | 1, 2 |
| `CLOUDY` | 3 |
| `FOG` | 45, 48 |
| `DRIZZLE` | 51–57 |
| `RAIN` | 61–67, 80–82 |
| `SNOW` | 71–77, 85–86 |
| `THUNDER` | 95–99 |

#### 2.4.4 Temperature bands (Fahrenheit)

Applied as a **±8% warmth shift** on the gradient bottom stop only:

| Band | Range | Effect on bottom stop |
|------|-------|------------------------|
| `COLD` | < 45°F | Shift toward cool blue (`#D8E8F0`) |
| `MILD` | 45–74°F | No shift (use base palette) |
| `WARM` | 75–84°F | Shift toward warm cream (`#F0E6D2`) |
| `HOT` | ≥ 85°F | Shift toward soft amber (`#F5DCC8`) |

#### 2.4.5 Base gradient palette (top → bottom, before temperature tweak)

Colors are specified as **ARGB hex** including alpha. Bottom stop receives temperature adjustment.

| Bucket + Group | Top | Bottom |
|----------------|-----|--------|
| DAY + CLEAR | `#8CC8E8F0` | `#D9F2EDE4` |
| DAY + PARTLY_CLOUDY | `#8CA0B8D4` | `#D9E8E4DC` |
| DAY + CLOUDY | `#8C90A0B0` | `#D9D8D4CC` |
| DAY + FOG | `#8CA8A8A8` | `#D9D0D0D0` |
| DAY + DRIZZLE | `#8C8898A8` | `#D9C8CCD4` |
| DAY + RAIN | `#8C788898` | `#D9B8C0C8` |
| DAY + SNOW | `#8CC0D0E0` | `#D9E8EEF4` |
| DAY + THUNDER | `#8C687888` | `#D9A0A8B0` |
| NIGHT + CLEAR | `#B30E1A32` | `#B31E2A48` |
| NIGHT + PARTLY_CLOUDY | `#B3121E38` | `#B3283448` |
| NIGHT + CLOUDY | `#B3182028` | `#B3303840` |
| NIGHT + FOG | `#B3202020` | `#B3383838` |
| NIGHT + DRIZZLE/RAIN | `#B3182428` | `#B3303840` |
| NIGHT + SNOW | `#B3202830` | `#B3384048` |
| NIGHT + THUNDER | `#B3101820` | `#B3283038` |
| DAWN + any | `#99E8B4A0` | `#99D4C8E8` |
| DUSK + any | `#99D4845A` | `#994A3D6E` |

**Notes:**
- Dawn/dusk palettes override condition group for those buckets (golden-hour feel).
- Night palettes use higher alpha (`B3` ≈ 70%) for readability; day uses ~55%.
- Dusk bottom is dark → triggers light text automatically.

#### 2.4.6 Layout structure

```
FrameLayout (widget_root)
├── ImageView (widget_background)     ← gradient bitmap or drawable, match_parent
└── LinearLayout (widget_content)     ← existing text/icon column, match_parent, padding
```

The static `@drawable/widget_background` neutral fill is **replaced** by the dynamic gradient layer. Content padding and typography unchanged from §2.2.

#### 2.4.7 Implementation

| Component | Responsibility |
|-----------|----------------|
| `domain.SkyBackgroundMapper` | Input: `timeBucket`, `conditionGroup`, `temperatureF`, `isNight`. Output: `SkyBackgroundStyle(topColor, bottomColor, scrimColor, useLightText)` |
| `widget.WidgetRenderer` | Calls mapper; builds `GradientDrawable` or pre-mapped drawable; applies to `widget_background`; sets text/icon colors from `useLightText` |
| `WidgetState` | Stores `backgroundStyle` fields (or recompute on render from cached condition/temp/sun times) |

**RemoteViews constraint:** Prefer generating a `GradientDrawable`, converting to `Bitmap`, and setting via `RemoteViews.setImageViewBitmap(R.id.widget_background, bitmap)` for full palette flexibility without dozens of XML files. Rounded corners applied via `Bitmap` + `RoundedBitmapDrawable` or clip on the `ImageView` background drawable.

#### 2.4.8 Fallback / error states

| State | Background |
|-------|------------|
| No location / no weather | Neutral frosted `#D9F5F5F5` → `#D9EEEEEE`, dark text |
| Stale cache | Same as last known style; no special “stale” background |
| Permission denied | Neutral frosted (same as no data) |

### 2.5 Size behavior

| Size | Cells | Behavior |
|------|-------|----------|
| Default | 4×2 | Full layout as wireframe |
| Compact | 4×1 | Same content; tighter padding; still readable |
| Min width | 250dp | `minWidth` in widget info |
| Min height | 80dp | `minHeight` in widget info |
| Resize | Horizontal + vertical | `resizeMode="horizontal\|vertical"` |

Long location strings: single line, `ellipsize="end"`.

### 2.6 Icon set (day / night)

Minimal vector drawables for WMO weather codes (grouped):

| Group | Day drawable | Night drawable | Example labels |
|-------|--------------|----------------|----------------|
| Clear (0) | `ic_clear_day` | `ic_clear_night` | Clear / Clear night |
| Mainly clear / partly cloudy (1–2) | `ic_partly_cloudy_day` | `ic_partly_cloudy_night` | Partly cloudy / Partly cloudy night |
| Overcast (3) | `ic_cloudy` | `ic_cloudy` | Cloudy / Cloudy night |
| Fog (45, 48) | `ic_fog` | `ic_fog` | Fog |
| Drizzle (51–57) | `ic_drizzle` | `ic_drizzle` | Drizzle |
| Rain (61–67) | `ic_rain` | `ic_rain` | Rain |
| Snow (71–77) | `ic_snow` | `ic_snow` | Snow |
| Showers (80–82) | `ic_showers` | `ic_showers` | Showers |
| Snow showers (85–86) | `ic_snow` | `ic_snow` | Snow showers |
| Thunderstorm (95–99) | `ic_thunder` | `ic_thunder` | Thunderstorm |

Night variants that differ visually are required at least for clear and partly cloudy (sun → moon).

### 2.7 Stale data (optional but recommended)

If cached data is older than 2 hours and refresh failed, append a subtle indicator (e.g. location line ends with `·` only, or temperature shows without claiming freshness). Prefer showing last known values over blank UI.

---

## 3. Data Model

### 3.1 `WidgetState`

```kotlin
data class WidgetState(
    val locationLabel: String,
    val temperatureF: Float?,
    val conditionCode: Int?,
    val conditionLabel: String,
    val iconResName: String,       // drawable resource name for RemoteViews
    val isNight: Boolean,
    val sunriseIso: String?,       // for scheduler
    val sunsetIso: String?,
    val latitude: Double?,
    val longitude: Double?,
    val lastUpdatedEpochMs: Long,
    val isStale: Boolean = false,
    // Background (computed at refresh; cached for offline render)
    val backgroundTopColor: Int? = null,      // ARGB
    val backgroundBottomColor: Int? = null,   // ARGB
    val useLightText: Boolean = false,
)
```

Notes:

- Time and date are **not** stored for display; `TextClock` / date formatters use device clock.
- Background colors may be **recomputed at render time** from `conditionCode`, `temperatureF`, `isNight`, and sunrise/sunset if stored colors are null.
- Temperature unit for v1: **Fahrenheit** (`temperatureF`).
- Cache in `SharedPreferences` (JSON or typed prefs) under key `widget_state`.

### 3.2 Empty / error defaults

| Situation | Display |
|-----------|---------|
| No permission | Location: `Location unavailable`; temp/condition: `—` / `Waiting for location` |
| No network, no cache | Same placeholders |
| No network, has cache | Show cached values; `isStale = true` if age > 2h |
| Geocoder empty | `Near you` or rounded lat/lon fallback |

---

## 4. External APIs

### 4.1 Open-Meteo Forecast

```
GET https://api.open-meteo.com/v1/forecast
  ?latitude={lat}
  &longitude={lon}
  &current=temperature_2m,weather_code
  &daily=sunrise,sunset
  &temperature_unit=fahrenheit
  &timezone=auto
  &forecast_days=1
```

### 4.2 Response mapping

| API field | Maps to |
|-----------|---------|
| `current.temperature_2m` | `WidgetState.temperatureF` |
| `current.weather_code` | `WidgetState.conditionCode` → mapper |
| `daily.sunrise[0]` | `sunriseIso` + night logic |
| `daily.sunset[0]` | `sunsetIso` + night logic |

### 4.3 Errors / fallback

- HTTP/network failure → keep previous `WidgetState` if present; mark stale if appropriate.
- Malformed JSON → treat as failure; do not crash worker.
- Rate limits → respect; 45-minute refresh interval is the mitigation.

### 4.4 Location

1. Runtime permission: `ACCESS_COARSE_LOCATION` (and fine if granted).
2. `FusedLocationProviderClient.getCurrentLocation(PRIORITY_BALANCED_POWER_ACCURACY)` or last known.
3. `Geocoder.getFromLocation` → `"$locality, $adminArea"` (or best available locality).
4. Fallback label: `"Current location"` then `"Near you"`.

---

## 5. Night Logic

### 5.1 Rule

Using location-local sunrise/sunset from Open-Meteo (`timezone=auto`):

```
isNight = now.isBefore(sunrise) || !now.isBefore(sunset)
```

Equivalent: night if `now < sunrise` OR `now >= sunset`.

### 5.2 Implementation

- Class: `domain.NightModeResolver`
- Inputs: `Instant`/`ZonedDateTime` now, sunrise, sunset (parsed from ISO-8601 local offsets).
- Output: `Boolean isNight`.
- Edge: if sunrise/sunset missing → assume day (`isNight = false`) and still show condition label without night suffix.

### 5.3 Condition labels

`SkyConditionMapper.map(code: Int, isNight: Boolean) → ConditionDisplay(label, iconResId)`

Examples:

- code `0`, day → `"Clear"`, `ic_clear_day`
- code `0`, night → `"Clear night"`, `ic_clear_night`
- code `3`, night → `"Cloudy night"`, `ic_cloudy`

---

## 6. Permissions

| Permission | Reason |
|------------|--------|
| `INTERNET` | Open-Meteo HTTP |
| `ACCESS_COARSE_LOCATION` | Weather for approximate location |
| `ACCESS_FINE_LOCATION` | Better accuracy when user grants |
| `RECEIVE_BOOT_COMPLETED` | Reschedule WorkManager / alarms |
| `POST_NOTIFICATIONS` | Not required for v1 (no notifications) |
| `SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM` | Prefer inexact alarms / WorkManager; use `setAndAllowWhileIdle` or `setWindow` if exact not available |

Request location at runtime from `MainActivity` before first useful update.

---

## 7. Update Policy

| Trigger | Mechanism | Action |
|---------|-----------|--------|
| Widget placed | `AppWidgetProvider.onUpdate` / `onEnabled` | Enqueue immediate `WidgetUpdateWorker` |
| Every 45 minutes | `WorkManager` periodic unique work | Refresh location + weather + RemoteViews |
| Sunrise / sunset | `AlarmManager` (rescheduled after each fetch) | Flip day/night presentation promptly |
| Device reboot | `BootReceiver` | Re-register alarms + enqueue worker |
| Date rollover | Midnight alarm (optional) | Refresh date string if not using `TextClock` format for date |
| Manual (activity) | Button / open app | Enqueue one-shot update |

`TextClock` updates time without background work. Date may use `TextClock` with `format12Hour`/`format24Hour` for date or a `TextView` updated on refresh / midnight.

---

## 8. Module / File Ownership (agent conflict avoidance)

| Agent | Owns (create/edit) |
|-------|-------------------|
| Scaffold | Gradle files, `MainActivity`, themes, basic manifest skeleton, `README.md` |
| Data Layer | `data/*`, `domain/NightModeResolver.kt`, `domain/SkyConditionMapper.kt`, `domain/SkyBackgroundMapper.kt`, `domain/TimeOfDayBucket.kt` |
| Widget UI | `widget/*`, `res/layout/widget_sky_clock.xml`, `res/xml/sky_clock_widget_info.xml`, weather drawables, widget strings/colors/dimens, gradient bitmap helper |
| Scheduler | `work/*`, boot receiver wiring in manifest (coordinate with scaffold) |
| Test | `src/test/**`, `src/androidTest/**` |

Shared integration points: `AndroidManifest.xml` (merge carefully), `WidgetUpdateWorker` calls data + renderer.

---

## 9. Acceptance Criteria

| ID | Criterion |
|----|-----------|
| AC-01 | App builds (`assembleDebug`) with minSdk 28, targetSdk 36 |
| AC-02 | Widget appears in system widget picker with preview/label |
| AC-03 | Widget shows live time via `TextClock` |
| AC-04 | Widget shows current date |
| AC-05 | After location grant, location label is populated (or documented fallback) |
| AC-06 | Temperature in °F from Open-Meteo is shown |
| AC-07 | Sky condition label + icon match WMO code |
| AC-08 | When `isNight`, clear/partly-cloudy use night icons and night labels |
| AC-09 | Periodic WorkManager refresh every 45 minutes is scheduled |
| AC-10 | Boot receiver re-enqueues update work |
| AC-11 | Offline: last cached state shown when network fails |
| AC-12 | Unit tests cover night resolver and condition mapper |
| AC-13 | MainActivity requests location permission and explains purpose |
| AC-14 | Widget background shows vertical sky gradient derived from condition + time bucket |
| AC-15 | Clear day (72°F) uses light blue → warm cream gradient; clear night uses navy → indigo |
| AC-16 | Dawn/dusk windows (±45 min of sunrise/sunset) use golden-hour palette |
| AC-17 | Text and icons auto-switch to light colors when background luminance < 0.45 |
| AC-18 | Temperature band shifts bottom gradient stop (cold = bluer, hot = amber) |
| AC-19 | No weather data: neutral frosted fallback background, dark text |
| AC-20 | Unit tests cover `SkyBackgroundMapper` for day/night/dawn, rain, cold, hot |
| AC-21 | Time text uses `48sp`; temperature `30sp`; condition icon `40dp` |
| AC-22 | Date uses `18sp`; location/condition line uses `15sp` |
| AC-23 | Time remains visually dominant over temperature and date in the 4×2 layout |

---

## 10. Test Plan

### 10.1 Unit (JVM)

| Test class | Cases |
|------------|-------|
| `NightModeResolverTest` | Before sunrise → night; after sunset → night; midday → day |
| `SkyConditionMapperTest` | Code 0 day/night labels & icons; overcast night label |
| `OpenMeteoResponseTest` | Fixture JSON parses to temperature, weather_code, sunrise, sunset |
| `SkyBackgroundMapperTest` | Clear day → light gradient; clear night → dark + light text; dawn override; cold/hot bottom shift |
| `TimeOfDayBucketTest` | Minutes before sunrise → DAWN; after sunset → NIGHT |

### 10.2 Instrumented

| Test | Expectation |
|------|-------------|
| MainActivity launch | Does not crash |
| Widget provider metadata | `AppWidgetProviderInfo` / layout resource resolves |
| RemoteViews inflate | Layout applies without exception |

### 10.3 Manual emulator

1. Google Play emulator; set location to Portland (45.5152, -122.6784).
2. Install debug APK → grant location → add widget.
3. Confirm time, date, location, temp, condition.
4. Set system time after sunset → night icon/label **and** dark navy gradient with light text.
5. Set time 30 min before sunrise → dawn peach/lavender gradient.
6. Compare clear day vs rain day backgrounds (warmer/cooler gray-blue wash).
7. Airplane mode → cached values and last background remain.
8. Reboot → widget still present; updates resume.
9. Resize 4×2 → 4×1 → gradient scales; text remains readable.

---

## 11. Tech Stack

| Item | Choice |
|------|--------|
| Language | Kotlin |
| UI widget | `AppWidgetProvider` + `RemoteViews` |
| HTTP | OkHttp + Retrofit + Moshi (or kotlinx.serialization) |
| Location | Play Services Location |
| Background | WorkManager |
| Alarms | AlarmManager for sunrise/sunset |
| minSdk / targetSdk | 28 / 36 |
| Java | 11 |

---

## 12. Agent Execution Notes

```
Read docs/specs/weather-clock-widget.md.
Implement ONLY your owned files (section 8).
Satisfy acceptance criteria AC-xx listed in your prompt.
Do not invent features outside this spec.
```

---

## Changelog

- 1.2 — Upsized typography and condition icon to fill 4×2 empty space (§2.2); time stays dominant; AC-21–AC-23.
- 1.1 — Added **Option A: Sky Gradient Wash** dynamic background (§2.4), contrast rules, `SkyBackgroundMapper`, updated data model and acceptance criteria AC-14–AC-20.
- 1.0 — Initial approved spec for SkyClock Widget.
