[CmdletBinding()]
param(
    [Parameter(Mandatory)] [ValidateNotNullOrEmpty()] [string] $PublisherName,
    [Parameter(Mandatory)] [ValidateNotNullOrEmpty()] [string] $SupportEmail,
    [string] $OutputPath = (Join-Path $PSScriptRoot '../dist/site/privacy.html')
)

$ErrorActionPreference = 'Stop'
$PublisherName = $PublisherName.Trim()
$SupportEmail = $SupportEmail.Trim()
if ([string]::IsNullOrWhiteSpace($PublisherName) -or $PublisherName -match '[\r\n{}]') {
    throw 'Enter the public publisher name used in the Play listing.'
}
$address = [System.Net.Mail.MailAddress]::new($SupportEmail)
if ($address.Address -cne $SupportEmail -or $SupportEmail -notmatch '^[^@\s<>]+@[^@\s<>]+\.[^@\s<>]+$') {
    throw 'Enter a public support email address without a display name.'
}

$templatePath = Join-Path $PSScriptRoot '../site/privacy.html'
$html = Get-Content -LiteralPath $templatePath -Raw -Encoding utf8
$html = $html.Replace('{{PUBLISHER_NAME}}', [System.Net.WebUtility]::HtmlEncode($PublisherName))
$html = $html.Replace('{{SUPPORT_EMAIL}}', [System.Net.WebUtility]::HtmlEncode($SupportEmail))
if ($html -match '\{\{[A-Z_]+\}\}') { throw 'The privacy policy still has an unresolved template field.' }
$destination = $ExecutionContext.SessionState.Path.GetUnresolvedProviderPathFromPSPath($OutputPath)
$null = New-Item -ItemType Directory -Path (Split-Path -Parent $destination) -Force
[System.IO.File]::WriteAllText($destination, $html, [System.Text.UTF8Encoding]::new($false))
Write-Output $destination
