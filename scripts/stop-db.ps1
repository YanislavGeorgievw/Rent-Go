# Stops the project's own PostgreSQL instance. The data is kept.
. (Join-Path $PSScriptRoot 'common.ps1')
& "$(Get-PgBin)\pg_ctl.exe" stop -D $DataDir -m fast
