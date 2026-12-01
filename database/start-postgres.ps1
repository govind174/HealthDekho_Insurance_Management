$listening = Get-NetTCPConnection -LocalPort 5432 -State Listen -ErrorAction SilentlyContinue
if ($listening) {
    Write-Output "PostgreSQL is already running and listening on port 5432."
    exit 0
}

$pgService = Get-Service -Name "*postgre*" -ErrorAction SilentlyContinue | Select-Object -First 1
if ($pgService) {
    Start-Service -Name $pgService.Name
    Write-Output "Started Windows PostgreSQL service: $($pgService.Name)"
    exit 0
}

$pgBin = "C:\Users\02kum\pgsql16\pgsql\bin"
$pgData = "C:\Users\02kum\pgsql16\data"
$pgLog = "C:\Users\02kum\pgsql16\pg.log"

if (-not (Test-Path "$pgBin\pg_ctl.exe")) {
    Write-Error "PostgreSQL binaries not found at $pgBin"
    exit 1
}

if (-not (Test-Path "$pgData\PG_VERSION")) {
    $pwFile = "C:\Users\02kum\pgsql16\pw.txt"
    [IO.File]::WriteAllText($pwFile, "postgres")
    & "$pgBin\initdb.exe" -D $pgData -U postgres --pwfile=$pwFile -A scram-sha-256 -E UTF8
    Remove-Item $pwFile -Force
}

& "$pgBin\pg_ctl.exe" -D $pgData status 2>$null
if ($LASTEXITCODE -ne 0) {
    & "$pgBin\pg_ctl.exe" -D $pgData -l $pgLog -o "-p 5432" start
} else {
    Write-Output "PostgreSQL is already running."
}
