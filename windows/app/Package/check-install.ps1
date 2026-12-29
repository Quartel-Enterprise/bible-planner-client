# Installs the package as a person would and waits for the reading plan. Only for CI: it trusts a certificate made here,
# since Windows installs no unsigned package, and only the Store signs the real one.
param([Parameter(Mandatory)] [string] $Folder)
$ErrorActionPreference = 'Stop'
if ($env:CI -ne 'true') { throw 'This changes what the computer trusts, so it only runs on a CI runner.' }
Add-Type -AssemblyName UIAutomationClient, UIAutomationTypes

$package = @(Get-ChildItem $Folder -Recurse -Filter *.msix)
if ($package.Count -ne 1) { throw "Expected one package in $Folder and found $($package.Count)" }
[xml] $manifest = Get-Content "$PSScriptRoot\..\obj\installer\Package.appxmanifest"
$publisher = $manifest.Package.Identity.Publisher
$certificate = New-SelfSignedCertificate -Type CodeSigningCert -Subject $publisher -CertStoreLocation Cert:\CurrentUser\My
$file = "$env:RUNNER_TEMP\package.cer"
Export-Certificate -Cert $certificate -FilePath $file | Out-Null
Import-Certificate -FilePath $file -CertStoreLocation Cert:\LocalMachine\TrustedPeople | Out-Null
$packages = if ($env:NUGET_PACKAGES) { $env:NUGET_PACKAGES } else { "$env:USERPROFILE\.nuget\packages" }
$signtool = Get-ChildItem "$packages\microsoft.windows.sdk.buildtools\*\bin\*\x64\signtool.exe" | Select-Object -Last 1
if (-not $signtool) { throw "No signtool.exe in $packages" }
& $signtool.FullName sign /fd SHA256 /sha1 $certificate.Thumbprint $package[0].FullName
if ($LASTEXITCODE -ne 0) { throw 'The package was not signed' }

# Once the app's folders exist outside the package, the installed app writes in them instead of its own ones, and this
# would look for its files in the wrong place. A test that uses the real folders leaves them there.
foreach ($folder in "$env:LOCALAPPDATA\com.quare.bibleplanner", "$env:APPDATA\com.quare.bibleplanner") {
    if (Test-Path $folder) {
        Get-ChildItem $folder -Recurse -ErrorAction SilentlyContinue | Format-Table CreationTime, FullName -Wrap | Out-Host
        throw "$folder was there before the app was installed: find what made it"
    }
}
Add-AppxPackage -Path $package[0].FullName
$installed = Get-AppxPackage -Name $manifest.Package.Identity.Name
$logs = "$env:LOCALAPPDATA\Packages\$($installed.PackageFamilyName)\LocalCache\Local\com.quare.bibleplanner\Logs"

function Wait-Until([string] $What, [int] $Seconds, [scriptblock] $Condition) {
    $time = [Diagnostics.Stopwatch]::StartNew()
    while ($time.Elapsed.TotalSeconds -lt $Seconds) {
        if (& $Condition) { Write-Host "$What after $([int] $time.Elapsed.TotalSeconds) s"; return }
        Start-Sleep -Milliseconds 500
    }
    throw "$What didn't happen in $Seconds s"
}

try {
    Start-Process "shell:AppsFolder\$($installed.PackageFamilyName)!App"
    Wait-Until 'The window opened' 60 {
        $script:app = Get-Process BiblePlanner -ErrorAction SilentlyContinue | Where-Object MainWindowHandle -ne 0 |
            Select-Object -First 1
        $script:app
    }
    if (-not $app.Path.StartsWith($installed.InstallLocation)) { throw "Another copy opened: $($app.Path)" }
    # The days' check boxes, which only come with the state the shared code sends.
    $checkBox = New-Object Windows.Automation.PropertyCondition (
        [Windows.Automation.AutomationElement]::ControlTypeProperty), ([Windows.Automation.ControlType]::CheckBox)
    Wait-Until 'The reading plan showed' 90 {
        [Windows.Automation.AutomationElement]::FromHandle($app.MainWindowHandle).FindFirst('Descendants', $checkBox)
    }
    $app.CloseMainWindow() | Out-Null
    Wait-Until 'The app ended' 60 { $app.HasExited }
    # The plan shows without the network, so what stops it only shows in the log.
    if (Select-String -Path "$logs\bridge.log" -Pattern '^Exception in thread' -Quiet) { throw 'The bridge had a failure' }
    Wait-Until 'The class archive was made' 180 { Test-Path "$logs\classes-*.jsa" }
} catch {
    Get-ChildItem $logs -ErrorAction SilentlyContinue | Out-Host
    Get-Content "$logs\app.log", "$logs\bridge.log", "$logs\classes-*.log" -ErrorAction SilentlyContinue | Out-Host
    Get-Process java, cmd -ErrorAction SilentlyContinue | Format-Table Id, StartTime, CPU, Path | Out-Host
    throw
}
