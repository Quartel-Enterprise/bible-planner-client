#!/usr/bin/env bash
#
# Set aside the job no runner took. Run by the "Check whether every check passed" step of
# .github/workflows/merge-when-green.yml when a pull request has checks that didn't pass. GitHub hands
# out fewer macOS runners than ios-app asks for (docs/ci.md, "The macOS queue"): a job waits 15
# minutes for one and is cancelled, which holds a pull request for a build that never started.
#
# It answers with one line of JSON, {"job": …, "run": …, "attempts": …}, when the pull request can
# merge without that job (docs/ci.md, "A macOS job no runner took"), and with nothing otherwise,
# saying why on stderr. The job has to be:
#
#   alone     the only check that didn't pass, so the other macOS job did build the change.
#   untaken   cancelled without a runner at least once in the newest ios-app run of the head, and
#             without one now. A job that is running is waited for, and so is one that failed on the
#             last runner that took it, whatever came after.
#   spared    not the only job that reads what the pull request changes: the other macOS job
#             compiled it too. Each job is waited for on what it alone compiles, and both on what
#             each builds its own way: the workflow itself, the Xcode project, the version catalog
#             and an `expect`, whose `actual` for one of the two may be the one out of step.
#
# A request to GitHub that fails ends the script with an error, and the step takes that for no answer.
#
# Environment: GH_REPO, GH_TOKEN (GITHUB_TOKEN: actions, checks and pull requests, read), PR_NUMBER,
# HEAD_SHA, and UNFINISHED, the checks that didn't pass as the step lists them: a JSON array of
# {name, workflow, bucket}.
#
set -euo pipefail

# What each job builds its own way. The jobs' own definition, which neither has shown working on this
# pull request, the Xcode project, where each app has its target, and the version catalog, whose
# libraries each job links for its own platform.
each_its_own='^\.github/workflows/ios-app\.yml$|^\.github/actions/(gradle|select-xcode)/|^scripts/ci/ios-app-'
each_its_own+='|^iosApp/iosApp\.xcodeproj/|^gradle/libs\.versions\.toml$'
# What macos-app alone compiles: the Mac's own source sets and Swift, and the tests it alone runs.
mac_alone='(^|/)src/(macos(Arm64)?(Main|Test)|appleTest)/|^iosApp/macosApp/'
# What xcode-build alone compiles: the iPhone's own source sets, the widget and the capture UI tests.
ios_alone='(^|/)src/ios(Arm64|SimulatorArm64)?Main/|^iosApp/(BibleDownloadWidget|iosAppStoreScreenshots)/'
# And the files of iosApp/iosApp the Mac's target leaves out: its exceptions for that folder in
# project.pbxproj, which this script's tests hold this list to.
ios_alone_files='ContentView.swift
Download/BibleDownloadAttributes.swift
Download/BibleDownloadLiveActivity.swift
Download/LegacyBibleDownloadSession.swift
Download/LiveActivityManager.swift
GoogleService-Info.plist
Info.plist
NativeScreens/NativeNotice.swift
NativeScreens/NativeSheetPresenter.swift
Services/Ads/IosAdsConsentDataSource.swift
Services/Ads/IosRewardedAdDataSource.swift
iOSApp.swift
iosApp.entitlements'

wait_for_it() {
  echo "Not set aside: $1" >&2
  exit 0
}

