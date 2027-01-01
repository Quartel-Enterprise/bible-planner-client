#!/bin/bash

# Captures the App Store screenshots of the Apple Watch app (docs/store-listing-screenshots.md#apple-watch-captures):
#   ./scripts/store-screenshots/capture-watch.sh
#   STORE_SCREENSHOTS_LOCALES=pt-BR STORE_SCREENSHOTS_SCREENS=today,reader ./scripts/store-screenshots/capture-watch.sh
#
# It builds the Debug watch app, then launches it on a watchOS simulator once per language of locales.tsv and screen,
# on the sample reading (WatchStoreScreenshotsRun in iosApp/watchApp), and photographs each into
#   build/outputs/swiftui-screenshot-captures/watch/<tag>/<screen>.png
# which listing-art/draw-watch.mjs turns into the listing's. The README's image takes the English Today
# (scripts/readme-hero/generate.sh). STORE_SCREENSHOTS_OUTPUT moves the folder.
#
# A watch simulator takes no fixed clock (`simctl status_bar` refuses it), so it is started in the time zone where the
# minute of the photographs is 9:41, the time on every other device of the listing. A screen that isn't ready within that
# minute is taken in the next start.
#
# The simulator is made once, named "Store screenshots watch": an Apple Watch Series 12 (46mm), whose 416x496 screen is
# one of the sizes App Store Connect takes. Needs a Mac with Xcode, Node, jq and a watchOS simulator runtime.
# The covers come from a local checkout of bible-planner-media, drawn with Node and a Chrome
# (docs/store-listing-screenshots.md#the-covers).

set -euo pipefail

ROOT="$(CDPATH='' cd -- "$(dirname -- "${BASH_SOURCE[0]}")/../.." > /dev/null && pwd)"
TABLES="$ROOT/scripts/store-screenshots"
OUTPUT="${STORE_SCREENSHOTS_OUTPUT:-$ROOT/build/outputs/swiftui-screenshot-captures}/watch"
LOCALES="${STORE_SCREENSHOTS_LOCALES:-}"
SCREENS="${STORE_SCREENSHOTS_SCREENS:-}"
NAME="Store screenshots watch"
DEVICE="Apple Watch Series 12 (46mm)"
DERIVED_DATA="$ROOT/iosApp/build/DerivedData"
APP="$DERIVED_DATA/Build/Products/Debug-watchsimulator/BiblePlannerWatch.app"
PICTURES="$ROOT/build/store-screenshots/pictures"
SHOWN_MINUTE=$((9 * 60 + 41))
# How long after a start its minute comes: the simulator's boot, the install and Today's database.
LEAD_SECONDS=55
READY_TIMEOUT=60
ATTEMPTS=4

wanted() { [ -z "$1" ] || [[ ",$1," == *",$2,"* ]]; }

# The watch's shelf in a language, in order (BARE_DEVICES in compose.mjs, whose names are WatchStoreScreenshotsRun.Screen's).
shelf_of() {
    node --input-type=module -e 'const { storyOf } = await import(process.argv[2]); console.log(storyOf("apple_watch", process.argv[3]).map(({ screen }) => screen).join(" "))' \
        shelf "$TABLES/listing-art/compose.mjs" "$1"
}

