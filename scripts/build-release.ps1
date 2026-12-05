[CmdletBinding()]
param(
    [Parameter(Mandatory)] [ValidatePattern('^[a-zA-Z][a-zA-Z0-9_]*(\.[a-zA-Z][a-zA-Z0-9_]*)+$')]
    [string] $ApplicationId,
    [Parameter(Mandatory)] [ValidateNotNullOrEmpty()] [string] $PublisherName,
    [Parameter(Mandatory)] [ValidateNotNullOrEmpty()] [string] $SupportEmail,
    [Parameter(Mandatory)] [uri] $PrivacyUrl,
    [Parameter(Mandatory)] [ValidateNotNullOrEmpty()] [string] $UploadKeystore,
    [Parameter(Mandatory)] [ValidateNotNullOrEmpty()] [string] $UploadKeyAlias
)

$ErrorActionPreference = 'Stop'
$PublisherName = $PublisherName.Trim()
$SupportEmail = $SupportEmail.Trim()
if ([string]::IsNullOrWhiteSpace($PublisherName) -or $PublisherName -match '[\r\n{}]') {
    throw 'Enter the real publisher name from your Play listing.'
}
$address = [System.Net.Mail.MailAddress]::new($SupportEmail)
if ($address.Address -cne $SupportEmail -or $SupportEmail -notmatch '^[^@\s<>]+@[^@\s<>]+\.[^@\s<>]+$') {
    throw 'Enter a public support email address without a display name.'
}
if (!$PrivacyUrl.IsAbsoluteUri -or $PrivacyUrl.Scheme -ne 'https' -or $PrivacyUrl.UserInfo) {
    throw 'The privacy policy URL must be an absolute public HTTPS URL.'
}
$root = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..')).Path
$keystorePath = (Get-Item -LiteralPath $UploadKeystore).FullName
if (Test-Path -LiteralPath $keystorePath -PathType Container) { throw 'Select a keystore file.' }
$jarSigner = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin/jarsigner.exe' } else { 'jarsigner.exe' }
if (-not (Get-Command $jarSigner -ErrorAction SilentlyContinue)) { throw 'Set JAVA_HOME to a JDK installation.' }

$storeSecure = Read-Host 'Upload keystore password' -AsSecureString
$keySecure = Read-Host 'Upload key password (press Enter if it matches the store password)' -AsSecureString
if ($storeSecure.Length -eq 0) { throw 'The upload keystore password is required.' }
$storePassword = [System.Net.NetworkCredential]::new('', $storeSecure).Password
$keyPassword = if ($keySecure.Length -eq 0) { $storePassword } else { [System.Net.NetworkCredential]::new('', $keySecure).Password }

$releaseEnv = @{
    KIT_APPLICATION_ID = $ApplicationId
    KIT_PUBLISHER_NAME = $PublisherName
    KIT_SUPPORT_EMAIL = $SupportEmail
    KIT_PRIVACY_URL = $PrivacyUrl.AbsoluteUri
    KIT_UPLOAD_KEYSTORE = $keystorePath
    KIT_UPLOAD_KEY_ALIAS = $UploadKeyAlias
    KIT_UPLOAD_STORE_PASSWORD = $storePassword
    KIT_UPLOAD_KEY_PASSWORD = $keyPassword
}
$previousEnv = @{}
Push-Location -LiteralPath $root
try {
    foreach ($name in $releaseEnv.Keys) {
        $previousEnv[$name] = [Environment]::GetEnvironmentVariable($name, 'Process')
        [Environment]::SetEnvironmentVariable($name, $releaseEnv[$name], 'Process')
    }
    & '.\gradlew.bat' --no-daemon :app:testDebugUnitTest :app:lintRelease :app:bundleRelease
    if ($LASTEXITCODE -ne 0) { throw 'The Android release build or checks failed.' }

    $bundle = Join-Path $root 'app/build/outputs/bundle/release/app-release.aab'
    if (!(Test-Path -LiteralPath $bundle -PathType Leaf)) { throw 'Gradle did not produce the expected Android App Bundle.' }
    $signature = & $jarSigner '-J-Duser.language=en' '-J-Duser.country=US' -verify $bundle
    if ($LASTEXITCODE -ne 0 -or !($signature -match '^jar verified\.$')) {
        throw 'Could not verify the app bundle signature.'
    }
    Get-FileHash -Algorithm SHA256 -LiteralPath $bundle
}
finally {
    foreach ($name in $previousEnv.Keys) {
        [Environment]::SetEnvironmentVariable($name, $previousEnv[$name], 'Process')
    }
    Pop-Location
    $releaseEnv.Clear()
    $storePassword = $null
    $keyPassword = $null
    $storeSecure.Dispose()
    $keySecure.Dispose()
}
