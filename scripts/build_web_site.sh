#!/bin/bash

# Builds the public website: the React app in web/ over the shared JS library, ready to upload to
# any static host. The output is web/dist: index.html, the hashed bundles in assets/ and the
# files of web/public.
#
# The keys the app reaches (Supabase, RevenueCat, analytics...) come from local.properties, which
# BuildKonfig bakes into the library as plain strings: anyone can read them in the published
# bundle. So the site only builds with keys a browser may see: `--write-properties` writes a
# local.properties from a full one on stdin, keeping only BROWSER_KEYS, and fails when one of REQUIRED_KEYS
# has no value, since the site would be published with a feature that can't work. An environment variable named
# after one of OVERRIDE_KEYS wins over stdin's value, and an empty one keeps it. The web-deploy action runs it
# before building, with the Production environment's LOCAL_PROPERTIES on stdin and the Web Billing pair's
# repository secrets in the environment. Without local.properties the site
# builds with empty keys and can't sign in or sync, which is all web.yml's checks need.
#
# Usage:
#   scripts/build_web_site.sh                                  build web/dist
#   scripts/build_web_site.sh --write-properties < full.props  write the browser-safe local.properties

set -euo pipefail

PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
PROPERTIES_FILE="$PROJECT_ROOT/local.properties"

# The BuildKonfig keys the web reaches and a browser may see: public client keys and links.
BROWSER_KEYS=(
  SUPABASE_URL
  SUPABASE_API_KEY
  SUPABASE_GOOGLE_WEB_CLIENT_ID
  REVENUECAT_WEB_BILLING_API_KEY
  REVENUECAT_WEB_PURCHASE_LINK
  REVENUECAT_WEB_BILLING_SANDBOX_API_KEY
  REVENUECAT_WEB_PURCHASE_LINK_SANDBOX
  PIX_KEY
  BTC_ONCHAIN
  BTC_LIGHTNING
  USDT_ERC20
  USDT_TRC20
)

# The keys a published site can't go without: the backend, and the subscriptions it sells.
REQUIRED_KEYS=(
  SUPABASE_URL
  SUPABASE_API_KEY
  REVENUECAT_WEB_BILLING_API_KEY
  REVENUECAT_WEB_PURCHASE_LINK
)

# The keys CI keeps as secrets of their own, read from the environment.
OVERRIDE_KEYS=(
  REVENUECAT_WEB_BILLING_API_KEY
  REVENUECAT_WEB_PURCHASE_LINK
)

if [ "${1:-}" = "--write-properties" ]; then
  KEPT_KEYS=("${BROWSER_KEYS[@]}")
  PUBLISHED="The site"
  source "$PROJECT_ROOT/scripts/_write_local_properties.sh"
  write_local_properties "$PROPERTIES_FILE"
  exit 0
fi

if [ ! -f "$PROPERTIES_FILE" ] && [ -z "${GITHUB_ACTIONS:-}" ]; then
  echo "⚠️ local.properties not found: the site builds with empty keys and can't reach the backend." >&2
fi

cd "$PROJECT_ROOT/web"

# web/package.json depends on the library's folder (file:), so it has to exist before npm ci. The
# shared script runs the Gradle task that builds it, and needs no node_modules.
echo "::group::Build the shared JS library"
npm run shared
echo "::endgroup::"

echo "::group::Install the dependencies"
npm ci
echo "::endgroup::"

# The typecheck runs as part of the build (tsc -b && vite build).
echo "::group::Typecheck and bundle"
npm run build
echo "::endgroup::"

echo "The site is in $PROJECT_ROOT/web/dist"
