#!/bin/sh
# Writes the one App Check debug token (docs/getting-started.md) into the built Info.plist of a Debug build of the iOS,
# Mac or watch app, and removes it from any other build. Run by the iOS and the Mac app's "Add debug secrets" build
# phase and by the watch app's "Add App Check debug token" one.
exec "$(dirname "$0")/add-debug-plist-secret.sh" AppCheckDebugToken APP_CHECK_DEBUG_TOKEN
