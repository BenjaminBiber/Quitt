# Rendert docs/design/mockup.html mit Edge ohne Fenster nach docs/design/mockup.png.
$ErrorActionPreference = 'Stop'
$dir = $PSScriptRoot
$edge = @("${env:ProgramFiles(x86)}\Microsoft\Edge\Application\msedge.exe", "$env:ProgramFiles\Microsoft\Edge\Application\msedge.exe") |
    Where-Object { Test-Path $_ } | Select-Object -First 1
$profile = Join-Path ([IO.Path]::GetTempPath()) 'quitt-edge'
$url = 'file:///' + (Join-Path $dir 'mockup.html').Replace('\', '/')
& $edge --headless=new --disable-gpu --hide-scrollbars --allow-file-access-from-files "--user-data-dir=$profile" `
    --window-size=1368,1950 --force-device-scale-factor=1.5 --virtual-time-budget=4000 `
    "--screenshot=$(Join-Path $dir 'mockup.png')" $url | Out-Null
