#!/bin/sh
# Writes the test accounts' secret (docs/getting-started.md) into the built Info.plist of a Debug build of the iOS or
# Mac app. Run by each app's "Add debug secrets" build phase, after add-app-check-debug-token.sh.
#
# Why: the secret lives in local.properties, which no xcconfig can read. Only a Debug build gets it, and a secret left by
# an earlier build is removed first, in every configuration: a Release build made over a Debug one in the same folder
# must not keep it. A file without the key is left as it is, since PlistBuddy would write a Release build's again.
# DEV_SIGN_IN_SECRET in the environment, when not empty, takes the file's place. Without a secret the key is absent,
# and the login then offers no test account.
plist="$TARGET_BUILD_DIR/$INFOPLIST_PATH"
if /usr/libexec/PlistBuddy -c "Print :DevSignInSecret" "$plist" > /dev/null 2>&1; then
    /usr/libexec/PlistBuddy -c "Delete :DevSignInSecret" "$plist" > /dev/null 2>&1 || {
        echo "error: could not remove DevSignInSecret from $plist" >&2
        exit 1
    }
fi
[ "$CONFIGURATION" = "Debug" ] || exit 0
secret="${DEV_SIGN_IN_SECRET:-$(sed -n 's/^[[:space:]]*DEV_SIGN_IN_SECRET[[:space:]]*[=:]//p' "$SRCROOT/../local.properties" 2>/dev/null | tail -n 1 | tr -d '[:space:]')}"
[ -n "$secret" ] || exit 0
# Why: PlistBuddy's errors quote the command, secret included, so they stay out of the build log.
/usr/libexec/PlistBuddy -c "Add :DevSignInSecret string $secret" "$plist" > /dev/null 2>&1 || {
    echo "error: could not write DevSignInSecret into $plist" >&2
    exit 1
}
