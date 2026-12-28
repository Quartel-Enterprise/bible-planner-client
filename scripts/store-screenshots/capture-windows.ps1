# Captures the Windows app's screens for the Microsoft Store's listing (docs/store-listing-screenshots.md#windows-captures),
# in every language of locales.tsv, into build/outputs/microsoft-store/<tag>. The Partner Center takes them as they are.
#
#   powershell -ExecutionPolicy Bypass -File scripts/store-screenshots/capture-windows.ps1 [-Languages pt-BR,es]
#
# Needs Windows, JDK 21 (JAVA_HOME) and the .NET 11 SDK. The app runs on the sample reading, in a data folder of its own,
# without taking the focus or making a sound. It stays on screen for about a minute per language.
param([string[]]$Languages = @())
$ErrorActionPreference = 'Stop'
. "$PSScriptRoot\..\windows-capture.ps1"
$output = "$root\build\outputs\microsoft-store"
$pictures = "$PSScriptRoot\episodes"
# What the Store takes, in pixels, whatever the display's scale is.
$minimumWidth = 1366
$minimumHeight = 768
$maximumWidth = 3840
$maximumHeight = 2160
$elementTimeout = 15

# -File hands a list over as one text.
$Languages = @($Languages -split ',' | Where-Object { $_ })
$tags = @(Get-Content "$PSScriptRoot\locales.tsv" | Where-Object { $_ -and -not $_.StartsWith('#') } | ForEach-Object { $_.Split("`t")[0] })
$unknown = @($Languages | Where-Object { $_ -notin $tags })
if ($unknown) { throw "Not in locales.tsv: $unknown" }
if ($Languages) { $tags = $Languages }

# By the element's id in the XAML or, where a list makes them, by a pattern of its name, which is in the language captured.
function Find-Button([Windows.Automation.AutomationElement]$Window, [string]$Name) {
    $isButton = New-Object Windows.Automation.PropertyCondition ([Windows.Automation.AutomationElement]::ControlTypeProperty), ([Windows.Automation.ControlType]::Button)
    $Window.FindAll('Descendants', $isButton) | Where-Object { $_.Current.Name -match $Name } | Select-Object -First 1
}

function Find-Element([Windows.Automation.AutomationElement]$Window, [string]$Id, [string]$Name) {
    $watch = [Diagnostics.Stopwatch]::StartNew()
    while ($watch.Elapsed.TotalSeconds -lt $elementTimeout) {
        if ($Id) {
            $isIt = New-Object Windows.Automation.PropertyCondition ([Windows.Automation.AutomationElement]::AutomationIdProperty), $Id
            $found = $Window.FindFirst('Descendants', $isIt)
        } else {
            $found = Find-Button $Window -Name $Name
        }
        if ($found) { return $found }
        Start-Sleep -Milliseconds 300
    }
    throw "Not on the screen after $elementTimeout seconds: $Id$Name"
}

function Open-Element([Windows.Automation.AutomationElement]$Window, [string]$Id, [string]$Name) {
    $element = Find-Element $Window -Id $Id -Name $Name
    $pattern = $null
    if ($element.TryGetCurrentPattern([Windows.Automation.InvokePattern]::Pattern, [ref]$pattern)) { $pattern.Invoke() }
    elseif ($element.TryGetCurrentPattern([Windows.Automation.ExpandCollapsePattern]::Pattern, [ref]$pattern)) { $pattern.Expand() }
    else { $element.GetCurrentPattern([Windows.Automation.SelectionItemPattern]::Pattern).Select() }
}

function Save-Screen([Diagnostics.Process]$Process, [string]$Folder, [string]$File) {
    # Until what the screen loads is in, and its first frames have eased in.
    Start-Sleep -Seconds 3
    $path = "$Folder\$File.png"
    Save-Window $Process.MainWindowHandle $path
    $image = [Drawing.Image]::FromFile($path)
    try {
        if ($image.Width -lt $minimumWidth -or $image.Height -lt $minimumHeight) {
            throw "$path is $($image.Width)x$($image.Height): the Store takes ${minimumWidth}x$minimumHeight or more"
        }
        if ($image.Width -gt $maximumWidth -or $image.Height -gt $maximumHeight) {
            throw "$path is $($image.Width)x$($image.Height): the Store takes ${maximumWidth}x$maximumHeight or less, so lower the display's scale"
        }
    } finally { $image.Dispose() }
}

# Genesis 1-3, the first day of the plan, which every other listing's captures show too.
function Open-SampleDay([Windows.Automation.AutomationElement]$Window) {
    Open-Element $Window -Id 'PlansItem'
    # Only the plan has it, so the page before is gone.
    [void](Find-Element $Window -Id 'ChronologicalOption')
    # The names are "Week 1" and "Day 1, Genesis 1-3" in the language captured. The week stays open once it was opened.
    if (-not (Find-Button $Window -Name '^\S+ 1, ')) { Open-Element $Window -Name '^\S+ 1$' }
    Open-Element $Window -Name '^\S+ 1, '
}

function Save-Listing([string]$Tag) {
    $folder = "$output\$Tag"
    if (Test-Path $folder) { Remove-Item -Recurse -Force $folder }
    [void](New-Item -ItemType Directory -Force $folder)
    $variables = @{ BIBLE_PLANNER_SAMPLE_LANGUAGE = $Tag; BIBLE_PLANNER_SAMPLE_PICTURES = $pictures }
    Use-SampleApp -Width 1400 -Height 800 -Variables ($variables + @{ BIBLE_PLANNER_SAMPLE_READING = 'dark'; BIBLE_PLANNER_SAMPLE_LISTING = 'true' }) -Capture {
        param($process)
        $window = [Windows.Automation.AutomationElement]::FromHandle($process.MainWindowHandle)
        Save-Screen $process $folder '01_reading_plan'
        Open-Element $window -Id 'EpisodesItem'
        Save-Screen $process $folder '02_episodes'
        Open-SampleDay $window
        Open-Element $window -Name '^G\S+ 1$'
        Save-Screen $process $folder '03_reader'
        Open-SampleDay $window
        Open-Element $window -Id 'StudyButton'
        Save-Screen $process $folder '04_study'
        Open-SampleDay $window
        Open-Element $window -Id 'AskAiButton'
        Save-Screen $process $folder '06_chat'
        Open-Element $window -Id 'BooksItem'
        Save-Screen $process $folder '07_books'
        # Last, since its bar stays under the other screens.
        Open-Element $window -Id 'EpisodesItem'
        Open-Element $window -Name '^G\S+, 16 / 16'
        Open-Element $window -Name '\. 0, '
        Save-Screen $process $folder '05_episode_player'
    }
    Use-SampleApp -Width 1400 -Height 800 -Variables ($variables + @{ BIBLE_PLANNER_SAMPLE_READING = 'light' }) -Capture {
        param($process)
        Save-Screen $process $folder '08_reading_plan_light'
    }
}

try {
    Build-SampleApp
    foreach ($tag in $tags) { Save-Listing $tag }
} finally {
    Restore-Bridge
}
