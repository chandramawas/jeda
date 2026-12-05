---
name: "Jeda Design System"
description: "Warm Eucalyptus & Sand digital wellbeing design system for the Jeda Android application, supporting Light and Dark modes with progressive friction overlays."
colors:
  primary: "#2F6B5E"
  primary-pressed: "#24544A"
  on-primary: "#FFFFFF"
  secondary: "#5C6B64"
  on-secondary: "#FFFFFF"
  surface: "#F7F5F0"
  surface-elevated: "#FFFFFF"
  surface-muted: "#EDEAE2"
  text: "#1D2421"
  text-muted: "#525C57"
  border: "#DDD8CE"
  overlay-scrim: "#121F1B"
  friction-low: "#2F6B5E"
  friction-low-bg: "#E6F0EC"
  friction-medium: "#9A6318"
  friction-medium-bg: "#FBF2E1"
  friction-high: "#A84E3B"
  friction-high-bg: "#FAECE8"
  dark-primary: "#7EC4B2"
  dark-primary-pressed: "#97D2C3"
  dark-on-primary: "#111A17"
  dark-secondary: "#97A69F"
  dark-on-secondary: "#111A17"
  dark-surface: "#121715"
  dark-surface-elevated: "#1A221F"
  dark-surface-muted: "#232E2A"
  dark-text: "#EAE8E3"
  dark-text-muted: "#A3ACA7"
  dark-border: "#2D3834"
  dark-overlay-scrim: "#121F1B"
  dark-friction-low: "#7EC4B2"
  dark-friction-low-bg: "#182B25"
  dark-friction-medium: "#E6B86E"
  dark-friction-medium-bg: "#2B2314"
  dark-friction-high: "#E5988B"
  dark-friction-high-bg: "#2E1B18"
typography:
  display-md:
    fontFamily: "Plus Jakarta Sans, sans-serif"
    fontSize: "24sp"
    fontWeight: "600"
    lineHeight: "1.25"
    letterSpacing: "-0.015em"
  h1:
    fontFamily: "Plus Jakarta Sans, sans-serif"
    fontSize: "20sp"
    fontWeight: "600"
    lineHeight: "1.3"
    letterSpacing: "-0.01em"
  h2:
    fontFamily: "Plus Jakarta Sans, sans-serif"
    fontSize: "16sp"
    fontWeight: "600"
    lineHeight: "1.35"
  body-md:
    fontFamily: "Inter, sans-serif"
    fontSize: "15sp"
    fontWeight: "400"
    lineHeight: "1.5"
  body-sm:
    fontFamily: "Inter, sans-serif"
    fontSize: "13sp"
    fontWeight: "400"
    lineHeight: "1.45"
  label-md:
    fontFamily: "Plus Jakarta Sans, sans-serif"
    fontSize: "14sp"
    fontWeight: "600"
    lineHeight: "1.2"
  stat-num:
    fontFamily: "Inter, sans-serif"
    fontSize: "28sp"
    fontWeight: "700"
    lineHeight: "1.15"
    fontFeature: "tnum"
spacing:
  xs: "4dp"
  sm: "8dp"
  md: "16dp"
  lg: "24dp"
  xl: "32dp"
  2xl: "48dp"
rounded:
  sm: "8dp"
  md: "12dp"
  lg: "16dp"
  xl: "24dp"
  full: "9999dp"
motion:
  ui-transition:
    duration: "250ms"
    delay: "0ms"
    timingFunction: "cubic-bezier(0.22, 1, 0.36, 1)"
  sheet-enter:
    duration: "350ms"
    delay: "0ms"
    timingFunction: "cubic-bezier(0.22, 1, 0.36, 1)"
  breathing-cycle:
    duration: "4000ms"
    delay: "0ms"
    timingFunction: "ease-in-out"
