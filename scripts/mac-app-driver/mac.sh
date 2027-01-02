#!/bin/bash
# Drives isolated copies of the Debug Mac app without computer use (docs/mac-app-driver.md). One copy per account,
# each with its own app bundle, its own home folder and preferences (so the user's real app, data and account are
# never touched) and its own in-process driver (driver.m), so the copies run side by side and never take the mouse,
# the keyboard or the focus. What it makes goes to iosApp/build/mac-app-driver, which git ignores, and the copies'
# preferences to ~/Library/Preferences under names of their own, which `clean` deletes.
#
#   mac.sh prepare                    copies the Debug build out of DerivedData and signs the three copies
#   mac.sh launch <account> [args]    account: out | free | pro. APP_LANGUAGE=en|pt-BR|es picks the language,
#                                     which the copy then keeps for its later launches
#   mac.sh quit <account>             quits that copy alone
#   mac.sh pid <account>
#   mac.sh do <account> <command...>  runs one driver command inside the app and prints what it says
#   mac.sh shot <account> <name> [window]   saves shots/<account>/<name>.png (1 px = 1 point) and prints its path
#   mac.sh reset <account>            quits the copy and deletes its home folder and its preferences: back to a
#                                     first launch, signed out until free and pro sign in again
#   mac.sh clean                      quits the copies and deletes them, their folders and their preferences
#
# Driver commands (window 0 = the frontmost sheet, or the main window when no sheet is open):
#   wins | tree <win> [filter] | press <#n> | showmenu <#n> | focus <#n> | setvalue <#n> <text>
#   click|doubleclick|rightclick <win> <x> <y> | hover <win> <x> <y> | drag <win> <x1> <y1> <x2> <y2>
#   scroll <win> <x> <y> <dx> <dy>   (dy negative scrolls the content up, i.e. shows what is below)
#   key <win> <name|char> [cmd shift alt ctrl] | postkey (the same, through the event queue) | type <win> <text>
#   responder <win> | escape <win> | resize <win> <w> <h> | minsize <win> | togglesidebar
#   appearance light|dark|system | menu | domenu <Title > Item> | closewindow <win> | open <url>
#   popup (the items of a menu that is open, e.g. after a press on a menu button) | pick <Item> | closepopup
#   audio (each player's rate, muted, position) | defaults (the copy's own preferences' keys)
#   notifications [granted|denied|ask] (the planned and the shown ones) | notify <id> [open|<action id>]
#   reopen (as a click on the Dock icon) | terminate (as Quit)
# An open menu doesn't hang the driver, but close it (pick or closepopup) before anything else.
#
# Run `prepare` after every build, with the copies quit. Each checkout has its own copies and preferences, so a
# worktree's never share a sign-in or a setting with another checkout's. Environment: BUILT is the app to copy
# (default: this checkout's Debug build), IDENTITY the certificate to sign with (default: the one that signed BUILT).
set -euo pipefail

ROOT=$(cd "$(dirname "$0")/../.." && pwd)
SOURCES=$ROOT/scripts/mac-app-driver
WORK=$ROOT/iosApp/build/mac-app-driver
BUILT=${BUILT:-$ROOT/iosApp/build/DerivedData/Build/Products/Debug/BiblePlanner.app}
DRIVER=$WORK/driver.dylib
ENTITLEMENTS=$WORK/dev.entitlements
# What names this checkout's copies in the preferences' names (see the driver's isolateDefaults).
CHECKOUT=$(printf '%s' "$WORK" | shasum | cut -c1-6)

