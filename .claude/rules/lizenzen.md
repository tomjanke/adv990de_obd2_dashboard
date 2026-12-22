---
paths:
  - "app/src/**/ui/licenses/**"
  - "app/src/**/LicenseFiles*"
  - "docs/licenses/**"
  - "LICENSE"
  - "NOTICE"
---

# Regeln: Open-Source-Lizenzen

### Open-Source-Lizenzen in der App (seit v1.24.9)

`ui/licenses/`: Seite „Open-Source-Lizenzen“ (Route `Screen.Licenses`, Eltern-Tab Einstellungen, Einstieg über eine Zeile der App-Info). `LICENSED_COMPONENTS` ist von Hand gepflegt nach dem, was im Release-APK landet (R8-Mapping geprüft: AndroidX, Kotlin/Coroutines,
Okio, Dagger/Hilt, Sentry; dazu die zwei Schriften). **`LicenseCatalogTest` zwingt jede neue direkte Abhängigkeit zu einem Eintrag** (Gruppen aus `app/build.gradle.kts` + `libs.versions.toml`). Die Lizenztexte liegen in `docs/licenses/` (Apache 2.0 von apache.org,
MIT von Sentry **mit beiden Copyright-Zeilen des Originals** — Sentry und ANRWatchDog —, beide OFL) und sind per `sourceSets["main"].assets.directories.add(rootProject.file("docs/licenses").path)` (seit v1.27.1 — `LicenseCatalogTest` hält den Wortlaut fest) zugleich die Assets der App — eine Quelle für Repo und APK; `LicensesScreenTest` liest sie aus dem echten APK.
Eine neue Lizenzart: Datei in `docs/licenses/`, `LicenseKind`, Komponente.

**Die eigene Lizenz (seit 2026-11-03, Entscheidung des Nutzers: Apache-2.0, Copyright „2026 adv990de“):** `LICENSE` im Wurzelverzeichnis ist eine **byte-gleiche Kopie** von `docs/licenses/Apache-2.0.txt` (GitHub erkennt die Lizenz nur an der Datei im Wurzelverzeichnis, die App liefert den Text aus `docs/licenses/` aus), `NOTICE` nennt den Rechteinhaber, das README hat den Abschnitt „Lizenz“; `RepositoryLicenseTest` (3 Tests) hält alle drei zusammen. Apache-2.0 wurde empfohlen, weil die kopierten Material-Symbole in `AppIcons.kt` und fast alle Abhängigkeiten dieselbe Lizenz tragen; verworfen: MIT (ginge, die Symbole behielten ihren Apache-Hinweis) und GPL-3.0 (Copyleft). **Nicht gebaut:** ein Hinweis auf die eigene Lizenz in der App (die Lizenzseite listet nur mitgelieferte Fremdkomponenten) und Quelltext-Kopfzeilen mit Copyright (für Apache-2.0 nicht vorgeschrieben). Wechselt der Name in der Copyright-Zeile, ändern sich `NOTICE` und der README-Abschnitt; die Git-Autorenzeilen sind davon unabhängig (s. „Umschreiben der Historie“).
