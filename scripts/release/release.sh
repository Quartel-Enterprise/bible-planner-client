#!/usr/bin/env bash
#
# Trigger the Bible Planner release workflow from the terminal — no GitHub UI.
#
# Shows a menu for each workflow input (defaults match the GitHub UI),
# dispatches the `release` workflow and prints the link to the new run.
#
# Requires the GitHub CLI (gh), installed and authenticated:
#   https://cli.github.com
#
# Usage: ./scripts/release/release.sh
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=./_common.sh
source "$SCRIPT_DIR/_common.sh"

# Prints a prompt to stderr and echoes the typed answer on stdout.
# Works in both bash and zsh (avoids the shell-specific `read -p`).
ask() {
  local answer
  printf '%s' "$1" >&2
  read -r answer
  printf '%s' "$answer"
}

echo "Bible Planner — trigger a release"
echo "================================="
echo

# --- release type ---------------------------------------------------------
echo "Release type:"
echo "  1) production   (default)"
echo "  2) pre-release  (beta — Play internal + TestFlight only)"
case "$(ask 'choose [1]: ')" in
  ""|1) prerelease="false" ;;
  2)    prerelease="true" ;;
  *)    echo "Invalid option." >&2; exit 1 ;;
esac
echo

# --- version --------------------------------------------------------------
echo "Version name (X.Y.Z). Leave blank to take it from the release notes' fragments."
if [ "$prerelease" = "true" ]; then
  echo "The beta number is appended automatically (e.g. 2.4.0-beta-1)."
fi
version="$(ask 'version [auto]: ')"
if [ -n "$version" ] && ! printf '%s' "$version" | grep -qE '^[0-9]+\.[0-9]+\.[0-9]+$'; then
  echo "Error: version must be in X.Y.Z format (e.g. 1.14.0)." >&2
  exit 1
fi
echo

# A pre-release always ships both phone apps (the workflow refuses one without them).
android="true"
ios="true"
if [ "$prerelease" = "true" ]; then
  track="internal"
  submit="false"
else
  # --- platforms ----------------------------------------------------------
  echo "Phone platforms to release:"
  echo "  1) android + ios (default)"
  echo "  2) android"
  echo "  3) ios"
  case "$(ask 'choose [1]: ')" in
    ""|1) ;;
    2)    ios="false" ;;
    3)    android="false" ;;
    *)    echo "Invalid option." >&2; exit 1 ;;
  esac
  echo

  # --- track --------------------------------------------------------------
  echo "Android Play Store track:"
  echo "  1) production  (default)"
  echo "  2) beta"
  echo "  3) alpha"
  echo "  4) internal"
  case "$(ask 'choose [1]: ')" in
    ""|1) track="production" ;;
    2)    track="beta" ;;
    3)    track="alpha" ;;
    4)    track="internal" ;;
    *)    echo "Invalid option." >&2; exit 1 ;;
  esac
  echo
fi

# --- wear -----------------------------------------------------------------
# Only with Android, whose version code the watch's comes from.
wear="false"
if [ "$android" = "true" ]; then
  echo "Release the Wear OS app too? (Its upload fails until the Play Console has the Wear OS form factor)"
  if [ "$WEAR_DEFAULT" = "true" ]; then wear_hint="Y/n"; else wear_hint="y/N"; fi
  case "$(ask "wear? [$wear_hint]: ")" in
    "")       wear="$WEAR_DEFAULT" ;;
    [Nn]*)    ;;
    [Yy]*)    wear="true" ;;
    *)        echo "Invalid option." >&2; exit 1 ;;
  esac
  echo
fi

# --- macos ----------------------------------------------------------------
# Only with both phone apps: only then does finalize commit the build number the Mac build takes. The
# Mac alone, to catch up with a release it failed in, is started by hand (docs/release-process.md).
macos="false"
if [ "$android" = "true" ] && [ "$ios" = "true" ]; then
  if [ "$MACOS_DEFAULT" = "true" ]; then macos_hint="Y/n"; else macos_hint="y/N"; fi
  echo "Release the Mac app too (the Mac App Store, or TestFlight in a pre-release)?"
  case "$(ask "macOS? [$macos_hint]: ")" in
    "")       macos="$MACOS_DEFAULT" ;;
    [Yy]*)    macos="true" ;;
    [Nn]*)    macos="false" ;;
    *)        echo "Invalid option." >&2; exit 1 ;;
  esac
  echo
fi

# --- windows --------------------------------------------------------------
# Only in a stable release of both phone apps, as the workflow has it.
windows="false"
if [ "$android" = "true" ] && [ "$ios" = "true" ] && [ "$prerelease" != "true" ]; then
  if [ "$WINDOWS_DEFAULT" = "true" ]; then windows_hint="Y/n"; else windows_hint="y/N"; fi
  echo "Release the Windows app too (the Microsoft Store)?"
  case "$(ask "windows? [$windows_hint]: ")" in
    "")       windows="$WINDOWS_DEFAULT" ;;
    [Yy]*)    windows="true" ;;
    [Nn]*)    windows="false" ;;
    *)        echo "Invalid option." >&2; exit 1 ;;
  esac
  echo
fi

# --- complete_android_release --------------------------------------------
echo "Roll out the Android release$([ "$wear" = "true" ] && echo " and the Wear OS one")? (No = upload to the track as a draft)"
case "$(ask 'roll out? [Y/n]: ')" in
  ""|[Yy]*) complete_android="true" ;;
  [Nn]*)    complete_android="false" ;;
  *)        echo "Invalid option." >&2; exit 1 ;;
esac
echo

if [ "$prerelease" != "true" ]; then
  # --- submit_for_review --------------------------------------------------
  echo "Submit the iOS and macOS builds for App Store review, and the Windows one for certification? (No = upload to TestFlight only)"
  case "$(ask 'submit? [Y/n]: ')" in
    ""|[Yy]*) submit="true" ;;
    [Nn]*)    submit="false" ;;
    *)        echo "Invalid option." >&2; exit 1 ;;
  esac
  echo
fi

# --- screenshots ----------------------------------------------------------
# Only a completed production rollout of Android refreshes them.
screenshots="false"
if [ "$android" = "true" ] && [ "$track" = "production" ] && [ "$complete_android" = "true" ]; then
  echo "Make the Play listing's screenshots again and upload them? (No = keep the ones it has)"
  case "$(ask 'screenshots? [y/N]: ')" in
    ""|[Nn]*) ;;
    [Yy]*)    screenshots="true" ;;
    *)        echo "Invalid option." >&2; exit 1 ;;
  esac
  echo
fi

# --- summary & confirm ----------------------------------------------------
echo "Review:"
echo "  release type             : $([ "$prerelease" = "true" ] && echo "pre-release (beta)" || echo "production")"
echo "  version                  : ${version:-(from the release notes)}"
echo "  android                  : $android"
echo "  wear                     : $wear"
echo "  ios                      : $ios"
echo "  macos                    : $macos"
echo "  windows                  : $windows"
echo "  track                    : $track"
echo "  complete_android_release : $complete_android"
echo "  submit_for_review        : $submit"
echo "  screenshots              : $screenshots"
echo
case "$(ask 'Trigger this release? [y/N]: ')" in
  [Yy]*) ;;
  *) echo "Cancelled."; exit 0 ;;
esac

dispatch_release "$version" "$android" "$ios" "$macos" "$track" "$complete_android" "$submit" "$prerelease" "$screenshots" "$wear" "$windows"
