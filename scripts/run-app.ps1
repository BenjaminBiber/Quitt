<#
Baut Quitt, installiert die Debug-App und startet sie.

Aufruf:  pwsh scripts/run-app.ps1            im Emulator (wird bei Bedarf gestartet)
         pwsh scripts/run-app.ps1 -Phone     auf dem per USB angeschlossenen Handy
         pwsh scripts/run-app.ps1 -NoBuild   ohne neuen Build

Die Debug-App heißt io.github.benjaminbiber.quitt.debug und stört eine installierte Release-App nicht.
#>
param(
    [switch]$Phone,
    [switch]$NoBuild,
    [string]$Avd = 'Quitt'
)
$ErrorActionPreference = 'Stop'

$root = Split-Path $PSScriptRoot
$sdk = Join-Path $HOME 'Android\Sdk'
$adb = Join-Path $sdk 'platform-tools\adb.exe'
$emulator = Join-Path $sdk 'emulator\emulator.exe'
$apk = Join-Path $root 'app\build\outputs\apk\debug\app-debug.apk'
$package = 'io.github.benjaminbiber.quitt'

function Get-Serial([bool]$wantPhone) {
    # Zeilen wie "emulator-5554<Tab>device"; "unauthorized" und "offline" zählen nicht.
    $ready = & $adb devices | Select-String '^(\S+)\tdevice$' | ForEach-Object { $_.Matches[0].Groups[1].Value }
    $ready | Where-Object { ($_ -like 'emulator-*') -ne $wantPhone } | Select-Object -First 1
}

# Den adb-Server getrennt starten: Aus einer Pipe heraus gestartet erbt er sie und hält sie für immer offen.
# Nicht Start-Process -Wait, das wartet auch auf den Server selbst.
(Start-Process $adb -ArgumentList 'start-server' -WindowStyle Hidden -PassThru).WaitForExit()

if (-not $NoBuild) {
    $env:JAVA_HOME = Join-Path $HOME '.jdks\temurin-17'
    $env:ANDROID_HOME = $sdk
    $env:JAVA_TOOL_OPTIONS = "-Djdk.net.unixdomain.tmpdir=$(Join-Path $HOME 'Android\tmp')"
    Push-Location $root
    try { & .\gradlew.bat --no-daemon :app:assembleDebug } finally { Pop-Location }
    if ($LASTEXITCODE -ne 0) { throw 'Der Build ist fehlgeschlagen.' }
}
if (-not (Test-Path $apk)) { throw "Keine APK gefunden: $apk. Einmal ohne -NoBuild starten." }

$serial = Get-Serial $Phone.IsPresent
if (-not $serial -and $Phone) {
    throw 'Kein Handy gefunden. USB-Debugging einschalten, Kabel anschließen und die Abfrage am Handy bestätigen.'
}
if (-not $serial) {
    & $emulator -accel-check | Out-Null
    if ($LASTEXITCODE -ne 0) {
        throw 'Der Emulator hat keine Beschleunigung. Windows-Hypervisor-Plattform einschalten und neu starten.'
    }
    Write-Host "Starte Emulator $Avd ..."
    Start-Process $emulator -ArgumentList '-avd', $Avd
    $deadline = (Get-Date).AddMinutes(5)
    while ($true) {
        if ((Get-Date) -gt $deadline) { throw 'Der Emulator ist nach 5 Minuten noch nicht bereit.' }
        Start-Sleep -Seconds 2
        $serial = Get-Serial $false
        if ($serial -and (& $adb -s $serial shell getprop sys.boot_completed) -eq '1') { break }
    }
}

Write-Host "Installiere auf $serial ..."
# -d: auch dann, wenn schon ein Build mit höherer Versionsnummer installiert ist (geht nur bei Debug-Apps).
& $adb -s $serial install -r -d $apk
if ($LASTEXITCODE -ne 0) { throw 'Die Installation ist fehlgeschlagen.' }
& $adb -s $serial shell am start -n "$package.debug/$package.MainActivity" | Out-Null
Write-Host 'Quitt läuft.'
