#!/usr/bin/env bash
#
# Say which jobs the pull request merged without. Run by .github/workflows/merge-when-green.yml after it
# merged a pull request that "Set aside the job no runner took" answered for (docs/ci.md, "A macOS job
# no runner took").
#
# The run goes first: rerun-unassigned-jobs.yml may have started the job again, and it would take one of
# the few Macs for a pull request that is merged. The comment is the record that the job never ran on
# this change. Its last lines are the markers, one a job, that rerun-unassigned-jobs.yml looks for when
# main's run of the merge ends without that job too. watch-app never runs on main: xcode-build builds
# the watch app there, as it did on the pull request.
#
# Environment: GH_REPO, GH_TOKEN (GITHUB_TOKEN: actions and pull requests, write), PR_NUMBER, and
# SET_ASIDE, the other script's answer.
#
set -euo pipefail

run=$(jq -r .run <<< "$SET_ASIDE")
count=$(jq '.jobs | length' <<< "$SET_ASIDE")
# `macos-app`, or `macos-app` and `watch-app`.
named=$(jq -r '[.jobs[] | "`\(.name)`"] | join(" and ")' <<< "$SET_ASIDE")
times_of() {
  jq -r --arg name "$1" '.jobs[] | select(.name == $name) | if .attempts > 1 then "\(.attempts) times" else "once" end' <<< "$SET_ASIDE"
}

# A run that completed can't be cancelled, which is the usual case: nothing started it again.
gh run cancel "$run" > /dev/null 2>&1 || true

if [ "$count" -eq 1 ]; then
  only=$(jq -r '.jobs[0].name' <<< "$SET_ASIDE")
  body="Merged without $named: it waited for a macOS runner $(times_of "$only") and none took it"
else
  waits=$(jq -r '[.jobs[] | "`\(.name)` \(if .attempts > 1 then "\(.attempts) times" else "once" end)"] | join(", ")' <<< "$SET_ASIDE")
  body="Merged without $named: each waited for a macOS runner ($waits) and none took it"
fi
body+=" ([the run](https://github.com/$GH_REPO/actions/runs/$run)), and every other check passed."
# watch-app never runs on main, so only the other job is main's to run first.
on_main=$(jq -r '[.jobs[] | select(.name != "watch-app") | "`\(.name)`"] | join(" and ")' <<< "$SET_ASIDE")
if [ -n "$on_main" ]; then
  body+=" \`main\`'s \`ios-app\` run of this merge is the first to run $on_main on it."
fi
if [ "$(jq 'any(.jobs[]; .name == "watch-app")' <<< "$SET_ASIDE")" = true ]; then
  body+=" \`xcode-build\` built the watch app inside the iPhone's, and \`watch-app\` never runs on \`main\`."
fi
body+=" See"
body+=" [A macOS job no runner took](https://github.com/$GH_REPO/blob/main/docs/ci.md#a-macos-job-no-runner-took)."
body+=$'\n'
for name in $(jq -r '.jobs[].name' <<< "$SET_ASIDE"); do
  body+=$'\n'"<!-- merged-without: $name -->"
done
gh pr comment "$PR_NUMBER" --body "$body"
