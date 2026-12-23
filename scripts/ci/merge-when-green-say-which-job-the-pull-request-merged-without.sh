#!/usr/bin/env bash
#
# Say which job the pull request merged without. Run by .github/workflows/merge-when-green.yml after it
# merged a pull request that "Set aside the job no runner took" answered for (docs/ci.md, "A macOS job
# no runner took").
#
# The run goes first: rerun-unassigned-jobs.yml may have started the job again, and it would take one of
# the few Macs for a pull request that is merged. The comment is the record that the job never ran on
# this change. Its last line is the marker rerun-unassigned-jobs.yml looks for when main's run of the
# merge ends without that job too.
#
# Environment: GH_REPO, GH_TOKEN (GITHUB_TOKEN: actions and pull requests, write), PR_NUMBER, and
# SET_ASIDE, the other script's answer.
#
set -euo pipefail

job=$(jq -r .job <<< "$SET_ASIDE")
run=$(jq -r .run <<< "$SET_ASIDE")
attempts=$(jq -r .attempts <<< "$SET_ASIDE")

# A run that completed can't be cancelled, which is the usual case: nothing started it again.
gh run cancel "$run" > /dev/null 2>&1 || true

times=once
if [ "$attempts" -gt 1 ]; then
  times="$attempts times"
fi
body="Merged without \`$job\`: it waited for a macOS runner $times and none took it"
body+=" ([its run](https://github.com/$GH_REPO/actions/runs/$run)), and every other check passed."
body+=" \`main\`'s \`ios-app\` run of this merge is the first to run that job on it. See"
body+=" [A macOS job no runner took](https://github.com/$GH_REPO/blob/main/docs/ci.md#a-macos-job-no-runner-took)."
body+=$'\n\n'"<!-- merged-without: $job -->"
gh pr comment "$PR_NUMBER" --body "$body"
