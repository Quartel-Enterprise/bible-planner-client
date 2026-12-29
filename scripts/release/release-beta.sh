#!/usr/bin/env bash
#
# Trigger the Bible Planner release workflow for a pre-release (beta)
# on Android and iOS, on macOS when MACOS_DEFAULT (_common.sh) says so and on Wear OS when
# WEAR_DEFAULT (_common.sh) says so — no prompts, no menu.
#
# Version is taken from the release notes' fragments and named X.Y.Z-beta-N (the beta
# number is computed from the existing beta tags). Android rolls out to the
# Play internal track, and the watch to its own, iOS (and macOS) goes to TestFlight without App Store review,
# and the GitHub release is marked as a pre-release.
#
# Requires the GitHub CLI (gh), installed and authenticated:
#   https://cli.github.com
#
# Usage: ./scripts/release/release-beta.sh
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=./_common.sh
source "$SCRIPT_DIR/_common.sh"

platforms="android internal + ios testflight"
[ "$WEAR_DEFAULT" = "true" ] && platforms="$platforms + wear internal"
[ "$MACOS_DEFAULT" = "true" ] && platforms="$platforms + macos testflight"
echo "Bible Planner — pre-release beta ($platforms)"
echo "===================================================================="

dispatch_release "" "true" "true" "$MACOS_DEFAULT" "internal" "true" "false" "true"
