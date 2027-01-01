#!/usr/bin/env bash
#
# Trigger the Bible Planner release workflow for a full production release
# on every platform — no prompts, no menu.
#
# Version is taken from the release notes' fragments. Android rolls out to production,
# and iOS is submitted for App Store review; so is macOS when MACOS_DEFAULT (_common.sh) says so.
# The Wear OS app goes to the watch's production track when WEAR_DEFAULT (_common.sh) says so.
# The Windows app goes to the Microsoft Store when WINDOWS_DEFAULT (_common.sh) says so.
#
# Requires the GitHub CLI (gh), installed and authenticated:
#   https://cli.github.com
#
# Usage: ./scripts/release/prod/release-prod-all.sh
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=../_common.sh
source "$SCRIPT_DIR/../_common.sh"

platforms="android + ios"
[ "$WEAR_DEFAULT" = "true" ] && platforms="$platforms + wear"
[ "$MACOS_DEFAULT" = "true" ] && platforms="$platforms + macos"
[ "$WINDOWS_DEFAULT" = "true" ] && platforms="$platforms + windows"
echo "Bible Planner — production release ($platforms)"
echo "=================================================="

dispatch_release "" "true" "true" "$MACOS_DEFAULT" "production" "true" "true" "false"
