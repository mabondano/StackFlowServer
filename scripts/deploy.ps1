<#
.SYNOPSIS
    Builds and deploys StackFlowServer v2 to the local WildFly, the same way NetBeans does.

.DESCRIPTION
    NetBeans deploys the exploded WAR into standalone\deployments\stackflow.war (deployment scanner).
    This script uses the same mechanism, so NetBeans and the script never create two deployments
    with the same name and context root (/stackflow):
      1. build (scripts\build.ps1), unless -NoBuild;
      2. mirror stackflow-host-wildfly\target\stackflow into deployments\stackflow.war;
      3. write the marker stackflow.war.dodeploy and wait for .deployed or .failed;
      4. if WildFly is running, check http://localhost:8090/stackflow/.
    If WildFly is stopped, the deployment happens the next time it starts.

.PARAMETER WildFlyHome
    WildFly folder. Default: JBOSS_HOME, else C:\merLab\projects\StackFlowServer\wildfly-36.0.1.Final

.PARAMETER NoBuild
    Deploy the last build without building again.

.EXAMPLE
    .\scripts\deploy.ps1
    .\scripts\deploy.ps1 -NoBuild
#>
param(
    [string] $WildFlyHome = $env:JBOSS_HOME,
    [switch] $NoBuild,
    [int] $TimeoutSeconds = 90
)

$ErrorActionPreference = 'Stop'
$repo = Split-Path -Parent $PSScriptRoot

if (-not $WildFlyHome) {
    $WildFlyHome = 'C:\merLab\projects\StackFlowServer\wildfly-36.0.1.Final'
}
$deployDir = Join-Path $WildFlyHome 'standalone\deployments'
if (-not (Test-Path $deployDir)) {
    Write-Host "WildFly deployments folder not found: $deployDir" -ForegroundColor Red
    exit 1
}

if (-not $NoBuild) {
    & (Join-Path $PSScriptRoot 'build.ps1') -SkipTests
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}

$exploded = Join-Path $repo 'stackflow-host-wildfly\target\stackflow'
if (-not (Test-Path (Join-Path $exploded 'WEB-INF'))) {
    Write-Host "Exploded WAR not found: $exploded (run the build first)" -ForegroundColor Red
    exit 1
}

$target = Join-Path $deployDir 'stackflow.war'
$markers = @('.dodeploy', '.deployed', '.failed', '.undeployed', '.isdeploying', '.pending')

# An archive file with the same name would block an exploded deployment: replace it.
if ((Test-Path $target) -and -not (Test-Path $target -PathType Container)) {
    Remove-Item $target -Force
}
foreach ($m in @('.failed', '.undeployed')) {
    $p = $target + $m
    if (Test-Path $p) { Remove-Item $p -Force }
}

Write-Host "Deploying $exploded -> $target" -ForegroundColor Cyan
& robocopy $exploded $target /MIR /NFL /NDL /NJH /NJS /NP | Out-Null
if ($LASTEXITCODE -ge 8) {
    Write-Host "Copy failed (robocopy exit code $LASTEXITCODE)" -ForegroundColor Red
    exit 1
}

$started = Get-Date
Set-Content -Path ($target + '.dodeploy') -Value 'stackflow.war' -Encoding ascii

$listening = $null -ne (Get-NetTCPConnection -State Listen -LocalPort 8090 -ErrorAction SilentlyContinue)
if (-not $listening) {
    Write-Host 'WildFly is not running: StackFlow will be deployed when it starts.' -ForegroundColor Yellow
    exit 0
}

$deadline = $started.AddSeconds($TimeoutSeconds)
while ((Get-Date) -lt $deadline) {
    if (Test-Path ($target + '.failed')) {
        Write-Host 'DEPLOY FAILED:' -ForegroundColor Red
        Get-Content ($target + '.failed')
        exit 1
    }
    # The scanner deletes .dodeploy once it has processed it. On a redeploy WildFly keeps the
    # old .deployed marker (its timestamp does not change), so its date cannot be used.
    if (-not (Test-Path ($target + '.dodeploy')) -and (Test-Path ($target + '.deployed'))) {
        break
    }
    Start-Sleep -Seconds 1
}
if ((Get-Date) -ge $deadline) {
    Write-Host "Timeout after $TimeoutSeconds s: check the WildFly log." -ForegroundColor Red
    exit 1
}

try {
    $status = (Invoke-WebRequest -Uri 'http://localhost:8090/stackflow/' -UseBasicParsing -TimeoutSec 10).StatusCode
    Write-Host "DEPLOY OK: http://localhost:8090/stackflow/ -> $status" -ForegroundColor Green
} catch {
    Write-Host "Deployed, but http://localhost:8090/stackflow/ did not answer: $($_.Exception.Message)" -ForegroundColor Yellow
}
