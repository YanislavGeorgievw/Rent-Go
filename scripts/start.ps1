# Starts everything: database, backend and website. Close the two new windows to stop them.
param([switch]$Demo, [switch]$NoBrowser)
. (Join-Path $PSScriptRoot 'common.ps1')
foreach ($tool in 'java', 'npm') {
    if (-not (Get-Command $tool -ErrorAction SilentlyContinue)) { throw "$tool was not found. Install Java 21 and Node.js 24." }
}
foreach ($port in 8080, 5173) {
    if (Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue) {
        throw "Port $port is already in use. Rent-Go may already be running: http://localhost:5173"
    }
}
& (Join-Path $PSScriptRoot 'start-db.ps1')

$backend = Join-Path $Root 'backend'
$frontend = Join-Path $Root 'frontend'
Push-Location $backend
try {
    Write-Host 'Building the backend...'
    & .\mvnw.cmd -q -B package -DskipTests
    if ($LASTEXITCODE) { throw 'The backend build failed.' }
} finally { Pop-Location }
if (-not (Test-Path (Join-Path $frontend 'node_modules'))) {
    Push-Location $frontend
    try {
        Write-Host 'Installing the frontend packages...'
        & npm.cmd ci --no-fund --no-audit
        if ($LASTEXITCODE) { throw 'npm ci failed.' }
    } finally { Pop-Location }
}

$profileArgs = if ($Demo) { ' --spring.profiles.active=demo' } else { '' }
Start-Process cmd.exe -WorkingDirectory $backend -ArgumentList "/k title Rent-Go backend && java -Dstdout.encoding=UTF-8 -jar target\backend-0.0.1-SNAPSHOT.jar$profileArgs"
Start-Process cmd.exe -WorkingDirectory $frontend -ArgumentList '/k title Rent-Go website && npm run dev'

Write-Host 'Starting Rent-Go...'
foreach ($i in 1..90) {
    Start-Sleep -Seconds 1
    try { Invoke-RestMethod 'http://localhost:5173/api/health' -TimeoutSec 2 | Out-Null; $ready = $true; break } catch { }
}
if (-not $ready) { throw 'Rent-Go did not start. Check the two new windows for errors.' }
Write-Host 'Ready: http://localhost:5173'
Write-Host "Passwords: $EnvFile"
if (-not $NoBrowser) { Start-Process 'http://localhost:5173' }
