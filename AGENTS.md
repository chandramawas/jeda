# AGENTS.md

Instructions for AI coding agents working in `jeda-app/`.

## Project Overview
- **App:** **Jeda** — Android digital wellbeing app that detects doomscrolling and delivers progressive mindful friction.
- **Stack:** Kotlin, Jetpack Compose, Material 3, Hilt, Room, Preferences DataStore, WorkManager, Supabase PostgREST.

## Build & Test Commands
Run all Gradle commands from `jeda-app/` (Windows PowerShell):
- **Build Debug APK:** `.\gradlew.bat assembleDebug`
- **Run Unit Tests:** `.\gradlew.bat testDebugUnitTest`
- **Compile Kotlin Only:** `.\gradlew.bat compileDebugKotlin`

## Architecture & Boundaries
Inside `app/src/main/java/com/chandramawas/jeda/`:
- `domain/` — Mamdani fuzzy inference engine (`domain/fuzzy/`), cross-app session tracker (`domain/session/`), models, and use cases. Keep domain logic decoupled from Compose UI.
- `data/` — Room database (`JedaDatabase`), DAOs/entities, `JedaPreferences` (DataStore), `LocalCsvExporter`, `TelemetryRepository`, and `TelemetrySyncWorker`.
- `service/` — `JedaAccessibilityService`, `ScreenStateReceiver`, and `FrictionOverlayManager` (WindowManager overlays for `MILD_TINT`, `NUDGE_PILL`, and `MINDFUL_PAUSE`).
- `ui/` — Jetpack Compose screens, navigation (`JedaNavGraph`), and design tokens (`ui/theme/Theme.kt`).

## Design System & Copywriting
Follow [DESIGN.md](DESIGN.md) for all visual and UX decisions:
- **Theme:** Warm Eucalyptus & Sand (`Light` + `Dark`), WCAG AA contrast, `4dp` spacing grid (`JedaSpacing`), `12dp` cards with `1dp` hairline borders (`JedaCard`), full-pill `48dp` CTAs (`JedaPrimaryButton`, `JedaSecondaryButton`), and `JedaStatusBadge`.
- **Overlays:** `FrictionOverlayManager` uses `#121F1B` (`overlay-scrim`) and follows system Light/Dark mode.

## Rules & Constraints
### Do
- Reuse `JedaCard`, `JedaPrimaryButton`, `JedaSecondaryButton`, `JedaStatusBadge`, `JedaSpacing`, `MaterialTheme.colorScheme`, and `LocalJedaColors` from `ui/theme/Theme.kt`.
- Keep user-facing Indonesian copy warm, empathetic, and non-judgmental.
- Preserve the **Zero Content Capture** privacy boundary in `JedaAccessibilityService` (never read or log chat/screen text).

### Don't
- Do **not** hardcode hex colors, `dp`, or `sp` values in Compose screens outside `Theme.kt`.
- Do **not** use developer or research jargon (e.g., *telemetry*, *fuzzy score*, *Mamdani*, *L1/L2/L3*, *accessibility node*) on user-facing screens (`DashboardScreen`, `TargetAppsScreen`, `OnboardingScreen`, `SettingsScreen`, `FrictionOverlayManager`) — keep technical terms strictly inside the hidden researcher menu (`ResearchDemoScreen`).
- Do **not** use guilt-tripping copy, alarmist red visuals, or bright neon gradients in friction overlays.
- Do **not** add new Gradle dependencies or alter Room schema versions without explicit user confirmation.
