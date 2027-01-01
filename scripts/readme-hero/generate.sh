#!/bin/bash

# Draws the README's opening image, docs/images/readme-hero-{dark,light}.webp: the sample reading plan of the store
# screenshots (docs/store-listing-screenshots.md) on Android, the iPhone, the Mac, Windows, the web and the two watches,
# each drawn by its own native UI, none covering another, in the dark theme and the light one. Every capture is a real screen of
# the app, never a mockup, so running this again after a UI change brings the image up to date.
#
#   ./scripts/readme-hero/generate.sh                                   # capture all six, then draw the image
#   READMEHERO_CAPTURES=android,web ./scripts/readme-hero/generate.sh   # capture again only those, keep the others
#   READMEHERO_CAPTURES=none ./scripts/readme-hero/generate.sh          # draw the image again from the captures
#
# The captures, dark and light, land in build/outputs/readme-hero/:
# - android: Robolectric draws the plan's Play art captures, the English phone alone (-PreadmeHero). Any machine.
# - ios: the store screenshots' UI test on the 6.7" iPhone simulator (capture-ios.sh). Needs a Mac with Xcode.
# - mac: the store screenshots' Mac capture (capture-mac.sh). It takes the Mac's screen for about half a minute and
#   needs the Screen Recording permission.
# - web: the React app over a shared library built with the seed, in a headless Chrome of its own (capture-web.mjs).
#   Any machine with Chrome.
# - wear: Robolectric draws the watch's Play listing captures in English (WearPlayArtCaptures in :wearApp, -PreadmeHero),
#   and the image takes Today, the plan's day of today. Round and dark only, as the watch is. Any machine, with
#   androidApp/google-services.json, which :wearApp needs.
# - watch: the store screenshots' Today of the Apple Watch app, on a watchOS simulator (capture-watch.sh). Dark only too.
#   Needs a Mac with Xcode and a watchOS simulator runtime.
# - windows: never captured here, since only Windows can: the image takes the captures versioned in
#   scripts/readme-hero/windows, which capture-windows.ps1 makes.
# ios, mac and watch also need the illustrated covers' checkout (docs/store-listing-screenshots.md#the-covers).
# The store screenshots' reading_plan and reading_plan_light are the plan, dark and light, and the image takes
# them as they are. Then compose.mjs lays them out (hero.html) and photographs the page.

set -euo pipefail

ROOT="$(CDPATH='' cd -- "$(dirname -- "${BASH_SOURCE[0]}")/../.." > /dev/null && pwd)"
HERE="$ROOT/scripts/readme-hero"
CAPTURES="$ROOT/build/outputs/readme-hero"
APPLE_CAPTURES="$ROOT/build/outputs/readme-hero-apple"
PLAY_CAPTURES="$ROOT/build/outputs/play-art-captures"
WEB_DIST="$ROOT/build/readme-hero/web-dist"
IMAGES="$ROOT/docs/images"
WANTED="${READMEHERO_CAPTURES:-android,ios,mac,web,wear,watch}"
DARK="reading_plan"
LIGHT="reading_plan_light"

wanted() { [[ ",$WANTED," == *",$1,"* ]]; }

if wanted windows; then
    echo "Windows is captured on Windows, by $HERE/capture-windows.ps1: leave it out of READMEHERO_CAPTURES" >&2
    exit 1
fi

mkdir -p "$CAPTURES" "$IMAGES"

if wanted android; then
    echo "Capturing Android"
    "$ROOT/gradlew" -p "$ROOT" :android:feature:reading_plan:testDebugUnitTest -PreadmeHero --rerun -q
    cp "$PLAY_CAPTURES/playphone/en-US/$DARK.png" "$CAPTURES/android-dark.png"
    cp "$PLAY_CAPTURES/playphone/en-US/$LIGHT.png" "$CAPTURES/android-light.png"
fi

if wanted wear; then
    echo "Capturing Wear OS"
    "$ROOT/gradlew" -p "$ROOT" :wearApp:testDebugUnitTest -PreadmeHero --rerun -q
    cp "$PLAY_CAPTURES/wear/en-US/today.png" "$CAPTURES/wear-dark.png"
fi