job=$(jq -r 'if length == 1 and .[0].workflow == "ios-app"
    and (.[0].name == "xcode-build" or .[0].name == "macos-app")
    and (.[0].bucket == "cancel" or .[0].bucket == "pending")
  then .[0].name else empty end' <<< "$UNFINISHED")
if [ -z "$job" ]; then
  exit 0
fi

# The newest run: a pull request marked ready for review or reopened gets another one of the same commit.
run=$(gh api "repos/$GH_REPO/actions/runs?head_sha=$HEAD_SHA&event=pull_request&per_page=100" \
  | jq -c '[.workflow_runs[] | select(.path == ".github/workflows/ios-app.yml")] | sort_by(.created_at) | last // empty')
if [ -z "$run" ]; then
  wait_for_it "$HEAD_SHA has no ios-app run."
fi
run_id=$(jq -r .id <<< "$run")
last_attempt=$(jq -r .run_attempt <<< "$run")

# attempts: how many ended without a runner. without_one: whether the last attempt that ran the job
# ended that way too, or waits for a runner again in a re-run. verdict: what the last runner that took
# the job made of it, which a later attempt without a runner doesn't take back.
attempts=0
without_one=false
verdict=""
for ((attempt = 1; attempt <= last_attempt; attempt++)); do
  jobs=$(gh api "repos/$GH_REPO/actions/runs/$run_id/attempts/$attempt/jobs?per_page=100")
  # The job as this attempt left it, or nothing when the attempt didn't run it.
  state=$(JOB="$job" ATTEMPT="$attempt" jq -c '[.jobs[] | select(.name == env.JOB and .run_attempt == (env.ATTEMPT | tonumber))] | last
    | if . then {status, conclusion, runner: (.runner_name // ""), id} else empty end' <<< "$jobs")
  if [ -z "$state" ]; then
    continue
  fi
  if [ "$(jq -r '.runner != ""' <<< "$state")" = true ]; then
    without_one=false
    verdict=$(jq -r 'if .status == "completed" then .conclusion else "running" end' <<< "$state")
  elif [ "$(jq -r '.status == "completed" and .conclusion == "cancelled"' <<< "$state")" = true ]; then
    # No runner took it when GitHub's own word says so. A job someone cancelled while it waited looks
    # the same but for the annotation, as rerun-unassigned-jobs.yml says.
    annotations=$(gh api "repos/$GH_REPO/check-runs/$(jq -r .id <<< "$state")/annotations")
    without_one=$(jq 'any(.[]; (.message // "") | test("not acquired by Runner"))' <<< "$annotations")
    if [ "$without_one" = true ]; then
      attempts=$((attempts + 1))
    fi
  else
    without_one=$(jq -r '.status != "completed"' <<< "$state")
  fi
done
if [ "$attempts" -eq 0 ]; then
  wait_for_it "a runner may still take $job: no attempt of run $run_id ended without one."
fi
if [ "$without_one" != true ]; then
  wait_for_it "the last attempt of $job in run $run_id didn't end for want of a runner."
fi
if [ -n "$verdict" ] && [ "$verdict" != success ]; then
  wait_for_it "$job ended as $verdict on the last runner that took it, in run $run_id."
fi

# Both paths of a moved file. An empty list is a request that went wrong, not a change of nothing.
files=$(gh api --paginate "repos/$GH_REPO/pulls/$PR_NUMBER/files?per_page=100" --jq '.[] | .filename, (.previous_filename // empty)')
if [ -z "$files" ]; then
  wait_for_it "#$PR_NUMBER lists no file."
fi
if grep -q -E "$each_its_own" <<< "$files"; then
  wait_for_it "#$PR_NUMBER changes what each macOS job builds its own way: the workflow, the Xcode project or the version catalog."
fi
if [ "$job" = macos-app ] && grep -q -E "$mac_alone" <<< "$files"; then
  wait_for_it "#$PR_NUMBER changes what macos-app alone compiles."
fi
if [ "$job" = xcode-build ]; then
  # One pattern a line: each file of the list under its folder.
  if grep -q -E "$ios_alone" <<< "$files" \
    || grep -q -x -F -e "iosApp/iosApp/${ios_alone_files//$'\n'/$'\n'iosApp/iosApp/}" <<< "$files"; then
    wait_for_it "#$PR_NUMBER changes what xcode-build alone compiles."
  fi
fi

# A diff too large for GitHub to send fails here, and the pull request waits. The pattern is a line
# that declares an `expect`, whatever stands between the word and the name, anywhere in a hunk of a
# Kotlin file: the line the hunk changes, one next to it, or the one git names after the hunk's `@@`
# as the declaration the change is in. The last two catch a parameter or a member that changes while
# the line with `expect` stays. The headers before a file's first hunk are not read.
diff=$(gh api -H "Accept: application/vnd.github.diff" "repos/$GH_REPO/pulls/$PR_NUMBER")
if awk '
    /^diff --git / { kotlin = ($0 ~ /\.kt"?$/); hunk = 0; next }
    /^@@ / { hunk = 1 }
    kotlin && hunk && /[^A-Za-z0-9_]expect[ \t]+(fun|class|val|var|object|interface|enum|annotation|value|sealed|abstract|open|data|suspend|inline|infix|operator|tailrec)([^A-Za-z0-9_]|$)/ { found = 1 }
    END { exit found ? 0 : 1 }' <<< "$diff"; then
  wait_for_it "#$PR_NUMBER changes an expect, or code next to one, whose actual for one platform only $job compiles."
fi

echo "Set aside: no runner took $job in $attempts attempt(s) of run $run_id." >&2
jq -c -n --arg job "$job" --argjson run "$run_id" --argjson attempts "$attempts" '{job: $job, run: $run, attempts: $attempts}'
