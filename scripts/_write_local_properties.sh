#!/bin/bash

# Sourced, never run: writes the local.properties a published build is made with from a full one on stdin, which CI
# keeps in the Production environment's LOCAL_PROPERTIES. Whoever has the build can read the keys baked into it, so only
# the ones it needs go in. The caller sets:
#   KEPT_KEYS      the keys to keep
#   REQUIRED_KEYS  the ones it fails without, since the build would be published with a feature that can't work
#   OVERRIDE_KEYS  the ones an environment variable of the same name wins over stdin's; an empty one keeps it
#   PUBLISHED      what is published, for the errors

write_local_properties() {
  local properties_file="$1" pattern key value
  local missing=()
  pattern="^[[:space:]]*($(IFS='|'; echo "${KEPT_KEYS[*]}"))[[:space:]]*[=:]"
  grep -E "$pattern" > "$properties_file" || true
  if [ ! -s "$properties_file" ]; then
    echo "::error::No key of $PUBLISHED found in the properties: it would build without its keys." >&2
    return 1
  fi
  # An odd number of backslashes at the end joins the next line to this one, which would hide that line's key.
  if grep -qE '(^|[^\])(\\\\)*\\$' "$properties_file"; then
    echo "::error::A key's line ends in a backslash, which would swallow the next one." >&2
    return 1
  fi
  for key in "${OVERRIDE_KEYS[@]}"; do
    # Java properties keep a trailing space, so one pasted into a secret would break the key or the link.
    value="${!key:-}"
    value="${value//[[:space:]]/}"
    # The last line of a repeated key wins, so an empty secret is left out instead of blanking stdin's value.
    [ -z "$value" ] || printf '%s=%s\n' "$key" "$value" >> "$properties_file"
  done
  for key in "${REQUIRED_KEYS[@]}"; do
    # The last line of a repeated key is the one the build keeps.
    { grep -E "^[[:space:]]*${key}[[:space:]]*[=:]" "$properties_file" || true; } | tail -n 1 |
      grep -qE "[=:][[:space:]]*[^[:space:]]" || missing+=("$key")
  done
  if [ "${#missing[@]}" -gt 0 ]; then
    echo "::error::$PUBLISHED would be published without: ${missing[*]}" >&2
    return 1
  fi
}