if wanted watch; then
    echo "Capturing the Apple Watch"
    STORE_SCREENSHOTS_OUTPUT="$APPLE_CAPTURES" STORE_SCREENSHOTS_LOCALES=en-US STORE_SCREENSHOTS_SCREENS=today \
        "$ROOT/scripts/store-screenshots/capture-watch.sh"
    cp "$APPLE_CAPTURES/watch/en-US/today.png" "$CAPTURES/watch-dark.png"
fi

# The folder each capture script writes its slot to, under the plan's module.
apple_capture() {
    local platform="$1" script="$2" slot="$3"
    echo "Capturing $platform"
    STORE_SCREENSHOTS_OUTPUT="$APPLE_CAPTURES" STORE_SCREENSHOTS_LOCALES=en-US \
        STORE_SCREENSHOTS_SCREENS="$DARK,$LIGHT" "$script"
    cp "$APPLE_CAPTURES/reading_plan/$slot/en-US/$DARK.png" "$CAPTURES/$platform-dark.png"
    cp "$APPLE_CAPTURES/reading_plan/$slot/en-US/$LIGHT.png" "$CAPTURES/$platform-light.png"
}
if wanted ios; then
    STORE_SCREENSHOTS_SLOTS=iphone67 apple_capture ios "$ROOT/scripts/store-screenshots/capture-ios.sh" iphone67
fi
if wanted mac; then
    apple_capture mac "$ROOT/scripts/store-screenshots/capture-mac.sh" mac
fi

if wanted web; then
    echo "Capturing the web"
    # Why: only a library built with the flag has the seed (startStoreScreenshots); the deployed one refuses it. Its
    # bundle goes to a folder of its own, so web/dist never holds a seeded build.
    "$ROOT/gradlew" -p "$ROOT" :webBridge:jsBrowserProductionLibraryDistribution -Pbibleplanner.storeScreenshots=true -q
    # Why: package.json takes the library from its folder, so a fresh checkout installs after building it, and so does
    # one whose link still points at the folder :shared built it in.
    [ "$(cd -P "$ROOT/web/node_modules/bibleplanner-shared" 2> /dev/null && pwd -P)" = "$(cd -P "$ROOT/webBridge/build/dist/js/productionLibrary" && pwd -P)" ] \
        || npm --prefix "$ROOT/web" ci
    (cd "$ROOT/web" && npx vite build --outDir "$WEB_DIST" --emptyOutDir --logLevel warn)
    port="$(node -e 'const s = require("net").createServer().listen(0, () => { console.log(s.address().port); s.close() })')"
    log="$CAPTURES/vite.log"
    # Why: Vite's own binary, not npx, so $! is the server itself and the trap below ends it rather than its wrapper.
    (cd "$ROOT/web" && exec ./node_modules/.bin/vite preview --outDir "$WEB_DIST" --port "$port" --strictPort > "$log" 2>&1) &
    vite=$!
    trap 'kill "$vite" 2> /dev/null || true' EXIT
    is_up=false
    for _ in $(seq 120); do
        if curl -sf "http://localhost:$port/" > /dev/null; then
            is_up=true
            break
        fi
        sleep 0.5
    done
    if [ "$is_up" != true ]; then
        echo "Vite didn't answer on port $port in a minute; its log:" >&2
        cat "$log" >&2
        exit 1
    fi
    node "$HERE/capture-web.mjs" "http://localhost:$port/" "$CAPTURES"
    kill "$vite" 2> /dev/null || true
    # Why: web/package.json links the library from that build folder, so a later `npm run build` or `npm run dev`
    # would otherwise bundle the seeded one.
    echo "Building the shared library again without the seed"
    "$ROOT/gradlew" -p "$ROOT" :webBridge:jsBrowserProductionLibraryDistribution -q
fi

for theme in dark light; do
    if [ ! -s "$HERE/windows/$theme.png" ]; then
        echo "No $theme.png in $HERE/windows: capture Windows first, on Windows (capture-windows.ps1)" >&2
        exit 1
    fi
done

for capture in android-dark android-light ios-dark ios-light mac-dark mac-light web-dark web-light wear-dark watch-dark; do
    if [ ! -s "$CAPTURES/$capture.png" ]; then
        echo "No $capture.png in $CAPTURES: capture ${capture%-*} first (READMEHERO_CAPTURES=${capture%-*})" >&2
        exit 1
    fi
done

node "$HERE/compose.mjs" "$CAPTURES" "$IMAGES"
