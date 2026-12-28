#!/bin/bash

# Writes the local.properties the Microsoft Store's package is built with, from a full one on stdin
# (scripts/_write_local_properties.sh). windows-package.yml runs it.
#
# Usage: scripts/write_windows_package_properties.sh < full.props

set -euo pipefail

PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
source "$PROJECT_ROOT/scripts/_write_local_properties.sh"

PUBLISHED="The Windows package"

REQUIRED_KEYS=(
  SUPABASE_URL
  SUPABASE_API_KEY
  REVENUECAT_WEB_BILLING_API_KEY
  REVENUECAT_WINDOWS_PURCHASE_LINK
  GA_MEASUREMENT_ID
  GA_MEASUREMENT_API_SECRET
  SENTRY_DSN
)

KEPT_KEYS=(
  "${REQUIRED_KEYS[@]}"
  SUPABASE_GOOGLE_WEB_CLIENT_ID
  PIX_KEY
  BTC_ONCHAIN
  BTC_LIGHTNING
  USDT_ERC20
  USDT_TRC20
)

# The keys CI keeps as secrets of their own, read from the environment.
OVERRIDE_KEYS=(
  REVENUECAT_WEB_BILLING_API_KEY
  REVENUECAT_WINDOWS_PURCHASE_LINK
  GA_MEASUREMENT_ID
  GA_MEASUREMENT_API_SECRET
  SENTRY_DSN
)

write_local_properties "$PROJECT_ROOT/local.properties"
