# Adds our service to the list WITHOUT removing existing accessibility services.
# Usage: .\enable-accessibility-adb.ps1 -AdbExe 'C:\...\platform-tools\adb.exe'
param([Parameter(Mandatory=$true)][string]$AdbExe)
$ErrorActionPreference = 'Stop'
if (-not (Test-Path $AdbExe)) { throw "Nie znaleziono adb.exe: $AdbExe" }
$service = 'pl.netflixcursor.xiaomi/pl.netflixcursor.xiaomi.RemoteCursorService'
$current = (& $AdbExe shell settings get secure enabled_accessibility_services).Trim()
if ($LASTEXITCODE -ne 0) { throw 'Nie udalo sie odczytac ustawien dostepnosci' }
if ($current -eq 'null') { $current = '' }
$existing = @($current.Split(':') | Where-Object { $_ -and $_ -ne $service })
$updated = (@($existing) + @($service)) -join ':'
& $AdbExe shell settings put secure enabled_accessibility_services $updated
if ($LASTEXITCODE -ne 0) { throw 'Nie udalo sie zapisac listy uslug. Wlacz usluge recznie w Ustawieniach.' }
& $AdbExe shell settings put secure accessibility_enabled 1
if ($LASTEXITCODE -ne 0) { throw 'Nie udalo sie wlaczyc dostepnosci. Sprawdz uprawnienia ADB.' }
Write-Host 'Dostepnosc wlaczona. Obecna lista:'
& $AdbExe shell settings get secure enabled_accessibility_services
