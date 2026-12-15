#!/bin/bash

# Runs :androidApp's end-to-end flows, which drive the native root from launch (src/androidTest), with
# any Gradle arguments after the mode:
#   ./scripts/ui_test_shard.sh connected --continue --max-workers=1
#
#   assemble   builds the app and its test APK, so it can run before the emulator exists
#   connected  runs the flows on the connected device
#
# The task names end in AndroidTest on purpose: :androidApp raises the minSdk only in a build that asks
# for such a task (see its build.gradle.kts).

set -euo pipefail

usage() {
    echo "Usage: $0 <assemble|connected> [gradle arguments]" >&2
    exit 1
}

[ "$#" -ge 1 ] || usage
case "$1" in
    assemble) TASK=":androidApp:assembleDebugAndroidTest" ;;
    connected) TASK=":androidApp:connectedDebugAndroidTest" ;;
    *) usage ;;
esac
shift

PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

# -p builds this checkout whatever the caller's directory. Gradle then reads a relative path among
# the arguments from the project root, as it would after a cd there.
exec "$PROJECT_ROOT/gradlew" -p "$PROJECT_ROOT" "$TASK" "$@"
