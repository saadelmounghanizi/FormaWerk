$ErrorActionPreference='Stop'
$projectRoot=$PSScriptRoot
$records=Get-Content -LiteralPath (Join-Path $projectRoot '.runtime/processes.json') | ConvertFrom-Json
foreach($record in $records){$proc=Get-CimInstance Win32_Process -Filter ("ProcessId="+$record.id) -ErrorAction SilentlyContinue;if($proc -and $proc.CommandLine -like ('*'+$PSScriptRoot+'*')){Stop-Process -Id $record.id -ErrorAction SilentlyContinue;Write-Output ('Stopped project process '+$record.id)}}
