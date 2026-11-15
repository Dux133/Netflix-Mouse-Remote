# Netflix Mouse Remote — Xiaomi MiProjLED1 / conan / Android 6.0.1

**Wersja testowa 1.0 — kod źródłowy do kompilacji APK.**

Aplikacja wyświetla duży, kontrastowy kursor nad Netflixem `com.netflix.mediaclient` i pozwala sterować nim **oryginalnym pilotem Bluetooth Xiaomi**: strzałki = ruch, OK = kliknięcie. BACK/HOME/głośność pozostają standardowe. Po przejściu do innej aplikacji serwis nie przechwytuje klawiszy. Kursor znika po 6,5 s bez aktywności.

Aplikacja jest przeznaczona do Twojej potwierdzonej konfiguracji: `MiProjLED1`, Android 6.0.1, Magisk `su`, `input tap` działający w Netflixie. Nie jest produktem Netflix ani Xiaomi.

## Co robi i jak działa

- Przechwytywanie klawiszy przez `AccessibilityService.onKeyEvent` (API 18+), **bez czytania /dev/input/event5**. Działa z pilotem, jeśli Android przekazuje naciśnięcia jako `DPAD_LEFT/RIGHT/UP/DOWN` i `ENTER`.
- Nakładka przez `TYPE_ACCESSIBILITY_OVERLAY` (API 22+), bez specjalnego uprawnienia „rysuj nad innymi aplikacjami”.
- Kliknięcie przez `su -c '/system/bin/input tap X Y'`, ponieważ `dispatchGesture` wymaga dopiero API 24 (Android 7).
- Brak internetu, brak dostępu do danych konta i haseł, brak modyfikacji systemu i Netflixa.
- **Nie odblokowuje Netflix HD/1080p** — Widevine L3 i limit SD pozostają bez zmian.

## Kompilacja bez SDK na Windows (GitHub Actions)

1. Stwórz prywatne repozytorium GitHub (np. `NetflixMouseRemoteXiaomi`).
2. Prześlij do repozytorium **zawartość** tego folderu, tak aby `.github/workflows/build-apk.yml` był w katalogu głównym repozytorium. Uwaga: przy ręcznym uploadzie GitHub może pominąć ukryty katalog `.github`; sprawdź, czy plik istnieje na stronie.
3. Actions → `Zbuduj Netflix Mouse Remote APK (Android 6)` → `Run workflow`. Workflow uruchamia się również po `push` do gałęzi `main` / `master`.
4. Po zielonym statusie: uruchomiony workflow → Artifacts → `Netflix_Mouse_Remote_Xiaomi_APK` → pobierz i rozpakuj ZIP.
5. W środku: `Netflix_Mouse_Remote_Xiaomi.apk`.

## Kompilacja lokalna na Windows

1. Zainstaluj Android Studio. W SDK Manager zainstaluj Android 14 / Platform API 34 i Android SDK Build-Tools 34.0.0. Android Studio ma wbudowaną Javę JDK 17+.
2. Rozpakuj ZIP do lokalnego folderu, np. `C:\Users\Dominik\Downloads\Netflix_Mouse_Remote_Xiaomi`.
3. Otwórz PowerShell w folderze zawierającym `build-apk.ps1`.
4. Uruchom:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\build-apk.ps1
```

Skrypt sam wykrywa domyślne Android SDK i Javę z Android Studio. Jeśli nie masz Gradle, automatycznie pobiera **Gradle 8.7** do `.build-tools`. Po udanej kompilacji w folderze projektu powstanie `Netflix_Mouse_Remote_Xiaomi.apk`.

**Jeżeli Android SDK zainstalowano w innym folderze:** przed kompilacją ustaw `$env:ANDROID_HOME = 'C:\sciezka\do\Sdk'`. Projektor nie musi być podłączony podczas kompilacji. GitHub Actions nie wymaga instalowania tych narzędzi na PC.

## Instalacja przez ADB Wi-Fi

W PowerShell, w katalogu `platform-tools`, po połączeniu do `192.168.1.12:5555`:

```powershell
.\adb.exe connect 192.168.1.12:5555
.\adb.exe install -r 'C:\PEŁNA\ŚCIEŻKA\Netflix_Mouse_Remote_Xiaomi.apk'
```

Zalecane: po uruchomieniu APK wybierz `1. Włącz usługę kursora (ustawienia)` i znajdź `Pilot Xiaomi: kursor dla Netflix` w **Ustawienia → Dostępność**, po czym włącz usługę.

Jeżeli MIUI TV / Xiaomi Android 6 ukrywa ustawienia dostępności, można włączyć usługę przez ADB **bez nadpisywania innych usług**:

```powershell
.\adb.exe shell settings get secure enabled_accessibility_services
.\adb.exe shell settings get secure accessibility_enabled
# Uruchom z folderu projektu:
.\enable-accessibility-adb.ps1 -AdbExe 'C:\Users\Dominik\Downloads\platform-tools-latest-windows\platform-tools\adb.exe'
```

Skrypt dopisuje nasz komponent do istniejącej listy, a nie usuwa poprzednie usługi.

## Test

1. Uruchom `Netflix Mouse Remote` na projektorze.
2. Upewnij się, że napis `Usługa dostępności: AKTYWNA` jest zielony.
3. Wybierz `3. Testuj kursor i kliknięcie`.
4. Strzałkami przejedź żółtym celownikiem na przycisk `KLIKNIJ MNIE KURSOREM` i naciśnij OK.
5. Gdy zobaczysz `SUKCES: kliknięcie przez pilot!`, wybierz `Wstecz` i `4. Uruchom Netflix`.
6. Przesuwaj żółty kursor po ekranie Netflixa i klikaj OK.

Root Magisk może przy pierwszym kliknięciu pokazać pytanie o zgodę dla aplikacji — trzeba zezwolić.

## Diagnostyka

```powershell
.\adb.exe shell dumpsys accessibility | findstr /i "NetflixMouseRemote pl.netflixcursor"
.\adb.exe logcat -d -s NetflixMouseRemote:* AndroidRuntime:E
```

Możliwe ograniczenia: nakładka może zostać ukryta przez implementację Xiaomi lub chronione okno odtwarzacza; inna usługa dostępności może już przejmować filtrowanie klawiszy; przy niektórych ekranach Netflixa kliknięcia nie będą obsługiwane. **Nie testowano jeszcze APK na fizycznym projektorze**.

## Bezpieczeństwo

Wybieraj testowy ekran przed logowaniem. Usługa ma dostęp do zdarzeń przycisków, ale nie pobiera ani nie przesyła żadnych danych. Nie wpisuj haseł w czasie eksperymentowania z nakładką; ekran wpisywania haseł powinien działać standardowo po wyłączeniu trybu kursora. Root jest używany tylko do kliknięcia w lokalne współrzędne. Nie używaj nieznanych APK z Internetu.

Aby wyłączyć aplikację całkowicie: `Ustawienia → Dostępność → Pilot Xiaomi: kursor dla Netflix → Wyłącz`. Alternatywnie ADB: `.\adb.exe uninstall pl.netflixcursor.xiaomi` (przywraca zwykłe działanie pilota, ale nie zarządza globalnym stanem usług dostępności).
