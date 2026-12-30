#!/bin/bash

# Makes a local debug build talk to the edge functions that require App Check (docs/getting-started.md): the Mac, iOS and
# Apple Watch Debug builds, the Android debug build, the web dev server (`npm run dev`), the Windows app's development
# build and the agent CLI.
#
#   1. Puts an APP_CHECK_DEBUG_TOKEN in local.properties, a new UUID when there is none yet.
#   2. Downloads the gitignored Firebase config files a fresh checkout lacks (the Mac's, the iPhone's and the watch's
#      GoogleService-Info.plist, Android's google-services.json); without its own, the Mac app runs with Firebase off,
#      so with no App Check token, and every episode fails to load.
#   3. Puts APP_CHECK_WINDOWS_APP_ID and APP_CHECK_WINDOWS_API_KEY in local.properties when they are missing: what the
#      Windows app's development build and the agent CLI trade the token with, having no App Check SDK.
#   4. Registers that token as an App Check debug token with each Firebase app (Android, iOS and the Mac, the Apple
#      Watch, web, Windows), skipping the apps that already have it. No secret is ever printed nor put on a command line.
#
# Usage: scripts/setup-local-app-check.sh [--dry-run]
#   --dry-run  says what it would do and changes nothing
#
# Needs the Firebase CLI signed in (`firebase login`) for step 2 and gcloud signed in (`gcloud auth login`) with an
# account that can manage the project's App Check and read its API keys for steps 3 and 4. A step that fails doesn't stop the others; the script
# then exits non-zero. Run it again whenever a step fails: each one is idempotent.
# Release builds never read the token, so production is untouched.

set -euo pipefail

dry_run=false
for argument in "$@"; do
  case "$argument" in
    --dry-run) dry_run=true ;;
    *)
      echo "Unknown option: $argument" >&2
      exit 2
      ;;
  esac
done

root="$(cd "$(dirname "$0")/.." && pwd)"
project="bible-planner-98ad6"
local_properties="$root/local.properties"

read_property() {
  [ -f "$local_properties" ] || return 0
  sed -n "s/^[[:space:]]*$1[[:space:]]*[=:]//p" "$local_properties" | tail -n 1 | tr -d '[:space:]'
}

# Why: an empty line of the key is filled in place rather than shadowed by a second one; the file is rewritten in the
# shell, so a secret never reaches another process's command line.
write_property() {
  local key="$1" value="$2"
  if grep -qE "^[[:space:]]*$key[[:space:]]*[=:]" "$local_properties" 2>/dev/null; then
    local filled
    filled="$(mktemp)"
    chmod 600 "$filled"
    while IFS= read -r line || [ -n "$line" ]; do
      if [[ "$line" =~ ^[[:space:]]*$key[[:space:]]*[=:] ]]; then
        printf '%s=%s\n' "$key" "$value"
      else
        printf '%s\n' "$line"
      fi
    done < "$local_properties" > "$filled"
    cat "$filled" > "$local_properties"
    rm -f "$filled"
    echo "Filled the empty $key of local.properties"
  else
    printf '\n%s=%s\n' "$key" "$value" >> "$local_properties"
    echo "Added $key to local.properties"
  fi
}

# 1. The token.
token="$(read_property APP_CHECK_DEBUG_TOKEN)"
if [ -z "$token" ]; then
  token="$(uuidgen | tr 'A-Z' 'a-z')"
  if $dry_run; then
    echo "Would add a new APP_CHECK_DEBUG_TOKEN to local.properties"
  else
    write_property APP_CHECK_DEBUG_TOKEN "$token"
  fi
else
  echo "local.properties already has an APP_CHECK_DEBUG_TOKEN"
fi

# Why: the API never returns a registered token's value, so the display name carries a short hash of it to tell
# whether this token is already registered with an app.
token_hash="$(printf '%s' "$token" | shasum -a 256 | cut -c1-12)"
display_name="local-$token_hash"

failures=0

# 2. The Firebase config files, first: they need only the Firebase CLI, so a registration problem below doesn't keep
# the Mac's GoogleService-Info.plist away.
download_config() {
  local platform="$1" app_id="$2" destination="$3"
  # Why: a file of another Firebase app (the Mac's own one, before the Mac took the iOS app's bundle id) is replaced.
  if [ -f "$root/$destination" ] && grep -qF "$app_id" "$root/$destination"; then
    echo "$destination already exists"
    return
  fi
  if $dry_run; then
    echo "Would download $destination"
    return
  fi
  # Why: the CLI won't overwrite a file without asking, and a failed download must leave the one there in place.
  local download="$root/$destination.download"
  rm -f "$download"
  if firebase apps:sdkconfig "$platform" "$app_id" --project "$project" --out "$download" > /dev/null 2>&1 \
    && mv -f "$download" "$root/$destination"; then
    echo "Downloaded $destination"
  else
    rm -f "$download"
    echo "Couldn't download $destination (is the Firebase CLI signed in? firebase login)" >&2
    failures=$((failures + 1))
  fi
}
# Why: the Mac app shares the iOS app's bundle id (universal purchase), so it uses the iOS app's Firebase app too.
download_config IOS "1:169733566422:ios:2caa2a8ff08449104a7e77" "iosApp/macosApp/GoogleService-Info.plist"
download_config IOS "1:169733566422:ios:2caa2a8ff08449104a7e77" "iosApp/iosApp/GoogleService-Info.plist"
download_config IOS "1:169733566422:ios:b0502f8087bdc14d4a7e77" "iosApp/watchApp/GoogleService-Info.plist"
download_config ANDROID "1:169733566422:android:27f89679d2191aec4a7e77" "androidApp/google-services.json"

