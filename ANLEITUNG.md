# 🚀 APK bauen — Schritt für Schritt (nur Browser, kein PC nötig)

---

## Schritt 1 — GitHub Account erstellen

1. Öffne: **https://github.com/signup**
2. E-Mail eingeben → Passwort → Benutzername
3. E-Mail bestätigen
4. Fertig ✅

---

## Schritt 2 — Neues Repository erstellen

1. Auf **https://github.com** einloggen
2. Oben rechts auf **"+"** klicken → **"New repository"**
3. Name eingeben: `PyLauncher`
4. **Public** auswählen
5. Auf **"Create repository"** klicken

---

## Schritt 3 — Dateien hochladen

1. Im neuen Repository auf **"uploading an existing file"** klicken
   (oder: "Add file" → "Upload files")

2. Den ZIP entpacken — du siehst diese Ordner:
   ```
   PyLauncher/
   ├── .github/
   ├── app/
   ├── gradle/
   ├── build.gradle
   ├── settings.gradle
   └── ...
   ```

3. **Alle Dateien und Ordner** in das Upload-Fenster ziehen
   ⚠️ Wichtig: Die Dateien *innerhalb* von PyLauncher hochladen,
   nicht den PyLauncher-Ordner selbst!

4. Unten auf **"Commit changes"** klicken

---

## Schritt 4 — APK automatisch bauen

Der Build startet **automatisch** sobald du die Dateien hochlädst!

1. Auf den Reiter **"Actions"** klicken
2. Du siehst: **"Build APK"** — läuft gerade (gelber Kreis ⏳)
3. Warten (~5-8 Minuten)
4. Grüner Haken ✅ = fertig!

---

## Schritt 5 — APK herunterladen

1. Auf den grünen **"Build APK"** Eintrag klicken
2. Ganz unten auf der Seite: **"Artifacts"**
3. Auf **"PyLauncher-debug-APK"** klicken
4. ZIP wird heruntergeladen → entpacken → `app-debug.apk`

---

## Schritt 6 — APK auf Handy installieren

### Per USB-Kabel:
```
adb install app-debug.apk
```

### Ohne Kabel:
1. APK-Datei per Google Drive / Telegram / WhatsApp auf Handy schicken
2. Auf dem Handy antippen
3. **"Unbekannte Quellen erlauben"** → Installieren
   (Einstellungen → Sicherheit → Installationsquellen)

---

## Falls der Build rot wird (Fehler ❌)

1. Auf den roten Eintrag klicken
2. Auf **"build"** klicken
3. Den Fehlertext kopieren
4. Mir hier schicken — ich löse es sofort!

---

## Zusammenfassung

```
GitHub Account erstellen
        ↓
Repository "PyLauncher" erstellen
        ↓
ZIP entpacken + Dateien hochladen
        ↓
Actions → Build startet automatisch (~5 Min)
        ↓
APK herunterladen
        ↓
Auf Handy installieren ✅
```
