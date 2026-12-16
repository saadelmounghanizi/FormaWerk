param([switch]$ResetDemoConfiguration, [switch]$DisableDemoShortcuts)
$ErrorActionPreference='Stop'
$projectRoot=$PSScriptRoot
$evidence=Join-Path $projectRoot '.runtime'
New-Item -ItemType Directory -Force -Path $evidence | Out-Null
$ports=@(8061,8062,8063,8064,8093,7000,5173)
$conflicts=Get-NetTCPConnection -State Listen -ErrorAction SilentlyContinue | Where-Object LocalPort -in $ports
if($conflicts){throw ('Project ports already in use: '+($conflicts.LocalPort -join ','))}
if((Invoke-WebRequest -Uri 'http://localhost:8848/nacos/v1/console/health/readiness' -TimeoutSec 10).Content -ne 'OK'){throw 'Existing Nacos is not ready'}
if(-not $env:FORMAWERK_JWT_SECRET){$env:FORMAWERK_JWT_SECRET=[Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(48))}
if(-not $env:FORMAWERK_INTERNAL_SECRET){$env:FORMAWERK_INTERNAL_SECRET=[Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(48))}
$env:FORMAWERK_DEMO_MODE=if($DisableDemoShortcuts){'false'}else{'true'}
if(-not $env:FORMAWERK_DEMO_PASSWORD){$env:FORMAWERK_DEMO_PASSWORD=[Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(24))}
if(-not $env:GEMINI_API_KEY){$env:GEMINI_API_KEY=[Environment]::GetEnvironmentVariable('GEMINI_API_KEY','User')}
$config=[IO.File]::ReadAllText((Join-Path $projectRoot 'sql/formawerk.properties'))
$existingConfig=$null;try{$existingConfig=Invoke-RestMethod -Uri 'http://localhost:8848/nacos/v1/cs/configs?dataId=formawerk.properties&group=DEFAULT_GROUP' -TimeoutSec 5}catch{}
if($ResetDemoConfiguration -or -not $existingConfig){$null=Invoke-RestMethod -Method Post -Uri 'http://localhost:8848/nacos/v1/cs/configs' -Body @{dataId='formawerk.properties';group='DEFAULT_GROUP';type='properties';content=$config}}
$processes=@()
$services=@(@('service-dealer',8061),@('service-catalog',8062),@('service-catalog',8063),@('service-material',8064),@('service-workorder',8093),@('api-gateway',7000))
foreach($service in $services){$name=$service[0];$port=$service[1];$jar=Join-Path $PSScriptRoot "backend/$name/target/$name-1.0.0.jar";$proc=Start-Process -FilePath 'java' -ArgumentList @('-Xms64m','-Xmx256m','-XX:ActiveProcessorCount=2','-jar',('"'+$jar+'"'),("--server.port="+$port)) -WorkingDirectory $PSScriptRoot -WindowStyle Hidden -RedirectStandardOutput (Join-Path $evidence "$name-$port.log") -RedirectStandardError (Join-Path $evidence "$name-$port.err.log") -PassThru;$processes+=@{name=$name;port=$port;id=$proc.Id};[IO.File]::WriteAllText((Join-Path $evidence 'processes.json'),($processes|ConvertTo-Json));Write-Output "Started $name on $port, process $($proc.Id)"; $ready=$false;for($attempt=0;$attempt -lt 90;$attempt++){try{if((Invoke-RestMethod -Uri ("http://localhost:"+$port+"/actuator/health") -TimeoutSec 2).status -eq "UP"){$ready=$true;break}}catch{};Start-Sleep -Milliseconds 500};if(-not $ready){throw ("Service startup failed: "+$name)}}
$env:VITE_API_BASE_URL='http://localhost:7000'
$node=(Get-Command node).Source
$vite=Join-Path $PSScriptRoot 'frontend/node_modules/vite/bin/vite.js'
$proc=Start-Process -FilePath $node -ArgumentList @(('"'+$vite+'"'),'--host','127.0.0.1') -WorkingDirectory (Join-Path $PSScriptRoot 'frontend') -WindowStyle Hidden -RedirectStandardOutput (Join-Path $evidence 'frontend.log') -RedirectStandardError (Join-Path $evidence 'frontend.err.log') -PassThru
$processes+=@{name='frontend';port=5173;id=$proc.Id}
[IO.File]::WriteAllText((Join-Path $evidence 'processes.json'),($processes|ConvertTo-Json))
