#!/bin/sh
# Writes one of the debug build's secrets (docs/getting-started.md) into the built Info.plist of a Debug build of an
# Apple app: add-debug-plist-secret.sh <Info.plist key> <its name in local.properties and in the environment>.
# Called by add-app-check-debug-token.sh and add-dev-sign-in-secret.sh, which the apps' build phases run.
#
# Why: the secrets live in local.properties, which no xcconfig can read. Only a Debug build gets one, and a value left
# by an earlier build is removed first, in every configuration: a Release build made over a Debug one in the same
# folder must not keep it. A file without the key is left as it is, since PlistBuddy would write a Release build's
# again. A variable of the same name in the environment, when not empty, takes the file's place. Without a value the
# key is absent.
key="$1"
name="$2"
plist="$TARGET_BUILD_DIR/$INFOPLIST_PATH"
if /usr/libexec/PlistBuddy -c "Print :$key" "$plist" > /dev/null 2>&1; then
    /usr/libexec/PlistBuddy -c "Delete :$key" "$plist" > /dev/null 2>&1 || {
        echo "error: could not remove $key from $plist" >&2
        exit 1
    }
fi
[ "$CONFIGURATION" = "Debug" ] || exit 0
value=$(printenv "$name")
[ -n "$value" ] || value=$(sed -n "s/^[[:space:]]*$name[[:space:]]*[=:]//p" "$SRCROOT/../local.properties" 2>/dev/null | tail -n 1 | tr -d '[:space:]')
[ -n "$value" ] || exit 0
# Why: PlistBuddy's errors quote the command, value included, so they stay out of the build log.
/usr/libexec/PlistBuddy -c "Add :$key string $value" "$plist" > /dev/null 2>&1 || {
    echo "error: could not write $key into $plist" >&2
    exit 1
}
