#!/bin/sh
# Writes the one App Check debug token (docs/getting-started.md) into the built Info.plist of a Debug build of the iOS,
# Mac or watch app. Run by the iOS and the Mac app's "Add debug secrets" build phase and by the watch app's "Add App
# Check debug token" one.
#
# Why: the token lives in local.properties, which no xcconfig can read. Only a Debug build gets it, and a token left by
# an earlier build is removed first. APP_CHECK_DEBUG_TOKEN in the environment, when not empty, takes the file's place.
[ "$CONFIGURATION" = "Debug" ] || exit 0
plist="$TARGET_BUILD_DIR/$INFOPLIST_PATH"
/usr/libexec/PlistBuddy -c "Delete :AppCheckDebugToken" "$plist" > /dev/null 2>&1 || true
token="${APP_CHECK_DEBUG_TOKEN:-$(sed -n 's/^[[:space:]]*APP_CHECK_DEBUG_TOKEN[[:space:]]*[=:]//p' "$SRCROOT/../local.properties" 2>/dev/null | tail -n 1 | tr -d '[:space:]')}"
[ -n "$token" ] || exit 0
/usr/libexec/PlistBuddy -c "Add :AppCheckDebugToken string $token" "$plist"
