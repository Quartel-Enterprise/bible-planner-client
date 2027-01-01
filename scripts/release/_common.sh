#!/usr/bin/env bash
#
# Shared helpers for the release scripts in this directory.
# Sourced — not executed directly.

REPO="Quartel-Enterprise/bible-planner-client"
WORKFLOW="release.yml"

# Whether a release picks the Mac app (the workflow's `macos` input) unless asked otherwise. Matches the
# workflow's default: off until the record's macOS platform and its signing are set up
# (docs/release-process.md, "Mac App Store").
# shellcheck disable=SC2034 # Why: read by the scripts that source this file.
MACOS_DEFAULT="false"

# The same for the Wear OS app (the workflow's `wear` input), which only goes out with Android.
# shellcheck disable=SC2034 # Why: read by the scripts that source this file.
WEAR_DEFAULT="true"

# The same for the Windows app (the workflow's `windows` input), which only goes out in a stable release of both phone apps.
# shellcheck disable=SC2034 # Why: read by the scripts that source this file.
WINDOWS_DEFAULT="true"

# Dispatches the release workflow with the given inputs, then waits for the
# new run to appear and prints its URL.
#
# Args: version android ios macos track complete_android_release submit_for_review prerelease [screenshots] [wear] [windows]
dispatch_release() {
  local version="$1"
  local android="$2"
  local ios="$3"
  local macos="$4"
  local track="$5"
  local complete_android="$6"
  local submit="$7"
  local prerelease="$8"
  local screenshots="${9:-false}"
  local wear="${10:-$WEAR_DEFAULT}"
  local windows="${11:-$WINDOWS_DEFAULT}"

  local before
  before="$(gh run list --workflow="$WORKFLOW" --repo "$REPO" --limit 1 --json databaseId --jq '.[0].databaseId // 0')"

  gh workflow run "$WORKFLOW" --repo "$REPO" \
    -f version="$version" \
    -f android="$android" \
    -f wear="$wear" \
    -f ios="$ios" \
    -f macos="$macos" \
    -f windows="$windows" \
    -f track="$track" \
    -f complete_android_release="$complete_android" \
    -f submit_for_review="$submit" \
    -f prerelease="$prerelease" \
    -f screenshots="$screenshots"

  echo
  echo "Workflow dispatched. Locating the run..."

  local url=""
  local id
  for _ in $(seq 1 20); do
    sleep 3
    id="$(gh run list --workflow="$WORKFLOW" --repo "$REPO" --limit 1 --json databaseId --jq '.[0].databaseId // empty')"
    if [ -n "$id" ] && [ "$id" != "$before" ]; then
      url="$(gh run list --workflow="$WORKFLOW" --repo "$REPO" --limit 1 --json url --jq '.[0].url')"
      break
    fi
  done

  echo
  if [ -n "$url" ]; then
    echo "Run: $url"
  else
    echo "Dispatched. See: https://github.com/$REPO/actions/workflows/$WORKFLOW"
  fi
}
