<#
.SYNOPSIS
Captures the foreground Android screen as a Google Play screenshot.
.EXAMPLE
.\scripts\capture-play-screenshot.ps1 -Name handovers.png -ApplicationId com.kitreturnlog.app

Open the desired app screen with sample data first. Set ApplicationId to the package
installed on the device to verify the app is in the foreground before capture.
#>
[CmdletBinding()]
param(
    [Parameter(Mandatory)] [ValidatePattern('^[A-Za-z0-9][A-Za-z0-9._-]*\.png$')]
    [string] $Name,
    [ValidateNotNullOrEmpty()] [string] $OutputDirectory = (Join-Path $PSScriptRoot '../dist/play-screenshots'),
    [ValidatePattern('^[A-Za-z0-9._:-]+$')] [string] $Serial,
    [ValidatePattern('^[A-Za-z][A-Za-z0-9_]*(\.[A-Za-z][A-Za-z0-9_]*)+$')] [string] $ApplicationId
)

$ErrorActionPreference = 'Stop'

$adb = $null
$sdkDirectories = @($env:ANDROID_HOME, $env:ANDROID_SDK_ROOT)
if ($env:LOCALAPPDATA) { $sdkDirectories += (Join-Path $env:LOCALAPPDATA 'Android/Sdk') }
foreach ($sdkDirectory in $sdkDirectories) {
    if (!$sdkDirectory) { continue }
    $candidate = Join-Path $sdkDirectory 'platform-tools/adb.exe'
    if (Test-Path -LiteralPath $candidate -PathType Leaf) {
        $adb = (Resolve-Path -LiteralPath $candidate).Path
        break
    }
}
if (!$adb) { $adb = (Get-Command adb.exe -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1).Source }
if (!$adb) { throw 'Install Android SDK Platform-Tools and set ANDROID_HOME or add adb.exe to PATH.' }

$devices = @(& $adb devices -l)
if ($LASTEXITCODE -ne 0) { throw 'adb could not list Android devices.' }
$ready = @(
    foreach ($line in $devices) {
        if ($line -match '^(?<serial>[A-Za-z0-9._:-]+)\s+device(?:\s|$)') { $Matches['serial'] }
    }
)
if ($Serial) {
    if ($Serial -cnotin $ready) { throw "Device '$Serial' is unavailable. Run adb devices and authorize USB debugging on the device." }
} elseif ($ready.Count -eq 1) {
    $Serial = $ready[0]
} elseif ($ready.Count -eq 0) {
    throw 'No authorized Android device found. Start an emulator or connect a device and authorize USB debugging.'
} else {
    throw "Multiple Android devices are ready. Select one with -Serial ($($ready -join ', '))."
}

if ($ApplicationId) {
    $foreground = @(& $adb -s $Serial shell dumpsys activity activities | Where-Object { $_ -match '\b(?:topResumedActivity|mResumedActivity|ResumedActivity)[:=]' })
    if ($LASTEXITCODE -ne 0 -or !($foreground -match ('(?:\s|\{)' + [regex]::Escape($ApplicationId) + '/'))) {
        throw "Open '$ApplicationId' in the foreground on '$Serial' before capturing."
    }
}

# Use the raw stdout stream because Windows PowerShell can transcode native output.
$startInfo = [System.Diagnostics.ProcessStartInfo]::new()
$startInfo.FileName = $adb
$startInfo.Arguments = "-s $Serial exec-out screencap -p"
$startInfo.UseShellExecute = $false
$startInfo.RedirectStandardOutput = $true
$startInfo.RedirectStandardError = $true
$startInfo.CreateNoWindow = $true
$raw = [System.IO.MemoryStream]::new()
$encoded = [System.IO.MemoryStream]::new()
try {
    $capture = [System.Diagnostics.Process]::Start($startInfo)
    try {
        $copy = $capture.StandardOutput.BaseStream.CopyToAsync($raw)
        $errorText = $capture.StandardError.ReadToEndAsync()
        if (!$capture.WaitForExit(30000)) {
            $capture.Kill()
            throw 'Android screenshot capture timed out. Check the device connection and retry.'
        }
        [void]$copy.GetAwaiter().GetResult()
        $details = $errorText.GetAwaiter().GetResult().Trim()
        if ($capture.ExitCode -ne 0 -or $raw.Length -eq 0) { throw "adb could not capture the screenshot. $details" }
    }
    finally { $capture.Dispose() }

    Add-Type -AssemblyName System.Drawing
    $raw.Position = 0
    $screenshot = [System.Drawing.Image]::FromStream($raw, $false, $true)
    try {
        $width = $screenshot.Width
        $height = $screenshot.Height
        $shortSide = [Math]::Min($width, $height)
        $longSide = [Math]::Max($width, $height)
        if ($shortSide -lt 320 -or $longSide -gt 3840 -or $longSide / $shortSide -gt 2.3) {
            throw "The ${width}x${height} capture is outside Google Play's phone screenshot dimensions. Use a screen with sides from 320 to 3840 pixels and an aspect ratio no greater than 2.3:1."
        }
        $rgb = [System.Drawing.Bitmap]::new($width, $height, [System.Drawing.Imaging.PixelFormat]::Format24bppRgb)
        try {
            $graphics = [System.Drawing.Graphics]::FromImage($rgb)
            try { $graphics.DrawImageUnscaled($screenshot, 0, 0) }
            finally { $graphics.Dispose() }
            $rgb.Save($encoded, [System.Drawing.Imaging.ImageFormat]::Png)
        }
        finally { $rgb.Dispose() }
    }
    finally { $screenshot.Dispose() }

    if ($encoded.Length -gt 8000000) { throw 'The screenshot exceeds the 8 MB Google Play limit. Capture from a lower-resolution screen.' }
    $outputPath = $ExecutionContext.SessionState.Path.GetUnresolvedProviderPathFromPSPath($OutputDirectory)
    [void][System.IO.Directory]::CreateDirectory($outputPath)
    $destination = Join-Path $outputPath $Name
    $pending = Join-Path $outputPath ('.screenshot-' + [guid]::NewGuid().ToString('N') + '.tmp')
    try {
        [System.IO.File]::WriteAllBytes($pending, $encoded.ToArray())
        if ([System.IO.File]::Exists($destination)) {
            [System.IO.File]::Replace($pending, $destination, [NullString]::Value)
        } else {
            [System.IO.File]::Move($pending, $destination)
        }
    }
    finally {
        if (Test-Path -LiteralPath $pending -PathType Leaf) { Remove-Item -LiteralPath $pending }
    }
    Get-Item -LiteralPath $destination
}
finally {
    $encoded.Dispose()
    $raw.Dispose()
}
