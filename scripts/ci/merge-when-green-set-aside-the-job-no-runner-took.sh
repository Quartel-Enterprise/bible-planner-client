#!/usr/bin/env bash
#
# Set aside the job no runner took. Run by the "Check whether every check passed" step of
# .github/workflows/merge-when-green.yml when the only checks of a pull request that didn't pass are
# ios-app's. GitHub hands out fewer macOS runners than ios-app asks for (docs/ci.md, "The macOS
# queue"): a job waits 15 minutes for one and is cancelled, which holds a pull request for a build
# that never started.
#
# It answers with one line of JSON, {"jobs": [{"name": …, "attempts": …}], "run": …}, when the pull
# request can merge without those jobs (docs/ci.md, "A macOS job no runner took"), and with nothing
# otherwise, saying why on stderr. The jobs are xcode-build or macos-app, which each compile most of
# what the other does, and watch-app, whose app xcode-build builds inside the iPhone's. One wait of 15
# minutes without a runner is enough. Each job has to be:
#
#   covered   built by a job that passed: xcode-build or macos-app by the other of the two, so never
#             both at once, and watch-app by an xcode-build that ran on this head and passed. A change
#             to the watch app's folders alone skips xcode-build, and watch-app is waited for.
#   untaken   cancelled without a runner at least once in the newest ios-app run of the head, and
#             without one now. A job that is running is waited for, and so is one that failed on the
#             last runner that took it, whatever came after.
#   spared    not the only job that reads what the pull request changes. xcode-build and macos-app
#             are each waited for on what it alone compiles or tests, down to the lines of a Swift
#             file under an `#if os(…)`, the files the Xcode project has its target leave out, and
#             an `expect` whose `actual` the change wrote for the other app alone. What each builds
#             its own way from the same files (the workflow, the rest of the Xcode project, the
#             Gradle build) is not waited for: the other job read those files, and main's run
#             builds them for both.
#
# A request to GitHub that fails ends the script with an error, and the step takes that for no answer.
#
# Environment: GH_REPO, GH_TOKEN (GITHUB_TOKEN: actions, checks, contents and pull requests, read),
# PR_NUMBER, HEAD_SHA, and UNFINISHED, the checks that didn't pass as the step lists them: a JSON
# array of {name, workflow, bucket}.
#
set -euo pipefail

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

# The jobs that didn't pass, when they are all jobs of ios-app that wait for a Mac.
names=$(jq -r 'if length > 0 and all(.[]; .workflow == "ios-app"
      and (.name == "xcode-build" or .name == "macos-app" or .name == "watch-app")
      and (.bucket == "cancel" or .bucket == "pending"))
  then [.[].name] | unique | join(" ") else empty end' <<< "$UNFINISHED")
# job: the one of the two apps' jobs to set aside, if any.
case "$names" in
  xcode-build | macos-app) job=$names ;;
  watch-app) job="" ;;
  "macos-app watch-app") job=macos-app ;;
  # Nothing, another check, or xcode-build next to a job only it covers.
  *) exit 0 ;;
esac

# The newest run: a pull request marked ready for review or reopened gets another one of the same commit.
run=$(gh api "repos/$GH_REPO/actions/runs?head_sha=$HEAD_SHA&event=pull_request&per_page=100" \
  | jq -c '[.workflow_runs[] | select(.path == ".github/workflows/ios-app.yml")] | sort_by(.created_at) | last // empty')
if [ -z "$run" ]; then
  wait_for_it "$HEAD_SHA has no ios-app run."
fi
run_id=$(jq -r .id <<< "$run")
last_attempt=$(jq -r .run_attempt <<< "$run")

# The jobs of each attempt, asked for once.
jobs_of=()
for ((attempt = 1; attempt <= last_attempt; attempt++)); do
  jobs_of[attempt]=$(gh api "repos/$GH_REPO/actions/runs/$run_id/attempts/$attempt/jobs?per_page=100")
done

