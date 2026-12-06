# Windows helper: run a tools/ai-gui bash script via Git Bash or WSL.
# Usage: .\tools\ai-gui\invoke.ps1 setup.sh
#        .\tools\ai-gui\invoke.ps1 smoke.sh
param(
    [Parameter(Mandatory = $true, Position = 0)]
    [string]$Script,
    [Parameter(ValueFromRemainingArguments = $true)]
    [string[]]$Args
)

$ErrorActionPreference = "Stop"
$here = Split-Path -Parent $MyInvocation.MyCommand.Path
$repo = (Resolve-Path (Join-Path $here "..\..")).Path
$target = Join-Path $here $Script
if (-not (Test-Path $target)) {
    throw "Script not found: $target"
}

$bash = $null
$gitBash = "C:\Program Files\Git\bin\bash.exe"
if (Test-Path $gitBash) { $bash = $gitBash }
elseif (Get-Command bash -ErrorAction SilentlyContinue) { $bash = (Get-Command bash).Source }

if (-not $bash) {
    throw "Need Git Bash or WSL bash to run tools/ai-gui/*.sh"
}

$argLine = if ($Args) { ($Args -join " ") } else { "" }
Push-Location $repo
try {
    & $bash -lc "cd '$($repo -replace '\\','/')' && './tools/ai-gui/$Script' $argLine"
    exit $LASTEXITCODE
} finally {
    Pop-Location
}