components:
  button-primary:
    backgroundColor: "{colors.primary}"
    textColor: "{colors.on-primary}"
    typography: "{typography.label-md}"
    rounded: "{rounded.full}"
    padding: "{spacing.md} {spacing.lg}"
    height: "48dp"
  button-primary-pressed:
    backgroundColor: "{colors.primary-pressed}"
    textColor: "{colors.on-primary}"
  button-secondary:
    backgroundColor: "{colors.surface-muted}"
    textColor: "{colors.text}"
    typography: "{typography.label-md}"
    rounded: "{rounded.full}"
    padding: "{spacing.md} {spacing.lg}"
    height: "48dp"
  button-ghost:
    backgroundColor: "transparent"
    textColor: "{colors.text-muted}"
    typography: "{typography.label-md}"
    rounded: "{rounded.full}"
    padding: "{spacing.sm} {spacing.md}"
    height: "44dp"
  card-stat:
    backgroundColor: "{colors.surface-elevated}"
    textColor: "{colors.text}"
    rounded: "{rounded.md}"
    padding: "{spacing.md}"
  row-target-app:
    backgroundColor: "{colors.surface-elevated}"
    textColor: "{colors.text}"
    rounded: "{rounded.md}"
    padding: "{spacing.md}"
  overlay-nudge-pill:
    backgroundColor: "{colors.surface-elevated}"
    textColor: "{colors.text}"
    rounded: "{rounded.full}"
    padding: "{spacing.sm} {spacing.md}"
  overlay-friction:
    backgroundColor: "{colors.surface-elevated}"
    textColor: "{colors.text}"
    rounded: "{rounded.xl}"
    padding: "{spacing.lg}"
  badge-friction-low:
    backgroundColor: "{colors.friction-low-bg}"
    textColor: "{colors.friction-low}"
    typography: "{typography.body-sm}"
    rounded: "{rounded.full}"
    padding: "{spacing.xs} {spacing.sm}"
  badge-friction-medium:
    backgroundColor: "{colors.friction-medium-bg}"
    textColor: "{colors.friction-medium}"
    typography: "{typography.body-sm}"
    rounded: "{rounded.full}"
    padding: "{spacing.xs} {spacing.sm}"
  badge-friction-high:
    backgroundColor: "{colors.friction-high-bg}"
    textColor: "{colors.friction-high}"
    typography: "{typography.body-sm}"
    rounded: "{rounded.full}"
    padding: "{spacing.xs} {spacing.sm}"
  nav-bottom:
    backgroundColor: "{colors.surface-elevated}"
    textColor: "{colors.text-muted}"
    height: "64dp"
  chip-preset:
    backgroundColor: "{colors.surface-muted}"
    textColor: "{colors.text-muted}"
    typography: "{typography.body-sm}"
    rounded: "{rounded.full}"
    padding: "{spacing.sm} {spacing.md}"
  chip-preset-selected:
    backgroundColor: "{colors.primary}"
    textColor: "{colors.on-primary}"
    typography: "{typography.body-sm}"
    rounded: "{rounded.full}"
    padding: "{spacing.sm} {spacing.md}"
---

## Overview

Jeda is an Android digital wellbeing companion that helps people notice mindless scrolling and take intentional pauses without guilt or visual overwhelm.

- **Aesthetic Direction**: Warm Eucalyptus & Sand — calm, organic, low-stimulation, and spacious. The interface acts as a quiet, paper-warm breath between fast, high-arousal social feeds.
- **Theme Support**: Dual Light and Dark modes, automatically following the system setting across both the main app and floating friction overlays.
- **Accessibility Target**: WCAG AA minimum (`>= 4.5:1` for body text, `>= 3:1` for large text and interactive UI elements).

## Colors

Jeda uses a **Warm Eucalyptus & Sand** palette that replaces sterile clinical whites and harsh blacks with warm paper-sand and deep eucalyptus-charcoal surfaces, paired with earthy semantic tokens for progressive friction.

