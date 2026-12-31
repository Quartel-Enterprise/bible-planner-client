# Builds the check of the covers' player and runs it, with a picture of each step in that folder. It fails with the check,
# or when that hangs.
param([Parameter(Mandatory)] [string] $Pictures)
$ErrorActionPreference = 'Stop'
if ($env:CI -ne 'true') { throw "This turns Windows' animations off and on, so it only runs on a CI runner." }

$output = "$PSScriptRoot\bin\check"
dotnet build "$PSScriptRoot\BiblePlanner.CoverCheck.csproj" -c Release -o $output
if ($LASTEXITCODE -ne 0) { throw 'The check did not build' }
New-Item -ItemType Directory -Force $Pictures | Out-Null
$check = Start-Process "$output\BiblePlanner.CoverCheck.exe" -ArgumentList "`"$Pictures`"" -NoNewWindow -PassThru
# Or its exit code is lost once it ends.
$null = $check.Handle
if (-not $check.WaitForExit(180000)) {
    $check.Kill()
    throw 'The check did not end in three minutes'
}
if ($check.ExitCode -ne 0) { throw 'A cover was not drawn as it should: see the lines marked FAILED' }