app() { echo "$WORK/apps/$1/BiblePlanner.app"; }
# pgrep reads a regular expression: the path's own characters are escaped, or a "+" in a folder's name matches nothing.
pid_of() {
  local executable
  executable=$(printf '%s' "$(app "$1")/Contents/MacOS/BiblePlanner" | sed 's/[][\\.^$*+?(){}|]/\\&/g')
  pgrep -f "^$executable" | head -1 || true
}
check_account() {
  case "${1:-}" in out | free | pro) ;; *) echo "account must be out, free or pro" >&2; exit 2 ;; esac
}
# The copy's preferences are in the real home, under names that end with the copy's suffix (see the driver).
forget_preferences() {
  local file
  for file in "$HOME"/Library/Preferences/*.driver-"$1"-"$CHECKOUT".plist; do
    [ -e "$file" ] || continue
    defaults delete "$(basename "$file" .plist)" 2> /dev/null || true
    rm -f "$file"
  done
}
# Quits the copy and waits for it to be gone, so nothing writes to what is deleted next and nothing finds it dying.
stop() {
  local process
  process=$(pid_of "$1")
  [ -n "$process" ] || return 0
  kill "$process" 2> /dev/null || true
  for _ in $(seq 1 50); do
    kill -0 "$process" 2> /dev/null || return 0
    sleep 0.1
  done
  kill -9 "$process" 2> /dev/null || true
}
usage() { awk 'NR > 1 { if (!/^#/) exit; sub(/^# ?/, ""); print }' "$0"; }

# The copies are signed as Xcode signed the build: the certificate and the team are read from the build's own
# signature, which the project's signing settings produced, so neither is written here. Prints the certificate's
# SHA-1, or "-" (ad hoc) for a build with no certificate.
build_identity() {
  local certificates=$WORK/certificates
  rm -rf "$certificates"
  mkdir -p "$certificates"
  # The chain of the signature, one file each: 0 is the certificate that signed.
  codesign --display --extract-certificates="$certificates/certificate" "$BUILT" 2> /dev/null || true
  if [ -s "$certificates/certificate0" ]; then
    shasum -a 1 "$certificates/certificate0" | cut -d ' ' -f 1 | tr '[:lower:]' '[:upper:]'
  else
    echo "-"
  fi
  rm -rf "$certificates"
}

# Signed for development with the build's own profile and no sandbox: App Check needs the keychain group (episodes),
# and the driver needs a process that loads an inserted library and reads its own folder. So of the build's
# entitlements only the three that name the app and its team are kept. Returns 1 for a build that has none.
write_entitlements() {
  local built=$WORK/built.entitlements identifier team
  rm -f "$ENTITLEMENTS"
  codesign --display --entitlements - --xml "$BUILT" 2> /dev/null > "$built" || true
  identifier=$(/usr/libexec/PlistBuddy -c "Print :com.apple.application-identifier" "$built" 2> /dev/null || true)
  team=$(/usr/libexec/PlistBuddy -c "Print :com.apple.developer.team-identifier" "$built" 2> /dev/null || true)
  rm -f "$built"
  [ -n "$identifier" ] && [ -n "$team" ] || return 1
  cat > "$ENTITLEMENTS" << EOF
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
<plist version="1.0"><dict>
<key>com.apple.application-identifier</key><string>$identifier</string>
<key>com.apple.developer.team-identifier</key><string>$team</string>
<key>keychain-access-groups</key><array><string>$identifier</string></array>
</dict></plist>
EOF
}

run_driver() {
  local account=$1; shift
  local dir=$WORK/ctl/$account
  [ -n "$(pid_of "$account")" ] || { echo "the $account copy is not running" >&2; return 1; }
  rm -f "$dir/out"
  printf '%s\n' "$*" > "$dir/cmd.tmp"
  mv "$dir/cmd.tmp" "$dir/cmd"
  # The driver renames the command while it runs it, so it is done once neither file is left. In this order: a
  # command that was not there on the first look had already been renamed.
  local waited=0
  while [ -e "$dir/cmd" ] || [ -e "$dir/cmd.running" ]; do
    sleep 0.1
    waited=$((waited + 1))
    if [ "$waited" -gt 200 ]; then echo "the driver did not answer in 20 s (is the app hung?)" >&2; return 1; fi
  done
  [ -e "$dir/out" ] && cat "$dir/out"
  return 0
}

case "${1:-}" in
  prepare)
    [ -d "$BUILT" ] || {
      echo "no Debug build at $BUILT: build the macosApp scheme first (docs/mac-app-driver.md)" >&2
      exit 1
    }
    for account in out free pro; do
      [ -z "$(pid_of "$account")" ] || { echo "quit the $account copy first" >&2; exit 1; }
    done
    mkdir -p "$WORK"
    clang -fobjc-arc -dynamiclib -framework AppKit -framework AVFoundation -framework CoreMedia \
      -framework UserNotifications -o "$DRIVER" "$SOURCES/driver.m" "$SOURCES/notifications.m"
    identity=${IDENTITY:-$(build_identity)}
    signing=("--sign" "$identity")
    if [ "$identity" = "-" ]; then
      echo "the copies are signed ad hoc (the build has no development signature, or IDENTITY asked for it):" >&2
      echo "App Check refuses them, so the episodes don't open (docs/getting-started.md says how the Mac app signs)" >&2
    elif write_entitlements; then
      signing+=("--entitlements" "$ENTITLEMENTS")
    else
      echo "the build's signature names no application and team to keep, so nothing to sign the copies for" >&2
      exit 1
    fi
    for account in out free pro; do
      rm -rf "$WORK/apps/$account"
      mkdir -p "$WORK/apps/$account" "$WORK/homes/$account" "$WORK/ctl/$account" "$WORK/shots/$account"
      cp -R "$BUILT" "$WORK/apps/$account/"
      target=$(app "$account")
      # Inside out: a bundle's signature seals what it holds, so the nested code is signed first.
      if ! log=$(find "$target/Contents" -depth \( -name "*.dylib" -o -name "*.framework" -o -name "*.bundle" -o -name "*.appex" \) -print0 |
        xargs -0 -n1 codesign --force --sign "$identity" 2>&1) || ! log=$(codesign --force "${signing[@]}" "$target" 2>&1); then
        echo "$log" >&2
        echo "the $account copy could not be signed again" >&2
        rm -rf "$WORK/apps/$account"
        exit 1
      fi
      # A copy that kept the build's signature would open sandboxed, in the installed app's own container, and
      # with a hardened runtime that ignores the driver: nothing is launched from a copy like that.
      signature=$(codesign --display --verbose --entitlements - "$target" 2>&1)
      case "$signature" in
        *com.apple.security.app-sandbox* | *"(runtime)"*)
          echo "the $account copy still has the build's sandbox or hardened runtime" >&2
          rm -rf "$WORK/apps/$account"
          exit 1
          ;;
      esac
    done
    echo "prepared from $BUILT ($(stat -f %Sm "$BUILT/Contents/MacOS/BiblePlanner.debug.dylib" 2> /dev/null || stat -f %Sm "$BUILT/Contents/MacOS/BiblePlanner"))"
    ;;
  launch)
    check_account "${2:-}"; account=$2; shift 2
    [ -d "$(app "$account")" ] && [ -e "$DRIVER" ] || { echo "run prepare first" >&2; exit 1; }
    if [ -n "$(pid_of "$account")" ]; then
      echo "already running: $(pid_of "$account")"
      if [ $# -gt 0 ] || [ -n "${APP_LANGUAGE:-}" ]; then
        echo "its arguments and APP_LANGUAGE were not applied: quit it first" >&2
        exit 1
      fi
      exit 0
    fi
    arguments=("$@")
    test_account=()
    case "$account" in free | pro) test_account=(--env "DRIVER_TEST_ACCOUNT=$account") ;; esac
    if [ -n "${APP_LANGUAGE:-}" ]; then arguments+=(-AppleLanguages "($APP_LANGUAGE)"); fi
    rm -f "$WORK/ctl/$account/cmd" "$WORK/ctl/$account/cmd.running" "$WORK/ctl/$account/out"
    open -g -n --env "DYLD_INSERT_LIBRARIES=$DRIVER" --env "DRIVER_DIR=$WORK/ctl/$account" \
      --env "CFFIXED_USER_HOME=$WORK/homes/$account" --env "DRIVER_DEFAULTS_SUFFIX=.driver-$account-$CHECKOUT" \
      "${test_account[@]+"${test_account[@]}"}" "$(app "$account")" --args "${arguments[@]+"${arguments[@]}"}"
    for _ in $(seq 1 60); do
      sleep 0.5
      if [ -n "$(pid_of "$account")" ] && run_driver "$account" wins 2> /dev/null | grep -q window; then break; fi
    done
    echo "pid $(pid_of "$account")"
    # Makes SwiftUI build its accessibility tree, which `tree` reads: without it only AppKit's own views show.
    run_driver "$account" axenable enhanced > /dev/null
    run_driver "$account" wins
    ;;
  quit)
    check_account "${2:-}"
    process=$(pid_of "$2")
    # Gone before this returns, so a launch or a prepare right after doesn't find it still dying.
    if [ -n "$process" ]; then stop "$2"; echo "quit $process"; else echo "not running"; fi
    ;;
  reset)
    check_account "${2:-}"
    stop "$2"
    rm -rf "$WORK/homes/$2"
    forget_preferences "$2"
    mkdir -p "$WORK/homes/$2"
    echo "the $2 copy starts from a first launch again"
    ;;
  clean)
    for account in out free pro; do
      stop "$account"
      forget_preferences "$account"
    done
    rm -rf "$WORK"
    echo "the copies, their folders and their preferences are gone"
    ;;
  pid)
    check_account "${2:-}"; pid_of "$2"
    ;;
  do)
    check_account "${2:-}"; account=$2; shift 2
    run_driver "$account" "$@"
    ;;
  shot)
    check_account "${2:-}"; account=$2; name=${3:?name}; window=${4:-0}
    mkdir -p "$(dirname "$WORK/shots/$account/$name.png")"
    run_driver "$account" shot "$window" "$WORK/shots/$account/$name.png"
    ;;
  *)
    usage
    ;;
esac
