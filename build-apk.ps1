# Netflix Mouse Remote - local build on Windows PowerShell 5.1+.
# Requirements: Android SDK Platform 34, Android Build-Tools 34, JDK 17+.
# Gradle 8.7 will be downloaded automatically, if not installed.
$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $projectRoot

$possibleSdkPaths = @(
    $env:ANDROID_HOME,
    $env:ANDROID_SDK_ROOT,
    (Join-Path $env:LOCALAPPDATA 'Android\Sdk')
) | Where-Object { $_ -and (Test-Path (Join-Path $_ 'platforms\android-34')) }
if (-not $possibleSdkPaths -or $possibleSdkPaths.Count -eq 0) {
    throw "Nie znaleziono Android SDK Platform 34. Zainstaluj Android Studio -> SDK Manager -> Android 14 (API 34) i Build-Tools 34.0.0. Typowa sciezka: $env:LOCALAPPDATA\Android\Sdk"
}
$env:ANDROID_HOME = @($possibleSdkPaths)[0]
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
Write-Host "Android SDK: $env:ANDROID_HOME"

# If a JDK is not configured, use the Java runtime bundled with Android Studio.
$studioJdk = 'C:\Program Files\Android\Android Studio\jbr'
if ((-not $env:JAVA_HOME -or -not (Test-Path (Join-Path $env:JAVA_HOME 'bin\java.exe'))) -and (Test-Path (Join-Path $studioJdk 'bin\java.exe'))) {
    $env:JAVA_HOME = $studioJdk
}
if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME 'bin\java.exe'))) {
    Write-Host "Java: $env:JAVA_HOME"
} elseif (-not (Get-Command java -ErrorAction SilentlyContinue)) {
    throw 'Nie znaleziono Java JDK 17+. Zainstaluj Android Studio (zawiera JBR) albo JDK 17.'
}

# Use the exact Gradle version matched to this project, independent of PATH.
$toolRoot = Join-Path $projectRoot '.build-tools'
$gradleExe = Join-Path $toolRoot 'gradle-8.7\bin\gradle.bat'
if (-not (Test-Path $gradleExe)) {
    New-Item -ItemType Directory -Force -Path $toolRoot | Out-Null
    $gradleZip = Join-Path $toolRoot 'gradle-8.7-bin.zip'
    if (-not (Test-Path $gradleZip)) {
        Write-Host 'Pobieranie Gradle 8.7 (jednorazowo)...'
        [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
        Invoke-WebRequest -Uri 'https://services.gradle.org/distributions/gradle-8.7-bin.zip' -OutFile $gradleZip -UseBasicParsing
    }
    Write-Host 'Rozpakowywanie Gradle 8.7...'
    try {
        Expand-Archive -Path $gradleZip -DestinationPath $toolRoot -Force
    } catch {
        Remove-Item $gradleZip -ErrorAction SilentlyContinue
        throw "Nie udalo sie rozpakowac Gradle. Uruchom skrypt ponownie. Szczegoly: $_"
    }
}

Write-Host 'Kompilacja APK...'
& $gradleExe --no-daemon :app:assembleDebug
if ($LASTEXITCODE -ne 0) { throw "Kompilacja nie powiodla sie (kod $LASTEXITCODE)." }
$sourceApk = Join-Path $projectRoot 'app\build\outputs\apk\debug\app-debug.apk'
if (-not (Test-Path $sourceApk)) { throw "Brak pliku wynikowego: $sourceApk" }
$outputApk = Join-Path $projectRoot 'Netflix_Mouse_Remote_Xiaomi.apk'
Copy-Item -Path $sourceApk -Destination $outputApk -Force
Write-Host "GOTOWE: $outputApk"
