<#
.SYNOPSIS
  Setzt die Roborazzi-Bilder zu Tafeln unter docs/images zusammen.
.DESCRIPTION
  Vorher die Bilder erzeugen: ./gradlew --no-daemon :app:recordRoborazziDebug
  Mit -Names entsteht nur eine Tafel aus den genannten Bildern, etwa zum Nachsehen.
.EXAMPLE
  pwsh scripts/make-boards.ps1
.EXAMPLE
  pwsh scripts/make-boards.ps1 -Names overview_dark,overview_light -Output build/vergleich.png
#>
param(
    [string[]]$Names,
    [string]$Output,
    [int]$Columns = 6,
    [int]$TileWidth = 320
)

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing

$root = Split-Path $PSScriptRoot
$shots = Join-Path $root 'app/src/test/screenshots'

function New-Board([string[]]$Tiles, [string]$Target, [int]$Columns, [int]$TileWidth, [bool]$Captions = $true) {
    $gap = 24
    $caption = if ($Captions) { 26 } else { 0 }
    $images = $Tiles | ForEach-Object { [System.Drawing.Image]::FromFile((Join-Path $shots "$_.png")) }
    $heights = $images | ForEach-Object { [int]($_.Height * $TileWidth / $_.Width) }
    $rows = [math]::Ceiling($images.Count / $Columns)
    $rowHeights = 0..($rows - 1) | ForEach-Object {
        $first = $_ * $Columns
        $last = [math]::Min($first + $Columns, $images.Count) - 1
        ($heights[$first..$last] | Measure-Object -Maximum).Maximum + $caption + $gap
    }
    $width = [math]::Min($Columns, $images.Count) * ($TileWidth + $gap) + $gap
    $height = ($rowHeights | Measure-Object -Sum).Sum + $gap
    $board = [System.Drawing.Bitmap]::new([int]$width, [int]$height)
    $canvas = [System.Drawing.Graphics]::FromImage($board)
    $font = [System.Drawing.Font]::new('Segoe UI', 10)
    try {
        $canvas.InterpolationMode = 'HighQualityBicubic'
        $canvas.TextRenderingHint = 'AntiAlias'
        $canvas.Clear([System.Drawing.ColorTranslator]::FromHtml('#2B3328'))
        $y = $gap
        for ($row = 0; $row -lt $rows; $row++) {
            for ($column = 0; $column -lt $Columns; $column++) {
                $index = $row * $Columns + $column
                if ($index -ge $images.Count) { break }
                $x = $gap + $column * ($TileWidth + $gap)
                $canvas.DrawImage($images[$index], $x, $y, $TileWidth, $heights[$index])
                if ($Captions) {
                    $canvas.DrawString($Tiles[$index], $font, [System.Drawing.Brushes]::White, $x, $y + $heights[$index] + 3)
                }
            }
            $y += $rowHeights[$row]
        }
        New-Item -ItemType Directory -Force (Split-Path $Target) | Out-Null
        $board.Save($Target, [System.Drawing.Imaging.ImageFormat]::Png)
        Write-Host "$Target ($width x $height)"
    } finally {
        $font.Dispose(); $canvas.Dispose(); $board.Dispose()
        $images | ForEach-Object { $_.Dispose() }
    }
}

if ($Names) {
    New-Board ($Names -split ',') ([System.IO.Path]::GetFullPath($Output, $root)) $Columns $TileWidth
    return
}

$images = Join-Path $root 'docs/images'
$all = (Get-ChildItem $shots -Filter *.png | Sort-Object Name).BaseName | Where-Object { $_ -notlike 'components_*' }
$large = $all | Where-Object { $_ -like '*font200*' }
$light = $all | Where-Object { $_ -like '*_light' -and $_ -notin $large }
$dark = $all | Where-Object { $_ -notin $large -and $_ -notin $light }

New-Board $dark (Join-Path $images 'board-dark.png') 10 216
New-Board $light (Join-Path $images 'board-light.png') 10 216
New-Board $large (Join-Path $images 'board-font200.png') 10 216
New-Board @('overview_dark', 'person_incoming_dark', 'entry_mockup_dark', 'settle_done_dark') `
    (Join-Path $images 'readme.png') 4 400 $false
