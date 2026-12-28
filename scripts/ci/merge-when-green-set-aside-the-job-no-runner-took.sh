#!/usr/bin/env bash
#
# Set aside the job no runner took. Run by the "Check whether every check passed" step of
# .github/workflows/merge-when-green.yml when the only check of a pull request that didn't pass is one
# of ios-app. GitHub hands out fewer macOS runners than ios-app asks for (docs/ci.md, "The macOS
# queue"): a job waits 15 minutes for one and is cancelled, which holds a pull request for a build
# that never started.
#
# It answers with one line of JSON, {"job": …, "run": …, "attempts": …}, when the pull request can
# merge without that job (docs/ci.md, "A macOS job no runner took"), and with nothing otherwise,
# saying why on stderr. The job is xcode-build or macos-app, which each compile most of what the other
# does. watch-app is always waited for: on a change to its folders alone no other job compiles them. The job has to be:
#
#   alone     the only check that didn't pass, so the other of the two did build the change.
#   untaken   cancelled without a runner at least once in the newest ios-app run of the head, and
#             without one now. A job that is running is waited for, and so is one that failed on the
#             last runner that took it, whatever came after.
#   spared    not the only job that reads what the pull request changes: the other of the two
#             compiled it too. Each job is waited for on what it alone compiles, down to the lines of
#             a Swift file under an `#if os(…)`, and both on what each builds its own way: the
#             workflow, the Xcode project, the Gradle build and an `expect`.
#
# A request to GitHub that fails ends the script with an error, and the step takes that for no answer.
#
# Environment: GH_REPO, GH_TOKEN (GITHUB_TOKEN: actions, checks, contents and pull requests, read),
# PR_NUMBER, HEAD_SHA, and UNFINISHED, the checks that didn't pass as the step lists them: a JSON
# array of {name, workflow, bucket}.
#
set -euo pipefail

# What each job builds its own way. The jobs' own definition, which neither has shown working on this
# pull request, the Xcode project, where each app has its target, and what configures the Gradle
# build, where each target has its source sets and its libraries: the rule of the same name in
# ios-app-look-at-what-the-change-reaches.sh, with the script of every module.
each_its_own='^\.github/workflows/ios-app\.yml$|^\.github/actions/(gradle|select-xcode)/|^scripts/ci/ios-app-'
each_its_own+='|^iosApp/iosApp\.xcodeproj/|^(build-logic|gradle)/|\.gradle\.kts$|^gradle\.properties$|^gradlew$'
# What macos-app alone compiles, the Mac's own source sets and Swift, and what it alone tests: the
# Apple-only tests and the Apple code of the modules they are of, which xcode-build only compiles.
mac_alone='(^|/)src/(macos(Arm64)?(Main|Test)|appleTest)/|^iosApp/macosApp/'
mac_alone+='|^core/(image|provider/billing)/src/appleMain/'
# What xcode-build alone compiles: the iPhone's own source sets, the widget and the capture UI tests.
# The files of iosApp/iosApp the Mac's target leaves out are read from the Xcode project, below.
ios_alone='(^|/)src/ios(Arm64|SimulatorArm64|AndWatchos)?Main/|^iosApp/(BibleDownloadWidget|iosAppStoreScreenshots)/'

wait_for_it() {
  echo "Not set aside: $1" >&2
  exit 0
}

