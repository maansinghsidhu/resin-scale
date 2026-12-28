# ResinScale — Epoxidvolumen-, Verhältnis- & Gießtiefen-Studio

Präziser Epoxidharz-Rechner, stöchiometrischer Part A/B-Grammwaagen-Konverter und mehrschichtiger Gießtiefen-Exotherm-Arbeitsplatz für Flusstisch-Holzwerker, Harzkünstler und Werkstatt-Fabrikanten.

## Hauptfunktionen
- **Interaktiver mehrschichtiger Gießtiefen-Querschnitts-Canvas**: Gießtiefen ziehen oder Schichten automatisch aufteilen, um sicher unter der thermischen Exotherm-Grenze jedes Harzsystems zu bleiben.
- **Multi-Geometrie-Engine**: Flusskanäle (konische trapezförmige Profile mit Baumkanten-Holzverdrängung), rechteckige Platten, Zylinder, Kugeln und benutzerdefinierte Polygonformen.
- **Stöchiometrischer Misch- & Waagen-Tara-Konverter**: Konvertiert 1:1-, 2:1-, 3:1-Volumen- und 100:45-Gewichtsverhältnisse unter Verwendung spezifischer Gewichte von Teil A und B in exakte Gramm-Waagaziele.
- **Topfzeit- & Gelierzeit-Countdown-Benachrichtigung**: Temperaturangepasste Arbeitszeit mit interaktiven +5m- und Guss-Benachrichtigungsaktionen sowie haptischen Gel-Warnungen.
- **Gemini 2.5 Flash Platten-Hohlraum-Fotoanalysator (Pro)**: Schätzt Baumkanten-Flusshohlraum-%, Kanalgeometrie und mehrschichtige Gießpläne anhand eines Plattenfotos.
- **Exporte & Cloud-Sync**: Mischticket-Text, formelsichere CSV-Aufschlüsselung, markenbezogene Pro-PDF-Angebotsblätter und optionaler mandantenisoliertem Google-SignIn-Firestore-Sync.

## Datenschutz & Offline-First
ResinScale läuft zu 100% offline ohne Werbung und ohne obligatorische Anmelde-Sperre. Cloud-Sync und Gemini-Foto-Schätzung sind streng optisch optional. Siehe [PRIVACY_POLICY.md](PRIVACY_POLICY.md).

## Build aus Quellcode
`ash
./gradlew assembleDebug
`