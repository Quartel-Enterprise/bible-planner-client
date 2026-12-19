# What generate.sh and thumbnail.sh share. Sourced by both, with HERE, ROOT and PUBLIC set.

copy_icon() {
  cp "$ROOT/iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/bible_planner_logo.png" "$PUBLIC/icon.png"
}

# Leaves the shell in remotion/, with its packages installed.
enter_remotion() {
  cd "$HERE/remotion"
  # A Remotion bump changes the lock: npm's own copy of it is then older, and the packages are installed again.
  [[ node_modules/.package-lock.json -nt package-lock.json ]] || npm ci --no-audit --no-fund
}
