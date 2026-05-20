# PyLauncher 🐍

**.py Datei antippen → Run → fertig.**

Eine native Android-App die Python-Skripte über Termux ausführt.
Kein Skulpt, echter CPython 3.x, alle pip-Pakete funktionieren.

---

## So funktioniert es

```
PyLauncher  →  übergibt Skriptpfad  →  Termux (CPython)  →  Ausgabe
```

Termux ist der echte Python-Interpreter. PyLauncher ist die schöne
Benutzeroberfläche davor.

---

## Voraussetzungen auf dem Handy (einmalig)

### 1. Termux installieren
**Aus F-Droid** (nicht Play Store — die Play Store Version ist veraltet):
→ https://f-droid.org/packages/com.termux/

### 2. Python in Termux installieren
Termux öffnen und eingeben:
```bash
pkg update && pkg upgrade
pkg install python
```

### 3. Termux für externe Apps freischalten
```bash
echo "allow-external-apps=true" >> ~/.termux/termux.properties
```
Dann Termux **komplett schließen** (aus Recents entfernen) und neu öffnen.

### 4. Speicherzugriff freischalten (für Dateien auf /sdcard)
```bash
termux-setup-storage
```
→ Berechtigung erlauben

---

## APK bauen

### Option A: Android Studio (empfohlen)

1. **Android Studio** installieren: https://developer.android.com/studio
2. ZIP entpacken → Ordner `PyLauncher` in Android Studio öffnen
3. Gradle sync abwarten (~2 Minuten)
4. **Build → Build Bundle(s) / APK(s) → Build APK(s)**
5. APK liegt in: `app/build/outputs/apk/debug/app-debug.apk`

### Option B: Kommandozeile (Linux/Mac/WSL)

```bash
cd PyLauncher

# Gradle Wrapper ausführbar machen
chmod +x gradlew

# Debug APK bauen
./gradlew assembleDebug

# APK liegt hier:
# app/build/outputs/apk/debug/app-debug.apk
```

### Option C: Auf Windows ohne WSL

```cmd
cd PyLauncher
gradlew.bat assembleDebug
```

---

## APK auf Handy installieren

### Per USB:
```bash
adb install app/build/outputs/apk/debug/app-debug.apk
```

### Per Datei:
1. APK auf Handy kopieren (USB / Google Drive / Telegram)
2. In Datei-Manager antippen
3. *Unbekannte Quellen erlauben* → Installieren

---

## Projektstruktur

```
PyLauncher/
├── app/
│   ├── build.gradle                          ← App-Konfiguration
│   └── src/main/
│       ├── AndroidManifest.xml               ← Berechtigungen, Activities
│       ├── java/com/pylauncher/app/
│       │   ├── MainActivity.java             ← Hauptbildschirm
│       │   ├── OutputActivity.java           ← Termux-Ausgabe
│       │   ├── TermuxRunner.java             ← Termux RUN_COMMAND
│       │   ├── RecentFilesManager.java       ← Verlauf (SharedPreferences)
│       │   ├── RecentFilesAdapter.java       ← RecyclerView Adapter
│       │   └── FileUtils.java                ← URI → Pfad (Android 5-15)
│       └── res/
│           ├── layout/
│           │   ├── activity_main.xml         ← Hauptbildschirm Layout
│           │   ├── activity_output.xml       ← Terminal Layout
│           │   └── item_recent_file.xml      ← Verlaufs-Item
│           └── values/
│               ├── colors.xml                ← Dark Mode Farben
│               ├── themes.xml                ← Material Dark Theme
│               └── strings.xml               ← Texte (Deutsch)
├── build.gradle                              ← Root Gradle
└── settings.gradle
```

---

## Kompatibilität

| Android Version | Status |
|---|---|
| 5.0 – 6.0 (API 21-23) | ✅ |
| 7.0 – 8.1 (API 24-27) | ✅ |
| 9.0 – 10 (API 28-29)  | ✅ |
| 11 – 12 (API 30-32)   | ✅ |
| 13 – 14 (API 33-34)   | ✅ |
| Architektur           | ARM64-v8a, x86_64 |

---

## Häufige Probleme

| Problem | Lösung |
|---|---|
| "Termux nicht gefunden" | Termux aus F-Droid installieren |
| Skript startet nicht | `allow-external-apps=true` in termux.properties setzen |
| Datei nicht lesbar | `termux-setup-storage` in Termux ausführen |
| "python3 not found" | In Termux: `pkg install python` |
| APK lässt sich nicht installieren | Einstellungen → Sicherheit → Unbekannte Quellen |
| Gradle sync schlägt fehl | JDK 17 installieren, JAVA_HOME setzen |
