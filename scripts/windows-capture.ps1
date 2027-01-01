# What the captures of the Windows app share: scripts/readme-hero/capture-windows.ps1 and
# scripts/store-screenshots/capture-windows.ps1, which dot-source it. It builds the app with the sample reading, opens it in
# a data folder of its own, on a desktop nobody sees, and photographs its window.
$root = (Resolve-Path "$PSScriptRoot\..").Path
$app = "$root\build\windows-capture\app"
$data = "$root\build\windows-capture\data"
$startTimeout = 90
# Several times what the three languages take.
$captureMinutes = 20

Add-Type -AssemblyName UIAutomationClient, UIAutomationTypes, System.Drawing
Add-Type @'
using System;
using System.Runtime.InteropServices;
public static class CaptureWindow {
  public struct Rect { public int Left, Top, Right, Bottom; }
  [DllImport("user32.dll")] public static extern IntPtr SetThreadDpiAwarenessContext(IntPtr context);
  [DllImport("user32.dll")] public static extern uint GetDpiForSystem();
  [DllImport("user32.dll")] public static extern bool GetWindowRect(IntPtr window, out Rect rect);
  [DllImport("user32.dll")] public static extern bool PrintWindow(IntPtr window, IntPtr target, uint flags);
  [StructLayout(LayoutKind.Sequential, CharSet = CharSet.Unicode)] struct StartupInfo {
    public int Size; public string Reserved, Desktop, Title; public int X, Y, Width, Height, Columns, Rows, Fill, Flags;
    public short Show, ReservedSize; public IntPtr ReservedBytes, Input, Output, Error;
  }
  [StructLayout(LayoutKind.Sequential)] struct ProcessInfo { public IntPtr Process, Thread; public int ProcessId, ThreadId; }
  [DllImport("user32.dll", CharSet = CharSet.Unicode, SetLastError = true)] static extern IntPtr CreateDesktopW(string name, IntPtr device, IntPtr mode, int flags, uint access, IntPtr security);
  [DllImport("user32.dll")] static extern bool CloseDesktop(IntPtr desktop);
  [DllImport("kernel32.dll")] static extern IntPtr GetStdHandle(int which);
  [DllImport("kernel32.dll")] static extern bool SetHandleInformation(IntPtr handle, int mask, int flags);
  [DllImport("kernel32.dll", CharSet = CharSet.Unicode, SetLastError = true)] static extern bool CreateProcessW(string file, System.Text.StringBuilder command, IntPtr process, IntPtr thread, bool inherits, uint flags, IntPtr environment, string folder, ref StartupInfo startup, out ProcessInfo started);
  [DllImport("kernel32.dll")] static extern uint WaitForSingleObject(IntPtr handle, uint milliseconds);
  [DllImport("kernel32.dll")] static extern bool GetExitCodeProcess(IntPtr process, out int code);
  [DllImport("kernel32.dll")] static extern bool CloseHandle(IntPtr handle);
  // Runs the command on a desktop of its own, with this process' output, and returns its exit code. Ends it, with all it opened, when
  // it takes longer: nobody would see what it is stuck on.
  public static int RunOnOwnDesktop(string command, string folder, uint minutes) {
    const string name = "BiblePlannerCapture";
    var desktop = CreateDesktopW(name, IntPtr.Zero, IntPtr.Zero, 0, 0x10000000, IntPtr.Zero);
    if (desktop == IntPtr.Zero) throw new System.ComponentModel.Win32Exception();
    try {
      var startup = new StartupInfo { Desktop = name, Flags = 0x100, Input = GetStdHandle(-10), Output = GetStdHandle(-11), Error = GetStdHandle(-12) };
      startup.Size = Marshal.SizeOf(startup);
      foreach (var handle in new[] { startup.Input, startup.Output, startup.Error }) SetHandleInformation(handle, 1, 1);
      ProcessInfo started;
      if (!CreateProcessW(null, new System.Text.StringBuilder(command), IntPtr.Zero, IntPtr.Zero, true, 0, IntPtr.Zero, folder, ref startup, out started)) throw new System.ComponentModel.Win32Exception();
      try {
        if (WaitForSingleObject(started.Process, minutes * 60000) != 0) {
          System.Diagnostics.Process.Start(new System.Diagnostics.ProcessStartInfo("taskkill.exe", "/T /F /PID " + started.ProcessId) { UseShellExecute = false }).WaitForExit();
          throw new TimeoutException("The capture took longer than " + minutes + " minutes");
        }
        int code;
        GetExitCodeProcess(started.Process, out code);
        return code;
      } finally {
        CloseHandle(started.Thread);
        CloseHandle(started.Process);
      }
    } finally { CloseDesktop(desktop); }
  }
  [DllImport("dwmapi.dll")] public static extern int DwmGetWindowAttribute(IntPtr window, int attribute, out Rect rect, int size);
}
'@
# In real pixels, whatever the display's scale is.
[void][CaptureWindow]::SetThreadDpiAwarenessContext([IntPtr](-4))
$scale = [CaptureWindow]::GetDpiForSystem() / 96

function Invoke-Gradle([string[]]$Arguments) {
    & "$root\gradlew.bat" -p $root @Arguments -q
    if ($LASTEXITCODE -ne 0) { throw "Gradle failed: $Arguments" }
}

