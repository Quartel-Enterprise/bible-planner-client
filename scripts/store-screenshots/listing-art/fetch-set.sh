#!/bin/bash

# Puts a set local-set.mjs sent back where it was staged, fastlane/screenshots and fastlane/screenshots_mac, for the
# app-store-screenshots workflow. SET_TAG is the set's draft release; IOS and MAC (true|false) say which versions to
# fetch. Needs GH_TOKEN and GH_REPO.

set -euo pipefail

ROOT="$(CDPATH='' cd -- "$(dirname -- "${BASH_SOURCE[0]}")/../../.." > /dev/null && pwd)"
FETCHED="$(mktemp -d)"
trap 'rm -rf "$FETCHED"' EXIT

fail() {
    echo "::error::$1"
    exit 1
}

fetch() {
    local archive="$1" folder="$2"
    gh release download "$SET_TAG" --dir "$FETCHED" --pattern "$archive" || fail "The set has no $archive: it was sent without that version"
    (cd "$FETCHED" && grep -F "  $archive" SHA256SUMS | shasum -a 256 --check) || fail "$archive isn't the one that was sent"
    # Only images in a locale's folder are written, which is all local-set.mjs packs: no link, and no path out of it.
    # Listed first and searched after: a grep -q that stops early would fail the tar feeding it, and pass for a clean list.
    local entries paths
    entries="$(tar -tvf "$FETCHED/$archive")"
    paths="$(tar -tf "$FETCHED/$archive")"
    if grep -qv '^-' <<< "$entries" || grep -qvE '^[A-Za-z-]+/[A-Za-z0-9_]+\.png$' <<< "$paths"; then
        fail "$archive holds something that isn't <locale>/<image>.png"
    fi
    rm -rf "${ROOT:?}/$folder"
    mkdir -p "$ROOT/$folder"
    tar -xf "$FETCHED/$archive" -C "$ROOT/$folder"
}

# Only a draft is a set: a published release of that tag is something else.
draft="$(gh release view "$SET_TAG" --json isDraft --jq .isDraft)" || fail "No set at $SET_TAG: send it with local-set.mjs first"
[ "$draft" = true ] || fail "$SET_TAG is a published release, not a set"
gh release download "$SET_TAG" --dir "$FETCHED" --pattern SHA256SUMS
if [ "$IOS" = true ]; then fetch ios.tar fastlane/screenshots; fi
if [ "$MAC" = true ]; then fetch mac.tar fastlane/screenshots_mac; fi
