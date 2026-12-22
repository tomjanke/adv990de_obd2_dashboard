---
paths:
  - "gradle/**"
  - "*.gradle.kts"
  - "app/*.gradle.kts"
  - "gradle.properties"
---

# Regeln: Build-Integrität

### Build-Integrität: Prüfsummen (seit v1.24.9)

**Vollfassung (Update-Chronik 2026-10 bis 2026-11 mit Versionen, Quellen, Läufen, Messungen):** `docs/claude-history/abschnitte-vollfassung.md`; die langen Update-Absätze 1.44.17 in `docs/claude-history/lange-absaetze.md` (Nr. 12). Hier nur Regeln und Fallen.

- **Gradle-Distribution:** `distributionSha256Sum` in `gradle/wrapper/gradle-wrapper.properties`. Wird die Version angehoben, Summe und `BuildIntegrityTest` gemeinsam ändern.
- **Abhängigkeiten und Plugins:** `gradle/verification-metadata.xml` (SHA-256). Gradle bricht ab, wenn ein Artefakt nicht passt oder **fehlt**. **Neue oder aktualisierte Abhängigkeit → Metadaten neu schreiben, und zwar MIT `--refresh-dependencies`:** `./gradlew --refresh-dependencies --write-verification-metadata sha256 --continue :app:assembleDebug :app:assembleRelease :app:testDebugUnitTest :app:assembleDebugAndroidTest help`. Ohne den Schalter fehlen Einträge, die nur beim frischen Auflösen gebraucht werden (z. B. Eltern-POMs); das zeigt erst ein späterer frischer Build. Ausnahme nur für ein Patch-Update ohne neue externe Abhängigkeiten. `BuildIntegrityTest` hält Summe, Verifikation an und dass jede direkte Abhängigkeit verifizierte Artefakte hat.
- **Lint-Tasks nicht in denselben Sammellauf** (`lintAnalyze…` scheitert dort mit einem internen Lint-Fehler bzw. einem Rennen mit `assembleDebugAndroidTest`): separat mit `--no-parallel` laufen lassen.
- **Das JDK lädt Gradle nie von selbst** (`org.gradle.java.installations.auto-download=false`): für Toolchain-Downloads gibt es keine Prüfsumme. Fehlt das JetBrains-JDK 21, bricht der Build ab; bewusst nachladen mit `-Porg.gradle.java.installations.auto-download=true help`.
- **`aapt2` hat je Betriebssystem ein eigenes Jar:** Gradle schreibt nur die Summe des eigenen Systems. **Bei jedem AGP-Update** die Summen von `-linux.jar` und `-windows.jar` von `dl.google.com/android/maven2/com/android/tools/build/aapt2/<Version>/` (`.jar.sha256` von Google) von Hand nachtragen; `BuildIntegrityTest` („aapt2 … macOS, Linux and Windows“) schlägt sonst an.
- **Kotlin hat zwei Stellen:** `kotlin` im Catalog (Compose-Compiler-Plugin, `kotlin-test`) und der `kotlin-gradle-plugin`-Pin im `buildscript`-Block des Root-`build.gradle.kts` (kann den Catalog nicht lesen); `BuildIntegrityTest` hält beide gleich.
- **Stand der Toolchain (2026-11-30, 1.52.3):** Gradle 9.9.3, AGP 9.5.3, Kotlin 2.4.21, KSP 2.3.13, Compose-BOM 2026.11.01 (Compose 1.13.0, **Material3 1.5.0**), `compileSdk` 37.1 (`compileSdk { version = release(37) { minorApiLevel = 1 } }`), `targetSdk` 37. `ReleaseDocsConsistencyTest` hält READMEs und CLAUDE.md gleich `app/build.gradle.kts` (`targetSdk N / compileSdk N`). **Material3 1.5.0 markiert die alten Überladungen von `ListItem`, `Slider` und `rememberModalBottomSheetState` als veraltet; nicht umgestellt (nicht bestellt, rund 40 Compiler-Warnungen).**
- **targetSdk 37 (Android 17):** Bluetooth-RFCOMM-`read()` liefert beim Verbindungsabriss -1 statt `IOException` — `ElmController.readResponse` behandelt das Ende des Datenstroms vor dem Prompt als `ConnectionLost` (s. „Zeitlimit-Richtlinie und Altbytes“). Android-17-Änderungen „für alle Apps“ gelten auf dem Pixel (API 37) unabhängig vom Ziel; ältere Android-Versionen sind nicht geprüft (Entscheidung des Nutzers: nicht notwendig).
- **`hiltViewModel`** liegt seit hilt-navigation-compose 1.3 in `androidx.hilt.lifecycle.viewmodel.compose` (der alte Import ist deprecated).
- **Annahme-Test und API-Stufe:** die API-Stufe schränkt `@SdkSuppress` ein, nicht `assumeTrue` (AGP 9.4 schrieb einen verletzten Annahme-Test als `<failure>` ins XML); `CodeHygieneSourceTest` verbietet `assumeTrue(… SDK_INT …)` in `androidTest`.
- **Update-Vorgehen:** Versionen bei Google Maven, Maven Central und services.gradle.org abfragen, Kompatibilität in den Release Notes lesen, Prüfsummen neu schreiben, danach Gate (JVM frisch), Geräte-Suite und Lint (Debug und Release); Sentry ist in den Releases ohne DSN nicht aktiv, die Version steckt trotzdem im APK.