function Build-SampleApp {
    Invoke-Gradle ':windows:bridge:bridgeRuntime', '-Pbibleplanner.storeScreenshots=true'
    & dotnet build "$root\windows\app\BiblePlanner.App.csproj" -c Release -p:Platform=x64 -p:SampleReading=true "-p:OutputPath=$app/" -v q
    if ($LASTEXITCODE -ne 0) { throw 'The app did not build' }
}

# The app of this checkout starts the bridge that is in that folder, which must not stay the seeded build.
function Restore-Bridge {
    Write-Output 'Building the bridge again without the sample reading'
    Invoke-Gradle ':windows:bridge:bridgeRuntime'
}

# Runs a capture script again with -OnOwnDesktop, for the part that opens the app. Pressing a tab by UI Automation focuses it, which
# brings its window over whatever the person is doing. On another desktop it never reaches them, and Windows draws it all the same.
# UI Automation only sees the desktop it is on, so the script goes there too. The builds stay out, since their daemons live on.
function Invoke-OnOwnDesktop([string]$Script, [string]$Arguments) {
    # The PowerShell this one is, Windows PowerShell or pwsh, so both parts run alike.
    $shell = [Diagnostics.Process]::GetCurrentProcess().MainModule.FileName
    $code = [CaptureWindow]::RunOnOwnDesktop("`"$shell`" -NoProfile -ExecutionPolicy Bypass -File `"$Script`" -OnOwnDesktop $Arguments", $root, $captureMinutes)
    if ($code -ne 0) { throw "The capture failed: $code" }
}

# The window alone, without the see-through border Windows keeps around it to be resized by, nor the line it draws there.
function Save-Window([IntPtr]$Window, [string]$Path) {
    $full = New-Object CaptureWindow+Rect
    $seen = New-Object CaptureWindow+Rect
    if (-not [CaptureWindow]::GetWindowRect($Window, [ref]$full)) { throw "The window's place wasn't read" }
    if ([CaptureWindow]::DwmGetWindowAttribute($Window, 9, [ref]$seen, 16) -ne 0) { throw "The window's edge wasn't read" }
    $line = [int][Math]::Ceiling($scale)
    $crop = New-Object Drawing.Rectangle ($seen.Left - $full.Left + $line), ($seen.Top - $full.Top + $line), ($seen.Right - $seen.Left - 2 * $line), ($seen.Bottom - $seen.Top - 2 * $line)
    $bitmap = New-Object Drawing.Bitmap ($full.Right - $full.Left), ($full.Bottom - $full.Top)
    $graphics = [Drawing.Graphics]::FromImage($bitmap)
    $image = $null
    try {
        $target = $graphics.GetHdc()
        $isDrawn = [CaptureWindow]::PrintWindow($Window, $target, 2)
        $graphics.ReleaseHdc($target)
        if (-not $isDrawn) { throw "The window wasn't photographed" }
        $image = $bitmap.Clone($crop, $bitmap.PixelFormat)
        $image.Save($Path, [Drawing.Imaging.ImageFormat]::Png)
    } finally {
        if ($image) { $image.Dispose() }
        $graphics.Dispose()
        $bitmap.Dispose()
    }
    Write-Output "Wrote $Path"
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

# Every run reuses the one data folder, which the bridge of the run before, or one ended by force, may still hold a moment.
function Clear-Data {
    $watch = [Diagnostics.Stopwatch]::StartNew()
    while (Test-Path $data) {
        try { Remove-Item -Recurse -Force $data }
        catch {
            if ($watch.Elapsed.TotalSeconds -ge 30) { throw }
            Start-Sleep -Milliseconds 500
        }
    }
}

# Opens the app on the sample reading, in a window of that size before the display's scale, runs $Capture with its process
# once the plan shows, and closes it. $Variables are what CreateSampleReadingOrNull.kt reads.
function Use-SampleApp([int]$Width, [int]$Height, [hashtable]$Variables, [scriptblock]$Capture) {
    Clear-Data
    [void](New-Item -ItemType Directory -Force "$data\roaming", "$data\local")
    # What tells the seed that these folders are no one's own (CreateSampleReadingOrNull.kt).
    [void](New-Item -ItemType File "$data\roaming\sample-reading", "$data\local\sample-reading")
    $values = $Variables + @{
        APPDATA = "$data\roaming"
        LOCALAPPDATA = "$data\local"
        BIBLE_PLANNER_TEST_AREA = "0,0,$([int]($Width * $scale)),$([int]($Height * $scale))"
    }
    $saved = @{}
    foreach ($name in $values.Keys) { $saved[$name] = [Environment]::GetEnvironmentVariable($name) }
    try {
        foreach ($name in $values.Keys) { [Environment]::SetEnvironmentVariable($name, $values[$name]) }
        $process = Start-Process "$app\BiblePlanner.exe" -PassThru
        try {
            Wait-Plan $process
            # The first frames still ease in.
            Start-Sleep -Seconds 3
            & $Capture $process
        } finally {
            if (-not $process.HasExited) {
                [void]$process.CloseMainWindow()
                # With the bridge it started, which would keep the jars and the data open.
                if (-not $process.WaitForExit(40000)) { & taskkill.exe /T /F /PID $process.Id | Out-Null }
            }
        }
    } finally {
        foreach ($name in $saved.Keys) { [Environment]::SetEnvironmentVariable($name, $saved[$name]) }
    }
}
