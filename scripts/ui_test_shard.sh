#!/bin/bash

# Runs one shard of the device tests, with any Gradle arguments after the shard:
#   ./scripts/ui_test_shard.sh connected 0 1 --continue --max-workers=1
# Shard 0 holds :androidApp's end-to-end flows, which drive the native root from launch
# (src/androidTest), the only device tests the app has, so the ui-tests workflow runs `0 1` alone; any
# other shard has nothing to run and stops with an error.
#
#   assemble   builds the test APKs of the shard, so it can run before the emulator exists
#   connected  runs the shard's tests on the connected device
#
# The script hands Gradle the tasks itself rather than printing them: a shard with no task is an
# error, and a command substitution around a printed list would hide it from ./gradlew, which then
# runs `help` and passes without a test. Add -m to see the tasks without running them.
#
# The task names end in AndroidTest on purpose: :androidApp raises the minSdk only in a build that asks
# for such a task (see its build.gradle.kts).

set -euo pipefail

usage() {
    echo "Usage: $0 <assemble|connected> <shard-index> <shard-count> [gradle arguments]" >&2
    exit 1
}

[ "$#" -ge 3 ] || usage
case "$1" in assemble | connected) ;; *) usage ;; esac
for NUMBER in "$2" "$3"; do
    case "$NUMBER" in *[!0-9]* | "") usage ;; esac
done
[ "$2" -lt "$3" ] || usage

MODE="$1"
SHARD_INDEX="$2"
SHARD_COUNT="$3"
shift 3

PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
TASKS=""

# :androidApp is an application module: its device tests are its androidTest source set.
APP_DEVICE_TEST_DIR="androidApp/src/androidTest"
if [ "$SHARD_INDEX" -eq 0 ] && [ -d "$PROJECT_ROOT/$APP_DEVICE_TEST_DIR" ]; then
    case "$MODE" in
        assemble) TASKS="$TASKS :androidApp:assembleDebugAndroidTest" ;;
        connected) TASKS="$TASKS :androidApp:connectedDebugAndroidTest" ;;
    esac
fi

if [ -z "$TASKS" ]; then
    echo "Shard $SHARD_INDEX of $SHARD_COUNT has no module to run in mode $MODE" >&2
    exit 1
fi

# -p builds this checkout whatever the caller's directory. Gradle then reads a relative path among
# the arguments from the project root, as it would after a cd there.
# shellcheck disable=SC2086 # the tasks are meant to be split
exec "$PROJECT_ROOT/gradlew" -p "$PROJECT_ROOT" $TASKS "$@"
