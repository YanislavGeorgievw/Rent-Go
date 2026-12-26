# Adds the project's server to pgAdmin as "Rent&Go". Existing servers are not changed.
. (Join-Path $PSScriptRoot 'common.ps1')
Import-AppEnv
$pgAdmin = Join-Path (Split-Path (Get-PgBin) -Parent) 'pgAdmin 4'
$passFile = (Join-Path $Local 'pgpass.conf').Replace('\', '/')
[IO.File]::WriteAllText($passFile, "localhost:${DbPort}:*:$($env:DB_USER):$($env:DB_PASSWORD)`n")
$json = Join-Path $Local 'pgadmin-server.json'
$server = @{ Name = 'Rent&Go'; Group = 'Servers'; Host = 'localhost'; Port = $DbPort; MaintenanceDB = 'car_rental'
    Username = $env:DB_USER; ConnectionParameters = @{ sslmode = 'prefer'; passfile = $passFile } }
[IO.File]::WriteAllText($json, (@{ Servers = @{ '1' = $server } } | ConvertTo-Json -Depth 5))
# The importer needs libpq.dll from the PostgreSQL folders.
$env:PATH = "$pgAdmin\runtime;$(Get-PgBin);$env:PATH"
& "$pgAdmin\python\python.exe" "$pgAdmin\web\setup.py" load-servers $json
