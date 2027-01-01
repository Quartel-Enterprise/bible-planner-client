#!/bin/bash

# Draws Google Play's listing art and stages it where supply uploads from (docs/store-listing-screenshots.md):
#   ./scripts/store-screenshots/listing-art/frame-play.sh
#   ART_LOCALES=pt-BR ./scripts/store-screenshots/listing-art/frame-play.sh
#
# 1. Robolectric draws the native screens bare (./gradlew capturePlayArt -PplayArt) into
#    build/outputs/play-art-captures/. SKIP_PLAY_CAPTURES=true draws the captures already there.
#    The watch's come after, on their own: one that stops rendering leaves the phone's listing to go on without them.
# 2. compose.mjs lays out Google Play's three devices into store_listings/listing-art/.
# 3. search-art.mjs draws the feature graphic into store_listings/search-art/.
# 4. stage-play.mjs copies them all to fastlane/metadata/android/<locale>/images/, the watch's captures as they are.
#
# Any machine: needs Node 22 and a Chrome (../chrome.mjs finds it), and the local files a debug build does.
# The covers come from a local checkout of bible-planner-media (docs/store-listing-screenshots.md#the-covers).

set -euo pipefail

ROOT="$(CDPATH='' cd -- "$(dirname -- "${BASH_SOURCE[0]}")/../../.." > /dev/null && pwd)"
ART="$ROOT/scripts/store-screenshots/listing-art"

if [ "${SKIP_PLAY_CAPTURES:-false}" != "true" ]; then
    node "$ROOT/scripts/store-screenshots/prepare-pictures.mjs"
    # Wiped first, so a renamed or dropped screen leaves no capture behind.
    rm -rf "$ROOT/build/outputs/play-art-captures"
    "$ROOT/gradlew" -p "$ROOT" capturePlayArt -PplayArt
    "$ROOT/gradlew" -p "$ROOT" :wearApp:testDebugUnitTest -PplayArt ||
        echo "The watch's captures failed: stage-play.mjs leaves out the languages they lack" >&2
fi
ART_STORE=play node "$ART/compose.mjs"
ART_STORE=play node "$ART/search-art.mjs"
node "$ART/stage-play.mjs"
