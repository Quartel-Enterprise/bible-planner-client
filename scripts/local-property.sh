#!/usr/bin/env bash
# Sourced by the scripts that read a key of local.properties, so they all agree on what its value is.

# Prints the value of a key of a properties file, or nothing without the file or the key.
# As java.util.Properties reads it: spaces around the key, `=` or `:`, the last of two lines, and the
# backslash a Properties writer puts before `:` and `=` (an app id is "1\:123\:web\:abc" there) undone.
read_local_property() {
  local file="$1" key="$2"
  [ -f "$file" ] || return 0
  sed -n "s/^[[:space:]]*$key[[:space:]]*[=:]//p" "$file" | tail -n 1 | tr -d '[:space:]' | sed 's/\\\(.\)/\1/g'
}
