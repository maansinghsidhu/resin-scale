# ResinScale — Epoxy Volume, Ratio & Pour Depth Studio

Precision epoxy resin calculator, stoichiometric Part A/B gram scale converter, and layered pour-depth exotherm workbench for river-table woodworkers, resin artists, and shop fabricators.

## Key Features
- **Interactive Layered Pour Depth Cross-Section Canvas**: Drag pour depth or auto-split passes to stay safely beneath each resin system's thermal exotherm ceiling.
- **Multi-Geometry Engine**: River channels (tapered trapezoidal profiles with live-edge wood displacement), rectangular slabs, cylinders, spheres, and custom polygon molds.
- **Stoichiometric Mix & Scale Tare Converter**: Converts `1:1`, `2:1`, `3:1` volume and `100:45` weight ratios using Part A & B specific gravities into exact gram scale targets.
- **Pot-Life & Gel-Time Countdown Notification**: Temperature-adjusted working time with interactive `+5m` and `Poured` notification actions plus haptic gel warnings.
- **Gemini 2.5 Flash Slab Void Photo Analyzer (Pro)**: Estimates live-edge river void %, channel geometry, and multi-layer pour plan from a slab photo.
- **Exports & Cloud Sync**: Mix-ticket text, formula-safe CSV breakdown, branded Pro PDF quote sheets, and optional tenant-isolated Google Sign-In Firestore sync.

## Privacy & Offline First
ResinScale runs 100% offline with zero ads and zero mandatory sign-in. Cloud sync and Gemini photo estimation are strictly opt-in. See [PRIVACY_POLICY.md](PRIVACY_POLICY.md).

## Localized Documentation
Translations are available under `docs/i18n/` for `es`, `pt-BR`, `fr`, `de`, `it`, `ja`, `ko`, `zh-CN`, `hi`, `id`, `tr`, and `ar`.

## Build From Source
```bash
./gradlew assembleDebug
```
