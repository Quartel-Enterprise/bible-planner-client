#!/usr/bin/env bash
#
# Look at what the change touches. Run by .github/workflows/translations.yml in a checkout of two commits: on a pull
# request, GitHub's merge of it with its base, and the base, its first parent. Each answer tells whether the change
# touches what a group of the workflow's checks reads:
#
#   strings        the Android and shared strings.xml, for check_translations.py
#   ios_strings    the SwiftUI screens' tables, for check_ios_translations.py
#   unused_strings the strings, or the code that reads them, for check_unused_strings.py
#   release_notes  the release notes, and the scripts and workflows that handle them
#   watch_listing  the store listings' text and the watch apps' paragraphs
#   windows_listing the Microsoft Store's text and the script that sends it
#
# Every answer is true on main, where a push cancels the run of the one before, whose change the new run wouldn't look
# at. So is an answer git can't give, with no commit to compare with.
#
set -e

# What runs the checks themselves: a change to it runs all of them, so it is seen working before it merges.
own=(.github/workflows/translations.yml 'scripts/ci/translations-*.sh')

# Takes the options and the paths of `git diff`. --no-renames shows a moved file as removed and added, so one moved out
# of a group's paths counts, and so do the lines of one moved without changes, which -G looks for.
touched() {
  [ "$GITHUB_EVENT_NAME" = push ] || ! git diff --quiet --no-renames HEAD^1 HEAD "$@"
}

answer() {
  local group=$1
  shift
  if touched -- "${own[@]}" "$@"; then
    echo "$group=true"
  else
    echo "$group=false"
  fi
}

{
  answer strings '*/strings.xml' scripts/check_translations.py
  answer ios_strings 'iosApp/*.strings' 'iosApp/*.stringsdict' scripts/check_ios_translations.py
  # Code that stops reading a string leaves it unused without touching any strings.xml. Strings rather than
  # BundledStrings: a file can import it under another name, which check_unused_strings.py wants to have Strings in it.
  if touched -G'Strings|R\.(string|plurals)\.|@string/' -- '*.kt' '*.xml'; then
    echo "unused_strings=true"
  else
    answer unused_strings '*/strings.xml' scripts/check_unused_strings.py
  fi
  answer release_notes release-notes feature/release_notes/src/commonMain/bundledFiles version.xcconfig \
    scripts/check_release_notes.py scripts/release .github/workflows/release.yml .github/workflows/site-release-notes.yml
  answer watch_listing fastlane 'scripts/store-screenshots/watch-listing*'
  answer windows_listing windows/store-listing 'scripts/release/microsoft-store*'
} | tee -a "$GITHUB_OUTPUT"
