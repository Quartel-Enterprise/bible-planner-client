#!/usr/bin/env bash
#
# Look at what the change reaches. Run by the changes job of .github/workflows/ios-app.yml on a
# pull request, in a checkout of two commits: GitHub's merge of the pull request with its base, and
# the base, its first parent. It answers four questions from the changed paths (docs/ci.md, "What a
# change reaches"):
#
#   apple   whether the change reaches the Apple apps at all, for the two macOS jobs. One that
#           changes only what neither of them compiles asks for no Mac.
#   kotlin  whether it reaches what Gradle builds for an Apple target, for macos-app's compile step.
#           One that changes the Swift apps alone leaves every module as the base built it.
#   tests   whether it reaches the Apple-only tests, for macos-app's test step. The modules they are
#           of sit under core/, with every module they depend on, all the way down, which this
#           script's tests hold.
#   watch   whether it reaches the Apple Watch app, for the watch-app job: its Swift, its framework's
#           module, the presenters its screens draw or what every build reads. A change to another
#           module doesn't, since build-and-test's watchos job already compiles it for the watch.
#
# A diff that fails or lists no file counts as a change to all of it.
#
set -e

apple=true
kotlin=true
tests=true
watch=true

# What runs the jobs themselves: a change to it runs all of them, so a labeled pull request sees it
# working before it merges.
own='^\.github/workflows/ios-app\.yml$|^\.github/actions/(gradle|select-xcode)/|^scripts/ci/ios-app-[^/]*\.sh$'
# What the build of every module reads: the convention plugins, the version catalog and the wrapper,
# the root's scripts and properties, and the app version the root script hands to every module.
build='^(build-logic|gradle)/|^[^/]+\.gradle\.kts$|^gradle\.properties$|^gradlew$|^version\.xcconfig$'
# The Kotlin modules, and the script of any module: one that fails to configure fails every build.
# Those of the modules no Apple target is built from are the exception, which not_apple takes out. A Mac configures them
# too, so one that fails there alone, or that reaches into another project, first shows up in a later run: a risk taken
# to spare the Macs.
modules='^(core|feature|shared)/|\.gradle\.kts$'
# The Swift apps, their Xcode project and the Swift package between them and the framework.
swift='^iosApp/'
# The watch app's folders. The iPhone app embeds the watch app, but watch-app alone builds a change to these.
watch_app='^iosApp/(watchApp|watchWidgets)/'
# Save for what Xcode checks only when it embeds the watch app in the iPhone's, such as the companion's bundle id.
embedded='^iosApp/(watchApp|watchWidgets)/Info\.plist$'
# What the watch app is built from beyond them: the project, its settings, the files it takes from
# the iPhone app, and the Kotlin its Swift calls.
watch_shared='^iosApp/(iosApp\.xcodeproj|Configuration)/|^iosApp/iosApp/(NativeScreens/(NativeLocalization|UserClock|Shared/Listening/ListeningSpeedNumber)\.swift|Services/(AppCheck/AppCheckConfiguration|Crashlytics/IosCrashReporter)\.swift|Fonts/lora\.ttf)$|^watchShared/|^shared/src/(storeScreenshotsReading|appleStoreScreenshotsStorage)/|^core/(watch|presentation|provider/(app_check|crashlytics))/'
# Markdown, and the source sets it isn't built from: the ones below, but for its own, and the tests, which its job doesn't compile.
not_watch='\.md$|/src/(androidMain|androidHostTest|jvmMain|jvmTest|jsMain|jsTest|webMain|commonTest|appleTest|watchosTest)/'
# Markdown, the folders of the modules no Apple target is built from, whose build scripts build-and-test configures on
# Linux, and the source sets neither macOS job compiles: the watch's own is compiled on Linux, by
# build-and-test's watchos job. Each is named, so one added later counts as compiled until someone
# lists it here. `paths` in ios-app.yml leaves out the same folders' build scripts, but not the source sets: GitHub
# doesn't say whether its filter sees the path a file was moved from, and this script does.
not_apple='\.md$|^(android|androidApp|wearApp|tools|windows|webBridge)/|/src/(androidMain|androidHostTest|jvmMain|jvmTest|jsMain|jsTest|webMain|watchosMain)/'

# --no-renames lists both paths of a moved file, so one moved out of a module, or into one of the
# source sets above, still counts as a change to where it was. Without core.quotePath a name with an
# accent would come quoted and match nothing.
if files=$(git -c core.quotePath=false diff --name-only --no-renames HEAD^1 HEAD) && [ -n "$files" ]; then
  if ! grep -v -E "$not_watch" <<< "$files" | grep -q -E "$own|$build|$watch_app|$watch_shared"; then
    watch=false
  fi
  files=$(grep -v -E "$not_apple|$watch_app" <<< "$files" || true; grep -E "$embedded" <<< "$files" || true)
  if ! grep -q -E "$own|$build|$modules|$swift" <<< "$files"; then
    apple=false
  fi
  if ! grep -q -E "$own|$build|$modules" <<< "$files"; then
    kotlin=false
  fi
  if ! grep -q -E "$own|$build|^core/" <<< "$files"; then
    tests=false
  fi
fi
{
  echo "apple=$apple"
  echo "kotlin=$kotlin"
  echo "tests=$tests"
  echo "watch=$watch"
} | tee -a "$GITHUB_OUTPUT"
