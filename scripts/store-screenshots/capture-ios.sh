#!/bin/bash

# Captures the App Store screenshots of the SwiftUI app on the iOS simulator (docs/store-listing-screenshots.md):
#   ./scripts/store-screenshots/capture-ios.sh
#   STORE_SCREENSHOTS_SLOTS=iphone67 STORE_SCREENSHOTS_LOCALES=pt-BR ./scripts/store-screenshots/capture-ios.sh
#
# It builds the iosAppStoreScreenshots UI tests once, then runs them on one simulator per slot. Each run launches a
# Debug build seeded with the sample reading once per language and screen of locales.tsv and screens.tsv, and writes
# build/outputs/swiftui-screenshot-captures/<module>/<slot>/<locale>/<fileName>.png, which listing-art/compose.mjs lays
# out (listing-art/frame-app-store.sh runs both). Needs a Mac with Xcode; leave the simulators alone while it runs.
# The covers come from a local checkout of bible-planner-media, drawn with Node and a Chrome
# (docs/store-listing-screenshots.md#the-covers).

set -euo pipefail

ROOT="$(CDPATH='' cd -- "$(dirname -- "${BASH_SOURCE[0]}")/../.." > /dev/null && pwd)"
TABLES="$ROOT/scripts/store-screenshots"
OUTPUT="${STORE_SCREENSHOTS_OUTPUT:-$ROOT/build/outputs/swiftui-screenshot-captures}"
WORK="$ROOT/build/store-screenshots"
DERIVED_DATA="$WORK/DerivedData"
LOGS="$WORK/logs"
SCHEME="iosAppStoreScreenshots"
SLOTS="${STORE_SCREENSHOTS_SLOTS:-iphone65 iphone67 ipad13 iphoneduo iphoneduoopen}"
# How long the open Duo's slot waits for someone, or a tool, to open it, and its inner display's number in `simctl io`.
OPEN_TIMEOUT="${STORE_SCREENSHOTS_OPEN_TIMEOUT:-600}"
DUO_INNER_DISPLAY=3
LOCALES="${STORE_SCREENSHOTS_LOCALES:-}"
# Some screens of screens.tsv by file name (scripts/readme-hero takes the plan's two), or all of them.
SCREENS="${STORE_SCREENSHOTS_SCREENS:-}"

# The simulator each slot is captured on: its screen is the slot's size (DEVICES in
# listing-art/compose.mjs) in points and scale.
device_type() {
    case "$1" in
        iphone65) echo "iPhone 14 Plus" ;;                       # 428x926 @3x
        iphone67) echo "iPhone 15 Pro Max" ;;                    # 430x932 @3x
        ipad13) echo "iPad Pro (12.9-inch) (6th generation)" ;;  # 1024x1366 @2x
        iphoneduo | iphoneduoopen) echo "iPhone Duo" ;;          # 466x678 @3x closed, 951x669 @3x open
        *)
            echo "Unknown slot $1: one of iphone65, iphone67, ipad13, iphoneduo, iphoneduoopen" >&2
            exit 1
            ;;
    esac
}

newest_ios_runtime() {
    xcrun simctl list runtimes available --json | jq -r --arg device "$1" '
        [.runtimes[] | select(.platform == "iOS") | select(any(.supportedDeviceTypes[]; .name == $device))]
        | sort_by(.version | split(".") | map(tonumber)) | last | .identifier // empty'
}

# Whether the Duo is open: its inner display, off and upright while closed, then draws the screen lying down.
duo_is_open() {
    local probe width height
    probe="$(mktemp -d)"
    xcrun simctl io "$1" screenshot --display="$DUO_INNER_DISPLAY" "$probe/inner.png" > /dev/null 2>&1 || true
    width="$(sips -g pixelWidth "$probe/inner.png" 2> /dev/null | awk '/pixelWidth/ { print $2 }')"
    height="$(sips -g pixelHeight "$probe/inner.png" 2> /dev/null | awk '/pixelHeight/ { print $2 }')"
    rm -rf "$probe"
    [ "${width:-0}" -gt "${height:-0}" ]
}

# The Duo boots closed, and no command line tool moves its hinge: Device Hub's Open button does.
wait_for_open_duo() {
    local waited=0
    echo "Open the simulator \"Store screenshots iphoneduo\" ($1): Device Hub, the Open button under the device"
    until duo_is_open "$1"; do
        [ "$waited" -lt "$OPEN_TIMEOUT" ] || return 1
        sleep 2
        waited=$((waited + 2))
    done
    # The fold's animation.
    sleep 3
}

