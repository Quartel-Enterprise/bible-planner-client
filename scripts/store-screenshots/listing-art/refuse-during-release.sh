#!/bin/bash

# Fails while the release workflow runs: it writes on the same App Store versions and submits them, and a submitted
# version takes no screenshots, so a locale whose old ones were just deleted would be left without any.
# Needs GH_TOKEN and GH_REPO; the app-store-screenshots workflow runs it.

set -euo pipefail

going="$(gh run list --workflow release.yml --limit 20 --json status,url --jq '[.[] | select(.status != "completed") | .url] | join(" ")')"
if [ -n "$going" ]; then
    echo "::error::A release is running ($going): send the screenshots once it is over"
    exit 1
fi