- **Primary Eucalyptus** (`{colors.primary}` light / `{colors.dark-primary}` dark): Reserved for primary actions, active navigation indicators, and breathing focus rings.
- **Surfaces** (`{colors.surface}`, `{colors.surface-elevated}`, `{colors.surface-muted}` and `dark-*` equivalents): Light mode uses a warm sand-paper canvas (`#F7F5F0`) for gentle readability; Dark mode uses deep eucalyptus-charcoal (`#121715`) to minimize night glare.
- **Typography Ink** (`{colors.text}`, `{colors.text-muted}` and `dark-*` equivalents): Warm charcoal and muted sage-slate tones tuned to pass WCAG AA on all surface levels.
- **Progressive Overlay Scrim** (`{colors.overlay-scrim}` / `{colors.dark-overlay-scrim}`): Deep Eucalyptus Tint (`#121F1B`) rendered behind floating overlays at progressive alpha levels (`15%–45%` for `MILD_TINT`, `55%` for `NUDGE_PILL`, `65%` for `MINDFUL_PAUSE`) to quiet busy third-party feeds.
- **Semantic Friction States**:
  - **Low / Calm** (`{colors.friction-low}` on `{colors.friction-low-bg}`): Indicates unhurried usage.
  - **Medium / Gentle Pause** (`{colors.friction-medium}` on `{colors.friction-medium-bg}`): Warm ochre signaling a mindful check-in (`NUDGE_PILL`).
  - **High / Reflect** (`{colors.friction-high}` on `{colors.friction-high-bg}`): Soft clay/terracotta for stronger pause prompts (`MINDFUL_PAUSE`) — warm and non-alarmist instead of bright red.

## Typography

Jeda pairs **Plus Jakarta Sans** for headings and interactive labels with **Inter** for body copy and numeric telemetry, creating a warm, approachable, and scannable hierarchy.

- **Headings** (`{typography.display-md}`, `{typography.h1}`, `{typography.h2}`): Use Plus Jakarta Sans at SemiBold (`600`) with tight letter-spacing for clear visual anchors.
- **Body Copy** (`{typography.body-md}`, `{typography.body-sm}`): Use Inter at Regular (`400`) with generous `1.5` line-height so reflection prompts feel unhurried.
- **Numeric Stats** (`{typography.stat-num}`): Uses `tnum` (`tabular-nums`) so countdown timers and daily pause counters never jitter horizontally as digits update.

## Layout

Jeda uses an **airy, spacious** layout built on a `4dp` base unit (`{spacing.xs}` through `{spacing.2xl}`).

- **Screen Margins**: Maintain `{spacing.md}` (`16dp`) to `{spacing.lg}` (`24dp`) horizontal padding on all primary screens so content breathes comfortably on mobile viewports.
- **Section & Card Rhythm**: Separate distinct content groups with `{spacing.lg}` (`24dp`) vertical gaps and `{spacing.md}` (`16dp`) internal card padding.
- **Touch Targets**: Keep all interactive controls at a minimum height of `44dp`–`48dp` for effortless one-handed use.

## Elevation & Depth

Jeda relies on **tonal surface layering** and subtle `1dp` hairline borders (`{colors.border}` / `{colors.dark-border}`) rather than heavy drop shadows.

- **Cards & Rows**: Place `{colors.surface-elevated}` cards directly on `{colors.surface}` with a `1dp` hairline border.
- **Floating Overlays**: Reserve soft elevation shadows strictly for floating friction overlays (`overlay-nudge-pill`, `overlay-friction`) layered above `{colors.overlay-scrim}`.

## Shapes

Corner radii follow a **softly rounded** geometry that feels organic and welcoming without looking cartoonish.

- **Cards & List Rows**: `{rounded.md}` (`12dp`).
- **Mindful Pause Overlay**: `{rounded.xl}` (`24dp`) outer corners for a gentle, pillow-like presence.
- **Buttons, Nudge Pill, Badges & Preset Chips**: `{rounded.full}` (`9999dp` pill shape) to distinguish interactive actions and status pills from static containers.

## Motion & Micro-interaction

Motion in Jeda is **calm and intentional**, deliberately slower than fast-paced social feeds.