# A file as the head of the pull request has it.
at_the_head() {
  gh api -H "Accept: application/vnd.github.raw" "repos/$GH_REPO/contents/$1?ref=$HEAD_SHA" < /dev/null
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
    # the same but for the annotation: the test rerun-unassigned-jobs.yml makes, in the same words.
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
  wait_for_it "#$PR_NUMBER changes what each macOS job builds its own way: the workflow, the Xcode project or the Gradle build."
fi
if [ "$job" = macos-app ] && grep -q -E "$mac_alone" <<< "$files"; then
  wait_for_it "#$PR_NUMBER changes what macos-app alone compiles or tests."
fi
if [ "$job" = xcode-build ]; then
  if grep -q -E "$ios_alone" <<< "$files"; then
    wait_for_it "#$PR_NUMBER changes what xcode-build alone compiles."
  fi
  if grep -q '^iosApp/iosApp/' <<< "$files"; then
    # The Mac's target compiles the iOS app's folder but for its exceptions, one a line in the Xcode
    # project. The whole file is read: gh would fail on a pipe closed at the list's end.
    project=$(at_the_head iosApp/iosApp.xcodeproj/project.pbxproj)
    left_out=$(awk '
        /Exceptions for "iosApp" folder in "macosApp" target \*\/ = \{/ { target = 1 }
        target && /membershipExceptions = \(/ { list = 1; next }
        list && /\);/ { list = 0; target = 0 }
        list { gsub(/^[ \t]+|,[ \t]*$|"/, ""); if ($0 != "") print "iosApp/iosApp/" $0 }' <<< "$project")
    if [ -z "$left_out" ]; then
      wait_for_it "the Xcode project doesn't say which files of the iOS app the Mac leaves out."
    fi
    if grep -q -x -F -e "$left_out" <<< "$files"; then
      wait_for_it "#$PR_NUMBER changes a file of the iOS app the Mac's target leaves out."
    fi
  fi
fi

# A diff too large for GitHub to send fails here, and the pull request waits.
diff=$(gh api -H "Accept: application/vnd.github.diff" "repos/$GH_REPO/pulls/$PR_NUMBER")

# An `expect`: a line that declares one, whatever stands between the word and the name, anywhere in a
# hunk of a Kotlin file. That is the line the hunk changes, one next to it, or the one git names after
# the hunk's `@@` as the declaration the change is in: the last two catch a parameter or a member that
# changes while the line with `expect` stays. Its `actual` for either platform may be the one out of
# step, so both jobs are waited for. The headers before a file's first hunk are not read.
if awk '
    /^diff --git / { kotlin = ($0 ~ /\.kt"?$/); hunk = 0; next }
    /^@@ / { hunk = 1 }
    kotlin && hunk && /[^A-Za-z0-9_]expect[ \t]+(fun|class|val|var|object|interface|enum|annotation|value|sealed|abstract|open|data|suspend|inline|infix|operator|tailrec)([^A-Za-z0-9_]|$)/ { found = 1 }
    END { exit found ? 0 : 1 }' <<< "$diff"; then
  wait_for_it "#$PR_NUMBER changes an expect, or code next to one, whose actual for one platform only $job compiles."
fi

# The Swift both apps compile has lines only one of them does, under an `#if os(…)`. For each such
# file the diff changes, one line: its path, whether a line it gains or loses is itself an `#if`,
# `#elseif`, `#else` or `#endif`, and the lines of the new file it changes, a removed line counting
# as the two around the place it left. A path git had to quote is one this can't follow.
swift=$(awk '
    function flush() { if (path != "" && (lines != "" || directive)) print path "\t" directive "\t" lines }
    /^diff --git / { flush(); path = ""; lines = ""; directive = 0; hunk = 0; next }
    !hunk && /^\+\+\+ "/ && /iosApp\// { print "?\t1\t"; next }
    !hunk && /^\+\+\+ b\/iosApp\/(iosApp|exportedNativeBridge)\/.*\.swift$/ { path = substr($0, 7); next }
    /^@@ / { hunk = 1; match($0, /\+[0-9]+/); line = substr($0, RSTART + 1, RLENGTH - 1) + 0; next }
    !hunk || path == "" { next }
    /^[+-][ \t]*#(if|elseif|else|endif)([ \t]|$)/ { directive = 1 }
    /^\+/ { lines = lines " " line; line++; next }
    /^-/ { lines = lines " " (line - 1) " " line; next }
    /^ / { line++ }
    END { flush() }' <<< "$diff")
only=ios
if [ "$job" = macos-app ]; then
  only=mac
fi
while IFS=$'\t' read -r path directive lines; do
  if [ -z "$path" ]; then
    continue
  fi
  if [ "$path" = "?" ]; then
    wait_for_it "the diff of #$PR_NUMBER quotes the path of a file of the Apple apps."
  fi
  if [ "$directive" = 1 ]; then
    wait_for_it "#$PR_NUMBER adds or removes an #if, #elseif, #else or #endif in $path, which moves code between the two apps."
  fi
  # Each line of the file is compiled for both apps, for one of them (`ios`, `mac`), or under a
  # condition this doesn't read (`other`): the `#if` it is under, an `#else` being the other app's,
  # and the ones around that. A changed line that only this job's app compiles, or that this can't
  # read, is one the other job didn't compile.
  content=$(at_the_head "$path")
  if awk -v changed="$lines " -v only="$only" '
      function app_of(condition) {
        gsub(/[ \t]/, "", condition)
        if (condition == "os(iOS)" || condition == "!os(macOS)") return "ios"
        if (condition == "os(macOS)" || condition == "!os(iOS)") return "mac"
        if (condition ~ /os\(|canImport\(|targetEnvironment\(/) return "other"
        return "any"
      }
      function condition_of(text) { sub(/^[ \t]*#[a-z]+[ \t]*/, "", text); sub(/[ \t]*\/\/.*$/, "", text); return text }
      {
        if ($0 ~ /^[ \t]*#if([ \t]|$)/) {
          depth++; chained[depth] = 0; branch[depth] = app_of(condition_of($0))
        } else if ($0 ~ /^[ \t]*#elseif([ \t]|$)/ && depth > 0) {
          now = app_of(condition_of($0))
          # Reached only when the branches before it were not: after one for an app, a plain condition is no longer plain.
          branch[depth] = (now == "any" && branch[depth] != "any") ? "other" : now
          chained[depth] = 1
        } else if ($0 ~ /^[ \t]*#else([ \t]|$)/ && depth > 0) {
          if (branch[depth] != "any") branch[depth] = chained[depth] ? "other" : (branch[depth] == "ios" ? "mac" : (branch[depth] == "mac" ? "ios" : "other"))
        }
        compiled = "any"
        for (i = 1; i <= depth; i++) {
          if (branch[i] == "any") continue
          compiled = (compiled == "any" || compiled == branch[i]) ? branch[i] : "other"
        }
        if (index(changed, " " NR " ") && (compiled == only || compiled == "other")) found = 1
        if ($0 ~ /^[ \t]*#endif([ \t]|$)/ && depth > 0) depth--
      }
      END { exit found ? 0 : 1 }' <<< "$content"; then
    wait_for_it "#$PR_NUMBER changes lines of $path that only $job compiles."
  fi
done <<< "$swift"

echo "Set aside: no runner took $job in $attempts attempt(s) of run $run_id." >&2
jq -c -n --arg job "$job" --argjson run "$run_id" --argjson attempts "$attempts" '{job: $job, run: $run, attempts: $attempts}'
