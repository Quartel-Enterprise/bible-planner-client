#!/bin/bash

# Captures the App Store's listing art, lays it out and stages it where deliver uploads from
# (docs/store-listing-screenshots.md):
#   ./scripts/store-screenshots/listing-art/frame-app-store.sh
#   ART_LOCALES=pt-BR ./scripts/store-screenshots/listing-art/frame-app-store.sh
#   ART_DEVICES=apple_watch ./scripts/store-screenshots/listing-art/frame-app-store.sh  # the Apple Watch's alone
#
# 1. capture-ios.sh photographs the seeded iOS app on the simulator, every screen of screens.tsv, into
#    build/outputs/swiftui-screenshot-captures/, on the slots of ART_DEVICES (all of them by default).
#    SKIP_IOS_CAPTURES=true draws the captures already there.
# 2. compose.mjs draws each App Store device into store_listings/listing-art/.
# 3. stage-app-store.mjs copies it to fastlane/screenshots/<locale>/.
#
# The Apple Watch's screenshots, which capture-watch.sh takes and draw-watch.mjs numbers with no art, go along while the
# watch app is in the App Store build (SHIPS_APPLE_WATCH in compose.mjs).
#
# Needs a Mac with Xcode for the captures, Node 22 and a Chrome (../chrome.mjs finds it). Look at the captures before
# they go anywhere: a simulator can photograph a screen before it has loaded.
# The covers come from a local checkout of bible-planner-media (docs/store-listing-screenshots.md#the-covers).

set -euo pipefail

ROOT="$(CDPATH='' cd -- "$(dirname -- "${BASH_SOURCE[0]}")/../../.." > /dev/null && pwd)"
ART="$ROOT/scripts/store-screenshots/listing-art"

# The simulator slots the art's App Store devices draw from (DEVICES in compose.mjs): all of them, or those of
# ART_DEVICES. The iPad 11" draws the 13" capture.
slots=""
drawn=""
has_watch=false
has_duo=false
shelves="$(node --input-type=module -e 'const { appStoreShelves } = await import(process.argv[2]); console.log(appStoreShelves().join(" "))' shelves "$ART/compose.mjs")"
ART_DEVICES="${ART_DEVICES:-${shelves// /,}}"
for device in ${ART_DEVICES//,/ }; do
    case "$device" in
        apple_watch)
            has_watch=true
            continue
            ;;
        iphone_6_5) slot=iphone65 ;;
        iphone_6_7) slot=iphone67 ;;
        ipad_13 | ipad_11) slot=ipad13 ;;
        iphone_duo)
            # Last, below: its open slot waits for a person to open the hinge, and the others can be taken with nobody there.
            has_duo=true
            slot=""
            ;;
        *)
            echo "❌ ART_DEVICES names $device, which isn't an App Store device"
            exit 1
            ;;
    esac
    drawn="${drawn:+$drawn,}$device"
    if [ -n "$slot" ] && [[ " $slots " != *" $slot "* ]]; then
        slots="${slots:+$slots }$slot"
    fi
done
if [ "$has_duo" = true ]; then
    slots="${slots:+$slots }iphoneduo iphoneduoopen"
fi

if [ "${SKIP_IOS_CAPTURES:-false}" != "true" ]; then
    if [ -n "$slots" ]; then
        STORE_SCREENSHOTS_SLOTS="$slots" STORE_SCREENSHOTS_LOCALES="${ART_LOCALES:-}" "$ROOT/scripts/store-screenshots/capture-ios.sh"
    fi
    if [ "$has_watch" = true ]; then
        STORE_SCREENSHOTS_LOCALES="${ART_LOCALES:-}" "$ROOT/scripts/store-screenshots/capture-watch.sh"
    fi
fi
if [ -n "$drawn" ]; then
    ART_STORE=app-store ART_DEVICES="$drawn" node "$ART/compose.mjs"
fi
if [ "$has_watch" = true ]; then
    node "$ART/draw-watch.mjs"
    if [ -z "$drawn" ] && [[ " $shelves " != *" apple_watch "* ]]; then
        echo "Not staged: the App Store build has no Apple Watch app yet (SHIPS_APPLE_WATCH in compose.mjs)"
        exit 0
    fi
fi
node "$ART/stage-app-store.mjs"
