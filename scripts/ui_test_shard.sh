#!/bin/bash

# Runs one shard of the device tests, with any Gradle arguments after the shard:
#   ./scripts/ui_test_shard.sh connected 0 1 --continue --max-workers=1
# The ui-tests workflow runs every shard on its own emulator. Shard 0 holds :androidApp's end-to-end
# flows, which drive the native root from launch (src/androidTest). A module with a
# src/androidDeviceTest directory joins the other shards round-robin, so a new one needs no workflow
# edit; none has one today, since the shared screens' Compose UI tests left with the shared Compose UI.
# With a single shard, everything runs in it.
#
#   assemble   builds the test APKs of the shard, so it can run before the emulator exists
#   connected  runs the shard's tests on the connected device
#
# The script hands Gradle the tasks itself rather than printing them: a shard with no task is an
# error, and a command substitution around a printed list would hide it from ./gradlew, which then
# runs `help` and passes without a test. Add -m to see the tasks without running them.
#
# The task names end in AndroidDeviceTest and AndroidTest on purpose: build-logic raises the minSdk only in
# a build that asks for such a task (see ComposeUiTests.kt and :androidApp's build.gradle.kts).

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

# The search runs in a subshell at the project root, so the paths are relative and the folders
# above the checkout stay out of the filters. A fixed locale, so a shard holds the same modules on
# the runner and on a developer's machine.
PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ALL_MODULE_DIRS=$(cd "$PROJECT_ROOT" && find . -type d -path '*/src/androidDeviceTest' -not -path '*/build/*' \
    -not -path './.claude/*' \
    | sed -E 's#^\./##; s#/src/androidDeviceTest$##' \
    | LC_ALL=C sort)

# Shard 0 is left to :androidApp's end-to-end flows, added below, and the modules are dealt over the
# other shards.
MODULE_DIRS=$(awk -v shard="$SHARD_INDEX" -v count="$SHARD_COUNT" '
    NF == 0 { next }
    count == 1 { print; next }
    { dealt++; if (shard > 0 && (dealt - 1) % (count - 1) == shard - 1) print }
' <<< "$ALL_MODULE_DIRS")

TASKS=""
for MODULE_DIR in $MODULE_DIRS; do
    MODULE=":${MODULE_DIR//\//:}"
    case "$MODE" in
        assemble) TASKS="$TASKS $MODULE:assembleAndroidDeviceTest" ;;
        connected) TASKS="$TASKS $MODULE:connectedAndroidDeviceTest" ;;
    esac
done

# :androidApp is an application module: its device tests are its androidTest source set, not an
# androidDeviceTest one, so the search above never finds it.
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
