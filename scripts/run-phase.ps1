param(
    [Parameter(Mandatory = $true)]
    [string]$N
)

$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')

$phases = @{
    '00'  = 'shuffleguard.experiments.EnvReport'
    '01'  = 'shuffleguard.experiments.Phase01Corpus'
    '02'  = 'shuffleguard.experiments.Phase02Baselines'
    '03'  = 'shuffleguard.experiments.Phase03Hashing'
    '04'  = 'shuffleguard.experiments.Phase04L1'
    '05'  = 'shuffleguard.experiments.Phase05Chunking'
    '06'  = 'shuffleguard.experiments.Phase06Matching'
    '07'  = 'shuffleguard.experiments.Phase07Dp'
    '09'  = 'shuffleguard.experiments.Phase09Realtime'
    '09b' = 'shuffleguard.experiments.Phase09bDemoRun'
    '10'  = 'shuffleguard.experiments.Phase10Adversary'
    '11'  = 'shuffleguard.experiments.Phase11Evaluation'
    '12'  = 'shuffleguard.paper.PaperAssets'
}

if ($N -eq '08') {
    & .\mvnw.cmd test
} elseif ($phases.ContainsKey($N)) {
    & .\mvnw.cmd -q compile exec:java "-Dexec.mainClass=$($phases[$N])" "-Dexec.classpathScope=runtime"
} else {
    throw "Unknown phase '$N'. Use 00 through 12; phase 08 runs the proof tests and 09b runs the Swing demo data check."
}

if ($LASTEXITCODE -ne 0) {
    exit $LASTEXITCODE
}