# 3. What the builds with no App Check SDK trade the token with themselves: the Windows app's development build and the
# agent CLI, both as the "Bible Planner Windows" Firebase app, with an API key that may only call the App Check API.
windows_app_id="1:169733566422:web:0f2c470d6617d4574a7e77"
windows_key_name="Bible Planner Windows"
if [ -n "$(read_property APP_CHECK_WINDOWS_APP_ID)" ]; then
  echo "local.properties already has an APP_CHECK_WINDOWS_APP_ID"
elif $dry_run; then
  echo "Would add APP_CHECK_WINDOWS_APP_ID to local.properties"
else
  write_property APP_CHECK_WINDOWS_APP_ID "$windows_app_id"
fi
if [ -n "$(read_property APP_CHECK_WINDOWS_API_KEY)" ]; then
  echo "local.properties already has an APP_CHECK_WINDOWS_API_KEY"
elif $dry_run; then
  echo "Would add APP_CHECK_WINDOWS_API_KEY to local.properties"
else
  # Why: read into a variable and written by the shell, so the key is neither printed nor on a command line.
  key_resource="$(gcloud services api-keys list --project "$project" --filter "displayName=\"$windows_key_name\"" \
    --format 'value(name)' 2>/dev/null | head -n 1 || true)"
  api_key=""
  [ -z "$key_resource" ] || api_key="$(gcloud services api-keys get-key-string "$key_resource" \
    --format 'value(keyString)' 2>/dev/null || true)"
  if [ -n "$api_key" ]; then
    write_property APP_CHECK_WINDOWS_API_KEY "$api_key"
  else
    echo "Couldn't read the \"$windows_key_name\" API key (is gcloud signed in? gcloud auth login)" >&2
    failures=$((failures + 1))
  fi
fi

# 4. Register the token with each Firebase app.
apps=(
  "Android:1:169733566422:android:27f89679d2191aec4a7e77"
  "iOS:1:169733566422:ios:2caa2a8ff08449104a7e77"
  "Apple Watch:1:169733566422:ios:b0502f8087bdc14d4a7e77"
  "Web:1:169733566422:web:3542938d5ec11a004a7e77"
  "Windows and the agent CLI:$windows_app_id"
)
api="https://firebaseappcheck.googleapis.com/v1/projects/$project/apps"

# Why: the access token and the debug token go to curl in a config file only this user can read, never on its command
# line, where any process listing processes would see them.
curl_config="$(mktemp)"
trap 'rm -f "$curl_config"' EXIT
chmod 600 "$curl_config"

call_api() {
  local method="$1" url="$2" body="${3:-}"
  {
    printf 'header = "Authorization: Bearer %s"\n' "$access_token"
    printf 'header = "x-goog-user-project: %s"\n' "$project"
    printf 'header = "Content-Type: application/json"\n'
    [ -z "$body" ] || printf 'data = "%s"\n' "$(printf '%s' "$body" | sed 's/["\\]/\\&/g')"
  } > "$curl_config"
  # Why: under set -e a failed curl would end the script; it becomes an "error" the caller reports and moves past.
  curl -sS -X "$method" -K "$curl_config" "$url" 2>&1 || printf '"error": curl exited with status %s' "$?"
}

if ! access_token="$(gcloud auth print-access-token 2>/dev/null)"; then
  echo "gcloud isn't signed in (gcloud auth login): the token isn't registered with Firebase App Check" >&2
  failures=$((failures + 1))
  apps=()
fi
for entry in ${apps[@]+"${apps[@]}"}; do
  label="${entry%%:*}"
  app_id="${entry#*:}"
  listing="$(call_api GET "$api/$app_id/debugTokens")"
  if printf '%s' "$listing" | grep -q '"error"'; then
    echo "$label: couldn't list its debug tokens: $(printf '%s' "$listing" | tr -d '\n' | cut -c1-300)" >&2
    failures=$((failures + 1))
    continue
  fi
  if printf '%s' "$listing" | grep -q "\"displayName\": \"$display_name\""; then
    echo "$label: token already registered"
    continue
  fi
  if $dry_run; then
    echo "$label: would register the token as $display_name"
    continue
  fi
  # Why: a token registered by hand under another name isn't recognised above; registering it again only adds a
  # second entry for the same value, which Firebase accepts.
  response="$(call_api POST "$api/$app_id/debugTokens" "{\"displayName\": \"$display_name\", \"token\": \"$token\"}")"
  if printf '%s' "$response" | grep -q '"error"'; then
    echo "$label: couldn't register the token: $(printf '%s' "$response" | tr -d '\n' | cut -c1-300)" >&2
    failures=$((failures + 1))
    continue
  fi
  echo "$label: registered the token as $display_name"
done

if [ "$failures" -gt 0 ]; then
  echo "$failures step(s) failed; fix what is reported above and run the script again." >&2
  exit 1
fi
echo "Done. Rebuild the apps and restart npm run dev so they pick up the token."
