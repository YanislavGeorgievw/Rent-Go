# Creates the project's own PostgreSQL instance on the first run, then starts it.
. (Join-Path $PSScriptRoot 'common.ps1')
$bin = Get-PgBin
New-Item -ItemType Directory -Force $Local | Out-Null

if (-not (Test-Path $EnvFile)) {
    if (Test-Path $DataDir) { throw "Found $DataDir but not $EnvFile. Restore the file, or move the data folder away to start again." }
    @("DB_URL=jdbc:postgresql://localhost:$DbPort/car_rental",
      "TEST_DB_URL=jdbc:postgresql://localhost:$DbPort/car_rental_test",
      'DB_USER=rentgo', "DB_PASSWORD=$(New-Secret)", "DB_SUPERUSER_PASSWORD=$(New-Secret)",
      'ADMIN_USERNAME=admin', "ADMIN_PASSWORD=$(New-Secret)", "DEMO_PASSWORD=$(New-Secret)") |
        Set-Content -Encoding ascii $EnvFile
}
Import-AppEnv
$env:PGPASSWORD = $env:DB_SUPERUSER_PASSWORD

if (-not (Test-Path (Join-Path $DataDir 'PG_VERSION'))) {
    $pw = Join-Path $Local 'pw.tmp'
    try {
        [IO.File]::WriteAllText($pw, $env:DB_SUPERUSER_PASSWORD)
        & "$bin\initdb.exe" -D $DataDir -U postgres -A scram-sha-256 --pwfile=$pw -E UTF8 --locale=C --locale-provider=builtin --builtin-locale=C.UTF-8 | Out-Null
        if ($LASTEXITCODE) { throw 'initdb failed' }
    } finally { Remove-Item $pw -ErrorAction SilentlyContinue }
    Add-Content -Encoding ascii (Join-Path $DataDir 'postgresql.conf') "`nport = $DbPort`nlisten_addresses = 'localhost'`ncluster_name = 'Rent&Go'"
}

& "$bin\pg_isready.exe" -h localhost -p $DbPort | Out-Null
if ($LASTEXITCODE) {
    # A hidden window keeps the server alive after this script ends.
    Start-Process "$bin\pg_ctl.exe" -WindowStyle Hidden -ArgumentList 'start', '-D', "`"$DataDir`"", '-l', "`"$Local\postgres.log`""
    foreach ($i in 1..60) {
        Start-Sleep -Milliseconds 500
        & "$bin\pg_isready.exe" -h localhost -p $DbPort | Out-Null
        if (-not $LASTEXITCODE) { break }
    }
    if ($LASTEXITCODE) { throw "PostgreSQL did not start. See $Local\postgres.log" }
}

$psql = @('-h', 'localhost', '-p', "$DbPort", '-U', 'postgres', '-d', 'postgres', '-v', 'ON_ERROR_STOP=1', '-tAq')
if ((& "$bin\psql.exe" @psql -c "SELECT 1 FROM pg_roles WHERE rolname='rentgo'") -ne '1') {
    & "$bin\psql.exe" @psql -c "CREATE ROLE rentgo LOGIN PASSWORD '$($env:DB_PASSWORD)'"
    if ($LASTEXITCODE) { throw 'Could not create the database user' }
}
foreach ($db in 'car_rental', 'car_rental_test') {
    if ((& "$bin\psql.exe" @psql -c "SELECT 1 FROM pg_database WHERE datname='$db'") -ne '1') {
        & "$bin\psql.exe" @psql -c "CREATE DATABASE $db OWNER rentgo"
        if ($LASTEXITCODE) { throw "Could not create $db" }
    }
}
$env:PGPASSWORD = $null
Write-Host "Database is ready on port $DbPort."
