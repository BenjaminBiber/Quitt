<#
Legt einmalig den Signierschlüssel für Quitt an und hinterlegt ihn als GitHub-Secrets.

Der Schlüssel landet außerhalb des Repos. Ohne ihn lässt sich eine installierte App nie wieder
aktualisieren: den Ordner sichern, am besten im Passwortmanager.

Aufruf:  pwsh scripts/create-signing-key.ps1
#>
param(
    [string]$Repo = 'BenjaminBiber/Quitt',
    [string]$Folder = (Join-Path $HOME '.quitt-signing')
)
$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $true

$keystore = Join-Path $Folder 'quitt-release.p12'
$passwordFile = Join-Path $Folder 'passwort.txt'
$alias = 'quitt'

if (Test-Path $keystore) {
    Write-Host "Schlüssel gibt es schon: $keystore. Er bleibt, nur die Secrets werden neu gesetzt."
    $password = (Get-Content $passwordFile -Raw).Trim()
}
else {
    $keytool = @("$env:JAVA_HOME\bin\keytool.exe", "$HOME\.jdks\temurin-17\bin\keytool.exe") |
        Where-Object { Test-Path $_ } | Select-Object -First 1
    if (-not $keytool) { throw 'keytool nicht gefunden. JDK 17 installieren oder JAVA_HOME setzen.' }

    New-Item -ItemType Directory -Force $Folder | Out-Null
    $password = [Convert]::ToHexString([Security.Cryptography.RandomNumberGenerator]::GetBytes(24)).ToLower()
    Set-Content -Path $passwordFile -Value $password -NoNewline

    # Über eine Umgebungsvariable, damit das Passwort in keiner Prozessliste steht.
    $env:QUITT_KEY_PASSWORD = $password
    try {
        & $keytool -genkeypair -keystore $keystore -storetype PKCS12 -alias $alias -keyalg RSA -keysize 4096 `
            -validity 10950 -dname 'CN=Quitt' -storepass:env QUITT_KEY_PASSWORD -keypass:env QUITT_KEY_PASSWORD
    }
    finally {
        Remove-Item Env:QUITT_KEY_PASSWORD
    }
    Write-Host "Schlüssel angelegt: $keystore"
}

$secrets = @{
    KEYSTORE_BASE64   = [Convert]::ToBase64String([IO.File]::ReadAllBytes($keystore))
    KEYSTORE_PASSWORD = $password
    KEY_ALIAS         = $alias
    KEY_PASSWORD      = $password
}
foreach ($name in $secrets.Keys) {
    # Ohne Zeilenumbruch am Ende, sonst stimmt das Passwort in der Action nicht.
    $start = [Diagnostics.ProcessStartInfo]::new('gh')
    foreach ($argument in 'secret', 'set', $name, '--repo', $Repo) { $start.ArgumentList.Add($argument) }
    $start.RedirectStandardInput = $true
    $start.StandardInputEncoding = [Text.UTF8Encoding]::new($false)
    $process = [Diagnostics.Process]::Start($start)
    $process.StandardInput.Write($secrets[$name])
    $process.StandardInput.Close()
    $process.WaitForExit()
    if ($process.ExitCode -ne 0) { throw "Secret $name konnte nicht gesetzt werden." }
}

Write-Host ''
Write-Host "Fertig. Bitte den Ordner $Folder jetzt sichern." -ForegroundColor Yellow
