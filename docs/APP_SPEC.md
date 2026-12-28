# ResinScale (`resin-scale`) — Bespoke Commercial Google Play Specification

- **Global Portfolio Number:** App #67 of 150 (Wave 3 · Position #7/30)
- **Package ID:** `com.northfield.resinscale`
- **Google Play Title (`<= 30` chars):** `ResinScale: Epoxy Volume Calc`
- **Cluster & Pillar:** `A4` — Artisan Production, Culinary Business, CNC/Shop & Micro-Ag Operations (Pillar A — Field Trade & Solo-Business Estimators/Inspectors)
- **Research Rubric Score:** **91/100**
- **Firebase Blaze Project:** `fleet-04-maani`
- **Identity Platform Auth Tenant ID (`FIREBASE_TENANT_ID`):** `resin-scale-cbj1f`
- **Named Cloud Firestore Database ID (`FIRESTORE_DATABASE_ID`):** `resin-scale`
- **Privacy Policy URL:** `https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#resin-scale`

---

## 1. Market Research & Competitor Gap Evidence
- **Value Proposition:** Exact epoxy cubic-ounce volume, weight catalyst ratios & river-table pour costs.
- **Competitor Gap Verified:** Nearly all epoxy resin Play Store apps are static Pinterest-style photo galleries riddled with banner/interstitial ads; the few calculators available fail on multi-layer river-table voids, irregular/cylindrical molds, specific-gravity weight-vs-volume mix ratios, and exotherm thermal-runaway depth warnings.
- **Primary ASO Keyword:** `epoxy resin calculator`
- **Secondary ASO Keywords:** `river table resin volume`, `epoxy mix ratio weight`, `resin mold oz calculator`

## 2. Strictly Bespoke UX & Visual Identity (ZERO Starter Templates Allowed)
- **UX Navigation Paradigm (Build Ground-Up):** **Layered Pour Depth Cross-Section & Ratio Workbench**
- **Design Archetype:** Translucent Amber Pour Studio
- **Verified Light/Dark Brand Palette (`>= 4.5:1` WCAG Contrast):**
  - Light Surface: `#F4F8FA` · Dark Surface: `#11181C`
  - Primary Accent: `#0E7C86` · Secondary Accent: `#D48C2A`
- **Typography Pairing:** Sora (Display) + Plus Jakarta Sans (Body) + JetBrains Mono (Ratios & Grams) (use `fontFeatureSettings = "tnum"` on all numeric metrics/calculators).
- **Signature Custom Compose `Canvas` / Interactive Control:** Interactive Layered Pour Depth Cross-Section Canvas visualizing safe vs exotherm-risk zones per resin system
- **Native Android Superpower:** Foreground Pot-Life & Gel-Time Countdown Notification with interactive +5m / poured action buttons & Haptic mix-timer alerts
- **Permissions Policy:** `android.permission.POST_NOTIFICATIONS`

## 3. Core Pure-Kotlin Domain Engine
Multi-geometry resin volume & stoichiometric catalyst engine: computes exact cubic-inch / cm3 / fl-oz / gram requirements across rectangular slabs, tapered river channels (trapezoidal/bezier width profile), cylinders, spheres, and custom polygon molds with wood-displacement subtraction, converts 1:1 / 2:1 / 3:1 / 100:45 volume-vs-weight ratios using Part A & B specific gravities, checks max single-pour thickness against exotherm limits, and prices mica/alcohol pigment + hardener COGS.

## 4. Two-Tier Commercial Value & Monetization (Google Play Billing Library v8)

### Generous Free Tier (100% Offline-Capable, Zero Forced Login, Zero Ads)
- 100% offline epoxy volume & Part A/B weight/volume ratio calculator with zero ads or sign-in
- Supports river tables, deep-pour molds, cylinders & multi-layer pour thickness splitting
- Built-in exotherm depth warning & pot-life countdown alarm for safe curing
- Mix-ticket text & CSV material cost breakdown export

### High-Converting Paid Pro Tier (`com.android.billingclient:billing-ktx:8.0.0`)
- **Play Billing Product IDs & Pricing:**
  - Monthly Subscription (`resinscale_pro_monthly`): `$3.99/mo`
  - Annual Subscription (`resinscale_pro_yearly`): `$24.99/yr` *(highlighted best-value plan)*
  - Lifetime One-Time Unlock (`resinscale_pro_lifetime`): `$49.99`
- **Pro Features:**
- Gemini 2.5 Flash live-edge slab void photo estimator returning structured layer & volume JSON
- Multi-device pour history & custom resin brand preset sync via Google Sign-In & Cloud Firestore
- Client-ready branded PDF custom table/art quote & multi-layer pour schedule sheet
- Saved mold dimension vault, pigment/mica cost library & batch waste analytics
- **Firebase AI Logic (`com.google.firebase:firebase-ai` -> `gemini-2.5-flash`):**
  Multimodal river-table live-edge slab photo + scale reference analyzer via Gemini 2.5 Flash estimating void area %, multi-pour layer count, and structured JSON volume/resin budget.
  *(Must support deterministic offline/CI preview fallback when `google-services.json` is absent in untrusted PR CI or device is offline, and live `Firebase.ai.generativeModel("gemini-2.5-flash")` when `google-services.json` is present!)*
- **Multi-Device Cloud Sync (Identity Platform Tenant + Named Firestore DB):**
  - Tenant-scoped `FirebaseAuth`: `FirebaseAuth.getInstance().apply { tenantId = BuildConfig.FIREBASE_TENANT_ID }` + Google Credential Manager sign-in (strictly optional in Settings/Sync — never block cold start!).
  - Named `FirebaseFirestore`: `FirebaseFirestore.getInstance(FirebaseApp.getInstance(), BuildConfig.FIRESTORE_DATABASE_ID)` syncing owner-scoped collections (`resin_pours`, `resin_brand_systems`, `mold_library`) under `/users/{uid}/records/<collection>/items/{docId}`, `/users/{uid}/backups/{docId}`, `/users/{uid}/preferences/{docId}`, and `/users/{uid}/ai_history/{docId}`.

## 5. Required Skills for This App's Dedicated Builder Chat
- `android-design-craft`
- `ui-ux-craft`
- `firebase-ai-logic-basics`
- `firebase-auth-basics`
- `firestore-rules-author`
- `android-qa-testing`
- `android-release-aso`
- `release-readiness-gate`

## 6. Mandatory Maestro KVM E2E Flows
- `.maestro/01-river-table-void-calc.yaml`
- `.maestro/02-catalyst-ratio-exotherm.yaml`
- `.maestro/03-pro-pour-schedule-pdf.yaml`