# A job as an attempt left it, or nothing when the attempt didn't run it.
state_of() {
  JOB="$1" ATTEMPT="$2" jq -c '[.jobs[] | select(.name == env.JOB and .run_attempt == (env.ATTEMPT | tonumber))] | last
    | if . then {status, conclusion, runner: (.runner_name // ""), id} else empty end' <<< "${jobs_of[$2]}"
}

# Leaves in `attempts` how many attempts of a job ended without a runner, or waits for the job.
# without_one: whether the last attempt that ran the job ended that way too, or waits for a runner
# again in a re-run. verdict: what the last runner that took the job made of it, which a later attempt
# without a runner doesn't take back.
untaken() {
  local name=$1 without_one=false verdict="" attempt state annotations
  attempts=0
  for ((attempt = 1; attempt <= last_attempt; attempt++)); do
    state=$(state_of "$name" "$attempt")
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
    wait_for_it "a runner may still take $name: no attempt of run $run_id ended without one."
  fi
  if [ "$without_one" != true ]; then
    wait_for_it "the last attempt of $name in run $run_id didn't end for want of a runner."
  fi
  if [ -n "$verdict" ] && [ "$verdict" != success ]; then
    wait_for_it "$name ended as $verdict on the last runner that took it, in run $run_id."
  fi
}

set_aside="[]"
for name in $names; do
  untaken "$name"
  set_aside=$(jq -c --arg name "$name" --argjson attempts "$attempts" '. + [{name: $name, attempts: $attempts}]' <<< "$set_aside")
done

# The job that stands for the ones set aside has to have run on this head and passed: macos-app for
# xcode-build, and xcode-build for the others, since it builds the watch app inside the iPhone's. A
# change that skipped it left nothing built. The last attempt that has the job says which.
covering=xcode-build
if [ "$job" = xcode-build ]; then
  covering=macos-app
fi
built=""
for ((attempt = 1; attempt <= last_attempt; attempt++)); do
  state=$(state_of "$covering" "$attempt")
  if [ -n "$state" ]; then
    built=$(jq -r 'if .status == "completed" then .conclusion else "running" end' <<< "$state")
  fi
done
if [ "$built" != success ]; then
  wait_for_it "$covering didn't build the change in run $run_id: it is ${built:-missing}."
fi

answer() {
  echo "Set aside: no runner took $names in run $run_id." >&2
  jq -c -n --argjson jobs "$set_aside" --argjson run "$run_id" '{jobs: $jobs, run: $run}'
  exit 0
}
if [ -z "$job" ]; then
  answer
fi

# Both paths of a moved file. An empty list is a request that went wrong, not a change of nothing.
files=$(gh api --paginate "repos/$GH_REPO/pulls/$PR_NUMBER/files?per_page=100" --jq '.[] | .filename, (.previous_filename // empty)')
if [ -z "$files" ]; then
  wait_for_it "#$PR_NUMBER lists no file."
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

# The diff is read for three things only: the Swift both apps compile, the Xcode project, and Kotlin
# next to a source set of the other app's own.
theirs='(^|/)src/ios(Arm64|SimulatorArm64|AndWatchos)?Main/'
if [ "$job" = xcode-build ]; then
  theirs='(^|/)src/macos(Arm64)?Main/'
fi
if ! grep -q -E "^iosApp/(iosApp|exportedNativeBridge)/.*\\.swift\$|^iosApp/iosApp\\.xcodeproj/project\\.pbxproj\$|$theirs" <<< "$files"; then
  answer
fi

# A diff too large for GitHub to send fails here, and the pull request waits.
diff=$(gh api -H "Accept: application/vnd.github.diff" "repos/$GH_REPO/pulls/$PR_NUMBER")

# An `expect` whose `actual` may be the other app's alone: the change declares or touches one, in a
# line that declares it, one next to it, or the one git names after the hunk's `@@`, and it also
# changes a source set only the other job compiles. This job's `actual` may be the one missing.
if grep -q -E "$theirs" <<< "$files" && awk '
    /^diff --git / { kotlin = ($0 ~ /\.kt"?$/); hunk = 0; next }
    /^@@ / { hunk = 1 }
    kotlin && hunk && /[^A-Za-z0-9_]expect[ \t]+(fun|class|val|var|object|interface|enum|annotation|value|sealed|abstract|open|data|suspend|inline|infix|operator|tailrec)([^A-Za-z0-9_]|$)/ { found = 1 }
    END { exit found ? 0 : 1 }' <<< "$diff"; then
  wait_for_it "#$PR_NUMBER changes an expect and a source set only the other job compiles: the actual for $job may be missing."
fi

# The Xcode project says which files of a folder each target leaves out, one a line of a list. A line
# such a list gains or loses changes what that target compiles: the Mac's for macos-app, any other
# target's for xcode-build. A hunk that starts inside a list doesn't show whose it is, and then the
# job is waited for.
mine=mac
if [ "$job" = xcode-build ]; then
  mine=ios
fi
if awk -v mine="$mine" '
    /^diff --git / { project = ($0 ~ /iosApp\/iosApp\.xcodeproj\/project\.pbxproj"?$/); hunk = 0; next }
    /^@@ / { hunk = 1; target = "?"; list = "?"; next }
    !project || !hunk { next }
    {
      changed = ($0 ~ /^[+-]/)
      text = substr($0, 2)
      if (match(text, /folder in "[^"]+" target/)) {
        target = (text ~ /folder in "macosApp" target/) ? "mac" : "ios"
      } else if (text ~ /membershipExceptions = \($/) {
        list = target
      } else if (text ~ /= \($/ || text ~ /^[ \t]*\);$/) {
        list = "no"
        if (text ~ /\);$/) target = "?"
      } else if (changed && list != "no" && text ~ /^[ \t]+([^ \t=;{}()"]+|"[^"]*"),$/ && text !~ /\/\*/) {
        if (list == "?" || list == mine) found = 1
      }
    }
    END { exit found ? 0 : 1 }' <<< "$diff"; then
  wait_for_it "#$PR_NUMBER changes the files the Xcode project has a target of $job leave out, or a list this can't place."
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

answer
