[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [string]$JMeterHome,

    [string]$TargetHost = "127.0.0.1",

    [ValidateRange(1, 65535)]
    [int]$Port = 8080,

    [ValidateRange(1, 2000)]
    [int]$Threads = 200,

    [ValidateRange(0, 3600)]
    [int]$RampSeconds = 1,

    [ValidateRange(1, 100000)]
    [int]$Loops = 20,

    [Parameter(Mandatory = $true)]
    [string]$ResultsDirectory
)

$ErrorActionPreference = "Stop"

$jmeter = Join-Path $JMeterHome "bin\jmeter.bat"
$plan = Join-Path $PSScriptRoot "jmeter\health-baseline.jmx"
$results = [System.IO.Path]::GetFullPath($ResultsDirectory)

if (-not (Test-Path -LiteralPath $jmeter -PathType Leaf)) {
    throw "JMeter executable not found: $jmeter"
}
if (-not (Test-Path -LiteralPath $plan -PathType Leaf)) {
    throw "JMeter plan not found: $plan"
}
if (Test-Path -LiteralPath $results) {
    throw "ResultsDirectory must not already exist: $results"
}

$parent = Split-Path -Parent $results
New-Item -ItemType Directory -Path $parent -Force | Out-Null
New-Item -ItemType Directory -Path $results | Out-Null

$jtl = Join-Path $results "results.jtl"
$report = Join-Path $results "report"
$jmeterLog = Join-Path $results "jmeter.log"

& $jmeter `
    -n `
    -t $plan `
    "-Jhost=$TargetHost" `
    "-Jport=$Port" `
    "-Jthreads=$Threads" `
    "-JrampSeconds=$RampSeconds" `
    "-Jloops=$Loops" `
    -l $jtl `
    -j $jmeterLog `
    -e `
    -o $report

if ($LASTEXITCODE -ne 0) {
    throw "JMeter exited with code $LASTEXITCODE"
}
if (-not (Test-Path -LiteralPath $jtl -PathType Leaf)) {
    throw "JMeter did not produce its result file: $jtl"
}
if (-not (Test-Path -LiteralPath (Join-Path $report "index.html") -PathType Leaf)) {
    throw "JMeter did not produce its HTML report: $report"
}

Write-Output "JMeter result file: $jtl"
Write-Output "JMeter HTML report: $report"
