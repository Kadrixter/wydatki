# Wydatki

Apka na Androida, która sama zbiera wydatki i wpływy z powiadomień bankowych (Google Portfel, Pekao PeoPay), trzyma je lokalnie i pokazuje, na co idą pieniądze.

Wszystko zostaje na telefonie: baza Room (SQLite), bez sieci i bez analityki.

**Pobierz:** https://github.com/Kadrixter/wydatki/releases/latest/download/wydatki.apk (albo przez Półkę).

## Stan

Etap 1 z 6: szkielet, baza, ekran uprawnień, nasłuch i tryb debug zapisujący surowe powiadomienia. Parsery, lista transakcji i reszta funkcji dochodzą w kolejnych etapach.

## Budowanie

Wymagania: JDK 17, Android SDK z platformą `android-37.2` (compileSdk 37.2, minSdk 26).

```bash
./gradlew testDebugUnitTest      # testy (parsery, maskowanie)
./gradlew assembleDebug          # app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease        # podpisane, jeśli jest klucz (niżej)
```

Podpis release: plik `keystore.properties` w katalogu głównym (poza gitem):

```properties
storeFile=keystore/wydatki.jks
storePassword=...
keyAlias=wydatki
keyPassword=...
```

albo zmienne `WYDATKI_KEYSTORE`, `WYDATKI_STORE_PASS`, `WYDATKI_KEY_ALIAS`, `WYDATKI_KEY_PASS`. Klucz musi być zawsze ten sam, inaczej aktualizacja nie zainstaluje się na starą wersję.

## Instalacja na telefonie

- Najprościej: Półka (lista moich apek) pokaże Wydatki i sama zainstaluje oraz zaktualizuje.
- Ręcznie: pobierz `wydatki.apk` z Releases i otwórz, zgódź się na instalację z nieznanych źródeł.
- Z komputera: `adb install -r app/build/outputs/apk/release/app-release.apk`.

Po instalacji apka prowadzi przez zgody. Jeśli przełącznik dostępu do powiadomień jest zablokowany („ustawienia z ograniczeniami”): Informacje o aplikacji, menu z trzema kropkami, „Zezwól na ustawienia z ograniczeniami”.

## Wydanie

1. Podbij `versionCode` i `versionName` w `app/build.gradle.kts`, uzupełnij `release-notes.md`.
2. `git tag vX.Y.Z && git push origin vX.Y.Z` (tag = versionName).
3. GitHub Actions (`.github/workflows/release.yml`) puszcza testy, buduje podpisane APK i tworzy Release z plikiem `wydatki.apk`.

Sekrety repo: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.

## Architektura

- `data/db`: encje Room. Każda ma stabilne UUID, `updatedAt` i `deleted` (miękkie usuwanie), kwoty w groszach (`Long`). Schematy w `app/schemas`, zmiany tylko przez migracje.
- `data/repo`: repozytoria jako interfejsy, implementacja lokalna. Tu kiedyś dojdzie synchronizacja z serwerem.
- `parsing`: jeden parser na źródło (`NotificationParser`) z testami na prawdziwych przykładach.
- `notify`: `BankListenerService` (NotificationListenerService), lista źródeł.
- `ui`: Compose + Material 3, ciemny motyw, tło z cząsteczkami przeniesione z Planu Lekcji (`ui/decor`).
- DI: ręczny kontener `AppContainer` w `WydatkiApp`.
