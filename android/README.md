# Palavras für Android

Native App (Kotlin, Jetpack Compose) zum Lernen von europäischem Portugiesisch: 1.225 Wörter mit Beispielsätzen, Karteikarten und Tippmodus mit Spaced Repetition, Quiz, Wortliste und Statistik. Ab Android 8. Die App braucht kein Internet und fordert keine Berechtigungen an.

## APK bauen

**GitHub Actions:** Bei jeder Änderung unter `android/` testet und baut der Workflow „Android-APK“ (`.github/workflows/android.yml`) die App und legt die APK als Artefakt `palavras-apk` ab.

**Lokal:** Den Ordner `android/` in Android Studio öffnen und starten, oder `./gradlew assembleRelease`. Die APK liegt danach unter `app/build/outputs/apk/release/`.

## Neue Version

`versionCode` und `versionName` in `app/build.gradle.kts` erhöhen. Das neue APK lässt sich über die alte App installieren, der Lernstand bleibt.

`app/debug.keystore` ist ein Schlüssel mit öffentlich bekanntem Passwort. Er ist nur für die private Installation gedacht. Für den Play Store brauchst du einen eigenen, geheimen Schlüssel.

## Aufbau

- `Words.kt`, `Srs.kt`, `State.kt`: Lernlogik ohne Android-Abhängigkeit, mit Tests
- `Storage.kt`: Lernstand als JSON, gleiches Format wie die Web-App „Palavras“ (nicht wie die PWA in diesem Repo)
- `AppModel.kt`: Zustand der Oberfläche
- `*Screen.kt`, `Ui.kt`, `Theme.kt`: Oberfläche
- `app/src/main/assets/words.json`: Wortschatz, identisch mit der Web-App „Palavras“

Übersetzungen und Beispielsätze sind KI-generiert und nicht von Muttersprachlern geprüft.

## Lizenzen

Wortreihenfolge abgeleitet aus [FrequencyWords](https://github.com/hermitdave/FrequencyWords) von Hermit Dave (OpenSubtitles 2018), CC BY-SA 4.0, bearbeitet. `words.json` steht deshalb ebenfalls unter CC BY-SA 4.0. Schriften Young Serif und Figtree: SIL Open Font License, siehe `licenses/`.
