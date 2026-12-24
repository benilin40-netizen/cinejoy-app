$ErrorActionPreference = "Stop"

$Repo = "benilin40-netizen/cinejoy-app"
$Url = "https://github.com/$Repo/releases/latest/download/CineJoy-Windows-Setup.exe"
$OutFile = Join-Path $env:TEMP "CineJoy-Windows-Setup.exe"

Write-Host "Downloading CineJoy for Windows..." -ForegroundColor Cyan
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
Invoke-WebRequest -Uri $Url -OutFile $OutFile -UseBasicParsing

Write-Host "Launching CineJoy installer..." -ForegroundColor Green
Start-Process -FilePath $OutFile
