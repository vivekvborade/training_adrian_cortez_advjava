# Problem 34.5: back up retail_db with pg_dump and restore it into a new database.
#   powershell -ExecutionPolicy Bypass -File .\problems\Transactions_Security_Backup\problem5.ps1
# Each program asks for your password. The backup goes in your user folder, NOT in this
# repository: a backup holds real data and doesn't belong on GitHub.

$bin  = 'C:\Program Files\PostgreSQL\19\bin'
$dump = "$env:USERPROFILE\retail_db.dump"

# 1. back up: -Fc is the custom format, compressed, for pg_restore
& "$bin\pg_dump.exe" -U postgres -h localhost -d retail_db -Fc -f $dump
if ($LASTEXITCODE -ne 0) { Write-Host 'The backup failed.'; exit 1 }

# 2. a new, empty database. If you've run this before, it already exists and the script stops
#    here, so it never overwrites anything. Remove the old one with dropdb.exe first.
& "$bin\createdb.exe" -U postgres -h localhost retail_db_restored
if ($LASTEXITCODE -ne 0) { Write-Host 'retail_db_restored was not created.'; exit 1 }

# 3. restore the backup into it
& "$bin\pg_restore.exe" -U postgres -h localhost -d retail_db_restored $dump
if ($LASTEXITCODE -ne 0) { Write-Host 'The restore failed.'; exit 1 }

Write-Host "Backed up to $dump and restored into retail_db_restored."