- **UI Transitions** (`{motion.ui-transition}`): `250ms` with a smooth decelerating curve (`cubic-bezier(0.22, 1, 0.36, 1)`).
- **Intervention Overlays** (`{motion.sheet-enter}`): `350ms` unhurried entrance so the pause feels supportive rather than jarring.
- **Breathing Guide** (`{motion.breathing-cycle}`): `4000ms` symmetric `ease-in-out` rhythm for inhale/exhale cues during friction pauses.
- **Reduced Motion**: Respect Android's animator duration scale / reduced-motion preferences by falling back to gentle opacity crossfades (`<= 100ms`).

## Voice & Content Strategy

Jeda speaks like a **warm, non-judgmental mindfulness companion** in Indonesian (with clear English equivalents where needed).

- **Tone**: Empathetic, calm, and respectful of user agency. Ask gentle questions (*"Sudah cukup scroll-nya?"*, *"Ambil napas sebentar?"*) rather than issuing commands.
- **Human-First Language**: All user-facing screens (`Dashboard`, `Target Apps`, `Onboarding`, `Settings`, and `Friction Overlay`) must use natural, everyday language.
- **Researcher / Hidden Menu Exception**: Technical or study-specific terminology (e.g., fuzzy scores, window metrics, telemetry logs) is permitted **only** inside the hidden menu built for researchers/participants (`ResearchDemoScreen`).
- **Capitalization**: Use sentence case for headings, buttons, and helper text.

## Components

Core Jetpack Compose and Android Overlay components mapped to design tokens:

- **Primary, Secondary & Ghost Buttons** (`button-primary`, `button-primary-pressed`, `button-secondary`, `button-ghost`): Full-pill `48dp` CTAs. Use `button-primary` for the single most helpful action (e.g., *"Tutup Aplikasi"* or *"Ambil Jeda"*), and `button-ghost` for low-emphasis dismissal (*"Lanjut sebentar"*).
- **Friction Overlays** (`overlay-nudge-pill`, `overlay-friction`): Progressive overlays rendered by `@app/src/main/java/com/chandramawas/jeda/service/overlay/FrictionOverlayManager.kt` over `{colors.overlay-scrim}`, following the system Light/Dark theme. Pairs a breathing indicator (`{motion.breathing-cycle}`), a calm prompt, and at most one primary CTA.
- **Dashboard Stat Cards** (`card-stat`): Elevated cards on `@app/src/main/java/com/chandramawas/jeda/ui/dashboard/DashboardScreen.kt` displaying `{typography.stat-num}` metrics with `{spacing.md}` padding.
- **Target App Toggle Rows** (`row-target-app`): List rows on `@app/src/main/java/com/chandramawas/jeda/ui/apps/TargetAppsScreen.kt` with app icon, label, and Material 3 switch.
- **Friction-Level Status Badges** (`badge-friction-low`, `badge-friction-medium`, `badge-friction-high`): Pill badges communicating current scroll intensity without alarmist styling.
- **Bottom Navigation & Preset Chips** (`nav-bottom`, `chip-preset`, `chip-preset-selected`): Persistent `64dp` bottom bar defined in `@app/src/main/java/com/chandramawas/jeda/ui/navigation/JedaNavGraph.kt`, and pill chips for sensitivity presets on `@app/src/main/java/com/chandramawas/jeda/ui/settings/SettingsScreen.kt`.

## Do's and Don'ts

- **Do** reference semantic tokens (`{colors.primary}`, `{colors.overlay-scrim}`, `{spacing.md}`, `{rounded.md}`) via `@app/src/main/java/com/chandramawas/jeda/ui/theme/Theme.kt` instead of hardcoding hex colors, `dp`, or `sp` values.
- **Do** keep user-facing copy warm, conversational, and free of technical jargon.
- **Don't** use developer-coded copywriting (e.g., *"telemetry"*, *"fuzzy score"*, *"accessibility node"*, *"Mamdani"*) on any user-facing screen — keep those strictly inside the hidden researcher/participant menu (`ResearchDemoScreen`).
- **Don't** use guilt-tripping, shaming, or alarmist red-flash visuals in friction overlays.
- **Don't** use bright/saturated neon gradients or high-arousal animations that mimic the addictive feeds Jeda helps users step away from.
