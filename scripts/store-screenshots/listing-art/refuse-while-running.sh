#!/bin/bash

# Fails while a run of the given workflow is going. The release and the app-store-screenshots workflow write on the same
# App Store versions, and the release submits them: a submitted version takes no screenshots, so a locale whose old ones
# were just deleted would be left without any. Each refuses to start beside the other.
#   ./scripts/store-screenshots/listing-art/refuse-while-running.sh release.yml
# Needs GH_TOKEN, with actions: read, and GH_REPO.

set -euo pipefail

going="$(gh run list --workflow "$1" --limit 20 --json status,url --jq '[.[] | select(.status != "completed") | .url] | join(" ")')"
if [ -n "$going" ]; then
    echo "::error::$1 is running ($going): start this once it is over"
    exit 1
fi
