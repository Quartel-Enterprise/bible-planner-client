#!/usr/bin/env bash
#
# Look at what the change reaches. Run by the macos-app job of .github/workflows/ios-app.yml on a
# pull request, in a checkout of two commits: GitHub's merge of the pull request with its base, and
# the base, its first parent. It answers two questions from the changed paths, each for a step of
# that job (docs/ci.md, "What a change reaches"):
#
#   kotlin  whether the change reaches what Gradle builds for an Apple target at all. One that
#           changes the Swift apps alone leaves every module as the base built it.
#   tests   whether it reaches the Apple-only tests. The modules they are of sit under core/, with
#           every module they depend on, all the way down, which this script's tests hold.
#
# A diff that fails or lists no file counts as a change to all of it.
#
set -e

kotlin=true
tests=true

# What runs the job itself: a change to it runs every step, so it is seen working before it merges.
own='^\.github/workflows/ios-app\.yml$|^\.github/actions/(gradle|select-xcode)/|^scripts/ci/ios-app-[^/]*\.sh$'
# What the build of every module reads: the convention plugins, the version catalog and the wrapper,
# the root's scripts and properties, and the app version the root script hands to every module.
build='^(build-logic|gradle)/|^[^/]+\.gradle\.kts$|^gradle\.properties$|^gradlew$|^version\.xcconfig$'
# The Kotlin modules, and the script of any module: one that fails to configure fails every build.
modules='^(core|feature|shared)/|\.gradle\.kts$'
# Markdown and the source sets no Apple target compiles. Neither starts the workflow (`paths` in
# ios-app.yml): the two lists are held alike by this script's tests.
not_apple='\.md$|/src/(androidMain|androidHostTest|jvmMain|jvmTest|jsMain|jsTest|webMain)/'

# --no-renames lists both paths of a moved file, so one moved out of a module still counts, and
# without core.quotePath a name with an accent would come quoted and match nothing.
if files=$(git -c core.quotePath=false diff --name-only --no-renames HEAD^1 HEAD) && [ -n "$files" ]; then
  files=$(grep -v -E "$not_apple" <<< "$files" || true)
  if ! grep -q -E "$own|$build|$modules" <<< "$files"; then
    kotlin=false
  fi
  if ! grep -q -E "$own|$build|^core/" <<< "$files"; then
    tests=false
  fi
fi
{
  echo "kotlin=$kotlin"
  echo "tests=$tests"
} | tee -a "$GITHUB_OUTPUT"
