<#
.SYNOPSIS
    Builds StackFlowServer v2 (all modules) with Maven.

.DESCRIPTION
    Runs "mvn clean verify" on the parent project. By default the optional engines are disabled
    (-P!pegasus,!modelforge), so the build works with MerLabCore only.

.PARAMETER Profiles
    Optional Maven profiles to enable, for example: -Profiles pegasus,modelforge

.PARAMETER SkipTests
    Skip unit tests (-DskipTests).

.EXAMPLE
    .\scripts\build.ps1
    .\scripts\build.ps1 -SkipTests
    .\scripts\build.ps1 -Profiles pegasus
#>
param(
    [string[]] $Profiles = @(),
    [switch] $SkipTests
)

$ErrorActionPreference = 'Stop'
$repo = Split-Path -Parent $PSScriptRoot

# Maven: STACKFLOW_MVN, then Maven 3.9.16 (reference install), then whatever "mvn" is on the PATH.
$mvn = 'mvn'
if ($env:STACKFLOW_MVN) {
    $mvn = $env:STACKFLOW_MVN
} elseif (Test-Path 'C:\apache-maven-3.9.16\bin\mvn.cmd') {
    $mvn = 'C:\apache-maven-3.9.16\bin\mvn.cmd'
}

# Certificates on this PC (AGENTS.md): use the Windows store when the shell started before
# the user variable MAVEN_OPTS was created.
if (-not $env:MAVEN_OPTS) {
    $env:MAVEN_OPTS = [Environment]::GetEnvironmentVariable('MAVEN_OPTS', 'User')
}

$profileArg = '-P!pegasus,!modelforge'
if ($Profiles.Count -gt 0) {
    $profileArg = '-P' + ($Profiles -join ',')
}

$mvnArgs = @('-f', (Join-Path $repo 'pom.xml'), $profileArg, 'clean', 'verify')
if ($SkipTests) {
    $mvnArgs += '-DskipTests'
}

Write-Host "StackFlowServer build: $mvn $($mvnArgs -join ' ')" -ForegroundColor Cyan
& $mvn @mvnArgs
if ($LASTEXITCODE -ne 0) {
    Write-Host "BUILD FAILED (exit code $LASTEXITCODE)" -ForegroundColor Red
    exit $LASTEXITCODE
}
Write-Host 'BUILD OK: stackflow-host-wildfly\target\stackflow.war' -ForegroundColor Green