every_tag="$(grep -v '^#' "$TABLES/locales.tsv" | cut -f1 | xargs)"
for tag in ${LOCALES//,/ }; do
    if [[ " $every_tag " != *" $tag "* ]]; then
        echo "❌ STORE_SCREENSHOTS_LOCALES names $tag, which is none of: $every_tag" >&2
        exit 1
    fi
done
every_screen="$(shelf_of en-US)"
for screen in ${SCREENS//,/ }; do
    if [[ " $every_screen " != *" $screen "* ]]; then
        echo "❌ STORE_SCREENSHOTS_SCREENS names $screen, which is none of: $every_screen" >&2
        exit 1
    fi
done

node "$TABLES/prepare-pictures.mjs"

udid="$(xcrun simctl list devices --json | jq -r --arg name "$NAME" \
    '[.devices[][] | select(.name == $name and .isAvailable)][0].udid // empty')"
if [ -z "$udid" ]; then
    # Why: the newest runtime that takes this watch, as capture-ios.sh picks the iPhone's.
    runtime="$(xcrun simctl list runtimes available --json | jq -r --arg device "$DEVICE" '
        [.runtimes[] | select(.platform == "watchOS") | select(any(.supportedDeviceTypes[]; .name == $device))]
        | sort_by(.version | split(".") | map(tonumber)) | last | .identifier // empty')"
    if [ -z "$runtime" ]; then
        echo "❌ No installed watchOS simulator runtime takes the $DEVICE: add one in Xcode › Settings › Components" >&2
        exit 1
    fi
    # Why: named only once it is set up, or the next run would take one left halfway for ready.
    udid="$(xcrun simctl create "$NAME (setting up)" "$DEVICE" "$runtime")"
    trap 'xcrun simctl delete "$udid"' EXIT
    # Why: the system's clock follows the watch's own region, not the app's: "9:41" and not "09:41".
    xcrun simctl bootstatus "$udid" -b > /dev/null
    xcrun simctl spawn "$udid" defaults write -g AppleLocale -string en_US
    xcrun simctl shutdown "$udid"
    xcrun simctl rename "$udid" "$NAME"
    trap - EXIT
fi

# Why: a Debug build, the only one whose framework has the sample reading.
xcodebuild -project "$ROOT/iosApp/iosApp.xcodeproj" -scheme watchApp -configuration Debug \
    -destination "platform=watchOS Simulator,id=$udid" -derivedDataPath "$DERIVED_DATA" \
    CODE_SIGNING_ALLOWED=NO -quiet build
bundle_id="$(/usr/libexec/PlistBuddy -c 'Print CFBundleIdentifier' "$APP/Info.plist")"

shots="$(mktemp -d)"
trap 'rm -rf "$shots"; xcrun simctl shutdown "$udid" 2> /dev/null || true' EXIT

# Starts the watch so that `minute` (since 1970) reads 9:41 on it. The app is installed on the first start only: a
# simulator keeps it across a restart.
is_installed=false
boot_for() {
    local offset sign=+
    offset=$(((SHOWN_MINUTE - $1 % 1440 + 2160) % 1440 - 720))
    if [ "$offset" -lt 0 ]; then
        sign=-
        offset=$((-offset))
    fi
    xcrun simctl shutdown "$udid" 2> /dev/null || true
    SIMCTL_CHILD_TZ="$(printf 'GMT%s%02d%02d' "$sign" $((offset / 60)) $((offset % 60)))" xcrun simctl boot "$udid"
    xcrun simctl bootstatus "$udid" > /dev/null
    if [ "$is_installed" != true ]; then
        xcrun simctl install "$udid" "$APP"
        is_installed=true
    fi
}

# Opens the app on a screen and waits until it says it drew it: the launch screen is as still as a finished one.
open_screen() {
    local tag="$1" language="$2" locale="$3" screen="$4" ready
    ready="$(xcrun simctl get_app_container "$udid" "$bundle_id" data)/tmp/store-screenshot-ready"
    rm -f "$ready"
    xcrun simctl launch --terminate-running-process "$udid" "$bundle_id" -StoreScreenshotsLanguage "$tag" \
        -StoreScreenshotsScreen "$screen" -StoreScreenshotsPictures "$PICTURES" -AppleLanguages "($language)" -AppleLocale "$locale" > /dev/null
    for _ in $(seq $((READY_TIMEOUT * 2))); do
        [ -e "$ready" ] && return 0
        sleep 0.5
    done
    echo "❌ $tag $screen didn't open" >&2
    return 1
}

# Photographs the watch once two shots in a row are the same, within `minute`; fails when it ran out.
shoot() {
    local minute="$1" file="$2" previous=""
    while [ $(($(date +%s) / 60)) -lt "$minute" ]; do sleep 0.5; done
    while :; do
        sleep 1
        if ! xcrun simctl io "$udid" screenshot --mask=ignored "$shots/shot.png" > /dev/null 2> "$shots/error.txt"; then
            cat "$shots/error.txt" >&2
            return 1
        fi
        [ $(($(date +%s) / 60)) -eq "$minute" ] || return 1
        if [ -n "$previous" ] && cmp -s "$shots/shot.png" "$previous"; then
            mv "$shots/shot.png" "$file"
            return
        fi
        previous="$shots/previous.png"
        mv "$shots/shot.png" "$previous"
    done
}

failed=0
# Why: the table is read on its own descriptor, so no command in the loop that reads its input can eat the next languages.
while IFS=$'\t' read -r tag language locale _ <&3; do
    wanted "$LOCALES" "$tag" || continue
    left=()
    shelf="$(shelf_of "$tag")"
    for screen in $shelf; do
        if wanted "$SCREENS" "$screen"; then
            left+=("$screen")
            rm -f "$OUTPUT/$tag/$screen.png"
        fi
    done
    # Why: a language whose shelf has none of the screens asked for (Spanish has no chapter player) needs no start.
    [ "${#left[@]}" -gt 0 ] || continue
    mkdir -p "$OUTPUT/$tag"
    for _ in $(seq "$ATTEMPTS"); do
        minute=$((($(date +%s) + LEAD_SECONDS + 59) / 60))
        boot_for "$minute"
        while [ "${#left[@]}" -gt 0 ]; do
            open_screen "$tag" "$language" "$locale" "${left[0]}" || break
            shoot "$minute" "$OUTPUT/$tag/${left[0]}.png" || break
            echo "Captured $tag ${left[0]}"
            left=("${left[@]:1}")
        done
        [ "${#left[@]}" -gt 0 ] || break
    done
    if [ "${#left[@]}" -gt 0 ]; then
        echo "❌ Not captured in $tag: ${left[*]}" >&2
        failed=1
    fi
done 3< <(grep -v '^#' "$TABLES/locales.tsv" | grep -v '^$')
exit "$failed"
