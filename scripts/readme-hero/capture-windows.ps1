# Captures the Windows app's reading plan for the README's image (docs/store-listing-screenshots.md#the-readme-image),
# dark and light, into scripts/readme-hero/windows, which is versioned: no Mac can make these two.
#
#   powershell -ExecutionPolicy Bypass -File scripts/readme-hero/capture-windows.ps1
#
# Needs Windows, JDK 21 (JAVA_HOME) and the .NET 11 SDK. The app runs on the sample reading, in a data folder of its own,
# on a desktop nobody sees, for about half a minute. -OnOwnDesktop is the script's own, for the part it runs there.
param([switch]$OnOwnDesktop)
$ErrorActionPreference = 'Stop'
. "$PSScriptRoot\..\windows-capture.ps1"
$output = "$PSScriptRoot\windows"

[void](New-Item -ItemType Directory -Force $output)
if ($OnOwnDesktop) {
    foreach ($theme in 'dark', 'light') {
        # The window's size is the Mac's in the image.
        Use-SampleApp -Width 1200 -Height 750 -Variables @{ BIBLE_PLANNER_SAMPLE_READING = $theme } -Capture {
            param($process)
            Save-Window $process.MainWindowHandle "$output\$theme.png"
        }
    }
    exit 0
}
try {
    Build-SampleApp
    Invoke-OnOwnDesktop $PSCommandPath
} finally {
    Restore-Bridge
}
