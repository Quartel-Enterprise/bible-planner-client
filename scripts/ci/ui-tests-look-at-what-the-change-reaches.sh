#!/usr/bin/env bash
#
# Look at what the change reaches. Run by the changes job of .github/workflows/ui-tests.yml on a pull
# request, in a checkout of two commits: GitHub's merge of the pull request with its base, and the
# base, its first parent. `android` says from the changed paths whether the android job, which runs
# the Android app's end-to-end flows, has anything to test (docs/ci.md, "UI tests").
#
# A diff that fails or lists no file counts as a change to it.
#
set -e

android=true

# What runs the job itself: a change to it runs it, so a labeled pull request sees it working before
# it merges.
own='^\.github/workflows/ui-tests\.yml$|^\.github/actions/gradle/|^scripts/ci/ui-tests-[^/]*\.sh$|^scripts/(ui_test_shard|write_placeholder_google_services)\.sh$'
# What the flows aren't built from: Markdown, the folders of the other apps and of what no APK under
# test holds, and the source sets Android doesn't compile, unit tests included. A folder or source set
# added later runs the flows until someone lists it here.
not_android='\.md$|^(docs|\.claude|\.github|scripts|store_listings|fastlane|release-notes|iosApp|web|webBridge|windows|wearApp|watchShared|supabase|tools/agent-cli)/|/src/(appleMain|appleTest|appleStoreScreenshots[^/]*|ios[^/]*|macosMain|macosTest|watchos[^/]*|jsMain|jsTest|jvmMain|jvmTest|webMain|nonAndroidMain|nonMobileMain|commonTest|androidHostTest|test)/'

# --no-renames lists both paths of a moved file, so one moved out of the app still counts as a change
# to where it was. Without core.quotePath a name with an accent would come quoted and match nothing.
if files=$(git -c core.quotePath=false diff --name-only --no-renames HEAD^1 HEAD) && [ -n "$files" ]; then
  if ! grep -q -E "$own" <<< "$files" && ! grep -q -v -E "$not_android" <<< "$files"; then
    android=false
  fi
fi
echo "android=$android" | tee -a "$GITHUB_OUTPUT"