# One simulator per slot, "Store screenshots <slot>", made once and reused. The Duo's two slots share theirs.
simulator_for() {
    local slot="$1" name="Store screenshots ${1%open}" device runtime udid
    udid="$(xcrun simctl list devices --json | jq -r --arg name "$name" \
        '[.devices[][] | select(.name == $name and .isAvailable)][0].udid // empty')"
    if [ -z "$udid" ]; then
        device="$(device_type "$slot")"
        runtime="$(newest_ios_runtime "$device")"
        if [ -z "$runtime" ]; then
            echo "❌ No installed iOS simulator runtime takes the $device: add one in Xcode › Settings › Components" >&2
            return 1
        fi
        udid="$(xcrun simctl create "$name" "$device" "$runtime")"
    fi
    echo "$udid"
}

# The modules the captures write, so a slot starts without an earlier run's files.
captured_modules() {
    grep -v '^#' "$TABLES/screens.tsv" | cut -f2 | sort -u
}

mkdir -p "$LOGS"
node "$TABLES/prepare-pictures.mjs"
echo "Building the $SCHEME UI tests (log: $LOGS/build.log)"
xcodebuild build-for-testing \
    -project "$ROOT/iosApp/iosApp.xcodeproj" \
    -scheme "$SCHEME" \
    -configuration Debug \
    -destination 'generic/platform=iOS Simulator' \
    -derivedDataPath "$DERIVED_DATA" \
    > "$LOGS/build.log" 2>&1 || {
    tail -40 "$LOGS/build.log"
    echo "❌ The UI tests didn't build"
    exit 1
}

failed=()
for slot in $SLOTS; do
    # Why: a slot whose device no installed runtime takes (the Duo has one of its own) fails alone, not the whole run.
    if ! udid="$(simulator_for "$slot")" || [ -z "$udid" ]; then
        echo "Failed $slot: no simulator for it"
        failed+=("$slot")
        continue
    fi
    echo "Capturing $slot on $udid"
    xcrun simctl bootstatus "$udid" -b > /dev/null
    if [ "$slot" = iphoneduoopen ] && ! wait_for_open_duo "$udid"; then
        echo "Failed $slot: nobody opened it in $OPEN_TIMEOUT seconds"
        failed+=("$slot")
        xcrun simctl shutdown "$udid" || true
        continue
    fi
    # Only the languages and screens this run captures, so a run limited to some keeps the others' captures.
    for module in $(captured_modules); do
        if [ -n "$SCREENS" ]; then
            for name in ${SCREENS//,/ }; do
                if [ -z "$LOCALES" ]; then
                    rm -f "${OUTPUT:?}/$module/$slot"/*/"$name.png"
                else
                    for locale in ${LOCALES//,/ }; do
                        rm -f "${OUTPUT:?}/$module/$slot/$locale/$name.png"
                    done
                fi
            done
        elif [ -z "$LOCALES" ]; then
            rm -rf "${OUTPUT:?}/$module/$slot"
        else
            for locale in ${LOCALES//,/ }; do
                rm -rf "${OUTPUT:?}/$module/$slot/$locale"
            done
        fi
    done
    # Not in parallel, or xcodebuild boots a fresh clone of the simulator for one test.
    if TEST_RUNNER_STORE_SCREENSHOTS_OUTPUT="$OUTPUT" \
        TEST_RUNNER_STORE_SCREENSHOTS_TABLES="$TABLES" \
        TEST_RUNNER_STORE_SCREENSHOTS_PICTURES="$WORK/pictures" \
        TEST_RUNNER_STORE_SCREENSHOTS_SLOT="$slot" \
        TEST_RUNNER_STORE_SCREENSHOTS_LOCALES="$LOCALES" \
        TEST_RUNNER_STORE_SCREENSHOTS_SCREENS="$SCREENS" \
        xcodebuild test-without-building \
        -project "$ROOT/iosApp/iosApp.xcodeproj" \
        -scheme "$SCHEME" \
        -destination "id=$udid" \
        -parallel-testing-enabled NO \
        -derivedDataPath "$DERIVED_DATA" \
        > "$LOGS/$slot.log" 2>&1; then
        echo "Captured $slot"
    else
        echo "Failed $slot: see $LOGS/$slot.log"
        failed+=("$slot")
    fi
    xcrun simctl shutdown "$udid" || true
done

if [ "${#failed[@]}" -gt 0 ]; then
    echo "❌ The App Store captures failed for: ${failed[*]}"
    exit 1
fi
echo "✅ Captures in $OUTPUT"
