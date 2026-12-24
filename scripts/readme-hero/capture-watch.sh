#!/bin/bash

# Captures the Apple Watch of the README's image (scripts/readme-hero/generate.sh): builds the watch app's Debug build for
# a watchOS simulator, launches it with -StoreScreenshotsLanguage, which opens it on the sample reading instead of an
# account (WatchStoreScreenshots in :watchShared), and photographs Today. Writes
#   <output folder>/watch-dark.png   (the watch is dark only; hero.html uses it in both themes)
#
#   ./scripts/readme-hero/capture-watch.sh <output folder>
#
# The simulator is made once, named "Bible Planner README watch": an Apple Watch Series 12 (46mm). Needs a Mac with
# Xcode and a watchOS simulator runtime (Xcode > Settings > Components).

set -euo pipefail

ROOT="$(CDPATH='' cd -- "$(dirname -- "${BASH_SOURCE[0]}")/../.." > /dev/null && pwd)"
OUTPUT="${1:?Usage: capture-watch.sh <output folder>}"
NAME="Bible Planner README watch"
DEVICE="Apple Watch Series 12 (46mm)"
DERIVED_DATA="$ROOT/iosApp/build/DerivedData"
APP="$DERIVED_DATA/Build/Products/Debug-watchsimulator/BiblePlanner.app"

udid="$(xcrun simctl list devices --json | jq -r --arg name "$NAME" \
    '[.devices[][] | select(.name == $name and .isAvailable)][0].udid // empty')"
if [ -z "$udid" ]; then
    # Why: the newest runtime that takes this watch, as capture-ios.sh picks the iPhone's.
    runtime="$(xcrun simctl list runtimes available --json | jq -r --arg device "$DEVICE" '
        [.runtimes[] | select(.platform == "watchOS") | select(any(.supportedDeviceTypes[]; .name == $device))]
        | sort_by(.version | split(".") | map(tonumber)) | last | .identifier // empty')"
    if [ -z "$runtime" ]; then
        echo "No installed watchOS simulator runtime takes the $DEVICE: add one in Xcode > Settings > Components" >&2
        exit 1
    fi
    udid="$(xcrun simctl create "$NAME" "$DEVICE" "$runtime")"
fi

# Why: a Debug build, the only one whose framework has the sample reading.
xcodebuild -project "$ROOT/iosApp/iosApp.xcodeproj" -scheme watchApp -configuration Debug \
    -destination "platform=watchOS Simulator,id=$udid" -derivedDataPath "$DERIVED_DATA" \
    CODE_SIGNING_ALLOWED=NO -quiet build
bundle_id="$(/usr/libexec/PlistBuddy -c 'Print CFBundleIdentifier' "$APP/Info.plist")"

shot="$OUTPUT/watch-dark.png"
previous="$OUTPUT/.watch-previous.png"
mkdir -p "$OUTPUT"
trap 'rm -f "$previous"; xcrun simctl shutdown "$udid" 2> /dev/null || true' EXIT
xcrun simctl bootstatus "$udid" -b > /dev/null
xcrun simctl install "$udid" "$APP"
xcrun simctl launch --terminate-running-process "$udid" "$bundle_id" \
    -StoreScreenshotsLanguage en-US -AppleLanguages '(en-US)' -AppleLocale en_US > /dev/null

# Why: Kotlin starting and the seed take a few seconds, longer on a cold simulator, so this photographs until two shots
# in a row are the same, never after a fixed wait. The clock's minute may turn between them, and the next pair is equal.
rm -f "$shot" "$previous"
is_still=false
for _ in $(seq 40); do
    sleep 2
    xcrun simctl io "$udid" screenshot --mask=black "$shot" > /dev/null 2>&1 || continue
    # Why: the launch screen is still too, but near black: a few KB, where Today is some 40.
    if [ "$(stat -f%z "$shot")" -gt 15000 ] && [ -f "$previous" ] && cmp -s "$shot" "$previous"; then
        is_still=true
        break
    fi
    cp "$shot" "$previous"
done
if [ "$is_still" != true ]; then
    rm -f "$shot"
    echo "The watch app didn't settle on Today" >&2
    exit 1
fi
echo "Wrote $shot"
