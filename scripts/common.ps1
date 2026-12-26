# Shared settings for the local scripts.
$ErrorActionPreference = 'Stop'
$Root = Split-Path $PSScriptRoot -Parent
$Local = Join-Path $Root '.local'
$DataDir = Join-Path $Local 'pgdata'
$EnvFile = Join-Path $Local 'app.env'
$DbPort = 5433

function Get-PgBin {
    if ($env:PG_BIN) { return $env:PG_BIN }
    $found = Get-ChildItem 'C:\Program Files\PostgreSQL' -Directory -ErrorAction SilentlyContinue |
        Where-Object { $_.Name -match '^\d+$' -and [int]$_.Name -ge 17 -and (Test-Path (Join-Path $_.FullName 'bin\initdb.exe')) } |
        Sort-Object { [int]$_.Name } -Descending | Select-Object -First 1
    if (-not $found) { throw 'PostgreSQL 17 or newer was not found. Install it or set PG_BIN to its bin folder.' }
    return (Join-Path $found.FullName 'bin')
}

function New-Secret {
    $bytes = New-Object byte[] 18
    $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
    $rng.GetBytes($bytes); $rng.Dispose()
    return [Convert]::ToBase64String($bytes).Replace('+', 'x').Replace('/', 'y')
}

function Import-AppEnv {
    Get-Content $EnvFile | Where-Object { $_ -match '^\w+=' } | ForEach-Object {
        $name, $value = $_ -split '=', 2
        [Environment]::SetEnvironmentVariable($name, $value, 'Process')
    }
}
