# ResinScale — Design Identity & Visual System

## 1. Brand Archetype: *Translucent Amber Pour Studio*
ResinScale is a precision epoxy workshop instrument crafted for woodworkers, river-table builders, resin artists, and countertop fabricators. Rather than a cluttered ad-filled gallery or sterile spreadsheet, the interface evokes a studio worktable where deep teal-slate resin meets warm liquid amber catalyst and laboratory-grade monospace measurements.

## 2. Verified Light & Dark Color Palette (WCAG AA >= 4.5:1)
- **Light Mode (`#F4F8FA` Surface Canvas)**
  - `background` / `surface`: `#F4F8FA`
  - `surfaceContainerLowest`: `#FFFFFF`
  - `surfaceContainerLow`: `#EAF1F4`
  - `surfaceContainer`: `#E0EAEF`
  - `surfaceContainerHigh`: `#D5E2E8`
  - `onBackground` / `onSurface`: `#11181C` (Contrast > 14:1 on `#F4F8FA`)
  - `onSurfaceVariant`: `#3E5059` (Contrast > 7.2:1 on `#F4F8FA`)
  - `primary`: `#0E7C86` (`onPrimary`: `#FFFFFF`, Contrast 5.02:1)
  - `primaryContainer`: `#CBEFF2` (`onPrimaryContainer`: `#00373C`)
  - `secondary`: `#9A5E0A` (`onSecondary`: `#FFFFFF`, Contrast 5.08:1; amber surface highlights `#D48C2A` paired with dark `#1D1304` ink)
  - `secondaryContainer`: `#FCE3BD` (`onSecondaryContainer`: `#331D00`)
  - `tertiary`: `#2E5F73` (`onTertiary`: `#FFFFFF`)
  - `error`: `#BA1A1A` (`onError`: `#FFFFFF`, Contrast 6.39:1)

- **Dark Mode (`#11181C` Surface Canvas)**
  - `background` / `surface`: `#11181C`
  - `surfaceContainerLowest`: `#0B1013`
  - `surfaceContainerLow`: `#162026`
  - `surfaceContainer`: `#1C2930`
  - `surfaceContainerHigh`: `#24343D`
  - `onBackground` / `onSurface`: `#EDF4F7` (Contrast > 14:1 on `#11181C`)
  - `onSurfaceVariant`: `#B2C4CD` (Contrast > 8.6:1 on `#11181C`)
  - `primary`: `#4AD0DC` (`onPrimary`: `#00363B`, Contrast 9.2:1)
  - `primaryContainer`: `#0E7C86` (`onPrimaryContainer`: `#F0FDFF`)
  - `secondary`: `#F0B354` (`onSecondary`: `#2A1900`, Contrast 9.6:1)
  - `secondaryContainer`: `#6B4206` (`onSecondaryContainer`: `#FFDFB3`)
  - `tertiary`: `#8ACAE2` (`onTertiary`: `#003546`)
  - `error`: `#FFB4AB` (`onError`: `#690005`)

- **Semantic Exotherm & Cure Tokens**
  - Safe Pour Zone: `#16805B` (Light) / `#4DD39F` (Dark)
  - Caution (80–100% Max Pour Depth): `#B86B00` (Light) / `#F5A623` (Dark)
  - Exotherm Risk (>100% Max Single-Pour Depth): `#BA1A1A` (Light) / `#FF6B6B` (Dark)

- **Material You Dynamic Color:** Off by default so the Translucent Amber Pour Studio identity leads first impressions; optional toggle available in Studio Settings.

## 3. Typography & Tabular Numerals
- **Display & Headings:** `Sora` (bundled in `res/font/sora_semibold.ttf`)
- **UI Body & Labels:** `Plus Jakarta Sans` (bundled in `res/font/plus_jakarta_sans.ttf`)
- **Ratios, Grams, Volume & Timers:** `JetBrains Mono` (bundled in `res/font/jetbrains_mono.ttf`) with `fontFeatureSettings = "tnum"` on all numeric readouts so live typing and countdown timers never jitter horizontally.
- **Accessibility Scaling:** Layouts use scrollable containers, flexible `FlowRow` / `Column` fallbacks, and avoid fixed-height text clipping up to `150%` system `fontScale`.

## 4. Bespoke UX Architecture & Interactive Signature Controls
- **Navigation Paradigm:** *Layered Pour Depth Cross-Section & Ratio Workbench* with 4 dedicated workshop stations:
  1. **Pour Lab** (Instant-value geometry & depth workbench + Gemini 2.5 Flash slab photo void analyzer)
  2. **Catalyst** (Stoichiometric A/B gram converter, pigment/COGS pricing, live pot-life countdown & PDF/CSV mix-ticket exports)
  3. **Vault** (Saved pours, resin brand presets, mold dimension vault & batch waste analytics)
  4. **Studio** (Pro plans via Play Billing v8, optional Google multi-tenant cloud sync, theme & unit settings)
- **Signature Compose `Canvas`:** `PourDepthCrossSectionCanvas` — renders live cross-sectional mold geometry, submerged wood displacement silhouette, stacked translucent amber/teal pour layers, dashed max-exotherm ceiling line, and interactive vertical drag/tap depth scrubbing with haptic threshold ticks.
- **Native Android Superpower:**
  1. **Foreground Pot-Life & Gel-Time Countdown Notification** (`PotLifeTimerService`) with live countdown chronometer, haptic gel-time alert, and interactive **`+5m`** and **`Poured`** notification action buttons.
  2. **Jetpack Glance Home Screen Widget** (`ResinScaleWidget`) displaying current batch mix ratio, target Part A/B grams, and active pour status.
