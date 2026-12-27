# Captures the Windows app's reading plan for the README's image (docs/store-listing-screenshots.md#the-readme-image),
# dark and light, into scripts/readme-hero/windows, which is versioned: no Mac can make these two.
#
#   powershell -ExecutionPolicy Bypass -File scripts/readme-hero/capture-windows.ps1
#
# Needs Windows, JDK 21 (JAVA_HOME) and the .NET 11 SDK. The app runs on the sample reading, in a data folder of its own,
# without taking the focus. It stays on screen for about half a minute.
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path "$PSScriptRoot\..\..").Path
$output = "$PSScriptRoot\windows"
$app = "$root\build\readme-hero\windows-app"
# The window's size before the display's scale, the Mac's in the image.
$width = 1200
$height = 750
$startTimeout = 90

Add-Type -AssemblyName UIAutomationClient, UIAutomationTypes, System.Drawing
Add-Type @'
using System;
using System.Runtime.InteropServices;
public static class HeroWindow {
  public struct Rect { public int Left, Top, Right, Bottom; }
  [DllImport("user32.dll")] public static extern IntPtr SetThreadDpiAwarenessContext(IntPtr context);
  [DllImport("user32.dll")] public static extern uint GetDpiForSystem();
  [DllImport("user32.dll")] public static extern bool GetWindowRect(IntPtr window, out Rect rect);
  [DllImport("user32.dll")] public static extern bool PrintWindow(IntPtr window, IntPtr target, uint flags);
  [DllImport("dwmapi.dll")] public static extern int DwmGetWindowAttribute(IntPtr window, int attribute, out Rect rect, int size);
}
'@
# In real pixels, whatever the display's scale is.
[void][HeroWindow]::SetThreadDpiAwarenessContext([IntPtr](-4))
$scale = [HeroWindow]::GetDpiForSystem() / 96
$area = "0,0,$([int]($width * $scale)),$([int]($height * $scale))"

function Invoke-Gradle([string[]]$Arguments) {
    & "$root\gradlew.bat" -p $root @Arguments -q
    if ($LASTEXITCODE -ne 0) { throw "Gradle failed: $Arguments" }
}

# The window alone, without the see-through border Windows keeps around it to be resized by, nor the line it draws there.
function Save-Window([IntPtr]$Window, [string]$Path) {
    $full = New-Object HeroWindow+Rect
    $seen = New-Object HeroWindow+Rect
    if (-not [HeroWindow]::GetWindowRect($Window, [ref]$full)) { throw "The window's place wasn't read" }
    if ([HeroWindow]::DwmGetWindowAttribute($Window, 9, [ref]$seen, 16) -ne 0) { throw "The window's edge wasn't read" }
    $line = [int][Math]::Ceiling($scale)
    $crop = New-Object Drawing.Rectangle ($seen.Left - $full.Left + $line), ($seen.Top - $full.Top + $line), ($seen.Right - $seen.Left - 2 * $line), ($seen.Bottom - $seen.Top - 2 * $line)
    $bitmap = New-Object Drawing.Bitmap ($full.Right - $full.Left), ($full.Bottom - $full.Top)
    $graphics = [Drawing.Graphics]::FromImage($bitmap)
    $image = $null
    try {
        $target = $graphics.GetHdc()
        $isDrawn = [HeroWindow]::PrintWindow($Window, $target, 2)
        $graphics.ReleaseHdc($target)
        if (-not $isDrawn) { throw "The window wasn't photographed" }
        $image = $bitmap.Clone($crop, $bitmap.PixelFormat)
        $image.Save($Path, [Drawing.Imaging.ImageFormat]::Png)
    } finally {
        if ($image) { $image.Dispose() }
        $graphics.Dispose()
        $bitmap.Dispose()
    }
}

# Waits for a day of the plan, which has a check box, since the seed is written before the app has anything to show.
function Wait-Plan([Diagnostics.Process]$Process) {
    $isCheckBox = New-Object Windows.Automation.PropertyCondition ([Windows.Automation.AutomationElement]::ControlTypeProperty), ([Windows.Automation.ControlType]::CheckBox)
    $watch = [Diagnostics.Stopwatch]::StartNew()
    while ($watch.Elapsed.TotalSeconds -lt $startTimeout) {
        Start-Sleep -Milliseconds 500
        $Process.Refresh()
        if ($Process.HasExited) { throw 'The app closed by itself' }
        if ($Process.MainWindowHandle -eq 0) { continue }
        $window = [Windows.Automation.AutomationElement]::FromHandle($Process.MainWindowHandle)
        if ($window.FindFirst('Descendants', $isCheckBox)) { return }
    }
    throw "The plan didn't show in $startTimeout seconds"
}

function Save-Plan([string]$Theme) {
    $data = "$root\build\readme-hero\windows-data-$Theme"
    if (Test-Path $data) { Remove-Item -Recurse -Force $data }
    [void](New-Item -ItemType Directory -Force "$data\roaming", "$data\local")
    # What tells the seed that these folders are no one's own (CreateSampleReadingOrNull.kt).
    [void](New-Item -ItemType File "$data\roaming\sample-reading", "$data\local\sample-reading")
    $env:APPDATA = "$data\roaming"
    $env:LOCALAPPDATA = "$data\local"
    $env:BIBLE_PLANNER_TEST_AREA = $area
    $env:BIBLE_PLANNER_SAMPLE_READING = $Theme
    $process = Start-Process "$app\BiblePlanner.exe" -PassThru
    try {
        Wait-Plan $process
        # The first frames still ease in.
        Start-Sleep -Seconds 3
        Save-Window $process.MainWindowHandle "$output\$Theme.png"
        Write-Output "Wrote $output\$Theme.png"
    } finally {
        if (-not $process.HasExited) {
            [void]$process.CloseMainWindow()
            # With the bridge it started, which would keep the jars and the data open.
            if (-not $process.WaitForExit(40000)) { & taskkill.exe /T /F /PID $process.Id | Out-Null }
        }
    }
}

$saved = @{}
foreach ($name in 'APPDATA', 'LOCALAPPDATA', 'BIBLE_PLANNER_TEST_AREA', 'BIBLE_PLANNER_SAMPLE_READING') {
    $saved[$name] = [Environment]::GetEnvironmentVariable($name)
}
[void](New-Item -ItemType Directory -Force $output)
try {
    Invoke-Gradle ':windows:bridge:bridgeRuntime', '-Pbibleplanner.storeScreenshots=true'
    & dotnet build "$root\windows\app\BiblePlanner.App.csproj" -c Release -p:Platform=x64 "-p:OutputPath=$app/" -v q
    if ($LASTEXITCODE -ne 0) { throw 'The app did not build' }
    foreach ($theme in 'dark', 'light') { Save-Plan $theme }
} finally {
    foreach ($name in $saved.Keys) { [Environment]::SetEnvironmentVariable($name, $saved[$name]) }
    # The app of this checkout starts what is in that folder, which must not be the seeded build.
    Write-Output 'Building the bridge again without the sample reading'
    Invoke-Gradle ':windows:bridge:bridgeRuntime'
}
