#!/usr/bin/env bash
#
# Tell the pull requests merged since the job passed. Run by .github/workflows/main-apple-builds.yml
# when a run of ios-app on main completes failed. Pull requests run the macOS jobs only when labeled
# run-apple-builds, so main's run is the first to build most changes for the iPhone and the Mac
# (docs/ci.md, "A break on main"): a job that fails here was broken by a pull request that already
# merged, and this comment is how its author hears of it.
#
# Only a job that failed on a runner counts, one a runner's timeout cancelled included: on main no newer
# push cancels a run in progress. One no runner took was cancelled without a runner's name, though its
# run completes failed too: rerun-unassigned-jobs.yml re-runs it, and the next run of main builds what
# it missed. The jobs read are those of the attempt that completed: that workflow starts on the same
# event, and may already have started the next attempt, whose jobs have no conclusion yet.
#
# A run of main also stands for the pushes it replaced in the queue (docs/ci.md, "Concurrency on
# main"), and the runs before it may have ended without the job, or failed in it too. So for each job,
# every commit since the last run of main in which that job passed is looked at, and each of their
# pull requests is told once per job, with the others named: any of them may have broken it.
#
# Environment: GH_REPO, GH_TOKEN (GITHUB_TOKEN: actions read, pull requests write), HEAD_SHA, RUN_ID,
# RUN_ATTEMPT and WORKFLOW_ID.
#
set -euo pipefail

# The jobs that failed on a runner, each with the step it failed at.
failed=$(gh api "repos/$GH_REPO/actions/runs/$RUN_ID/attempts/$RUN_ATTEMPT/jobs?per_page=100" \
  | jq -c '.jobs[] | select((.runner_name // "") != "")
    | select(.conclusion == "failure" or .conclusion == "cancelled" or .conclusion == "timed_out")
    | {name, step: ([.steps[]? | select(.conclusion == "failure" or .conclusion == "cancelled") | .name] | first // "")}')
if [ -z "$failed" ]; then
  echo "No job of run $RUN_ID failed on a runner."
  exit 0
fi

# The runs of main before this one, newest first.
earlier=$(gh api "repos/$GH_REPO/actions/workflows/$WORKFLOW_ID/runs?branch=main&event=push&per_page=30" \
  | RUN_ID="$RUN_ID" jq -r '[.workflow_runs[] | select(.id < (env.RUN_ID | tonumber))] | sort_by(-.id) | .[] | "\(.id) \(.head_sha)"')

while read -r entry; do
  job=$(jq -r .name <<< "$entry")
  step=$(jq -r .step <<< "$entry")
  # The head of the last run in which the job passed. With none among those runs, only this run's own
  # commit is read.
  passed_at=""
  while read -r id sha; do
    if [ -z "$id" ]; then
      continue
    fi
    passed=$(gh api "repos/$GH_REPO/actions/runs/$id/jobs?per_page=100" < /dev/null \
      | JOB="$job" jq 'any(.jobs[]; .name == env.JOB and .conclusion == "success")')
    if [ "$passed" = true ]; then
      passed_at=$sha
      break
    fi
  done <<< "$earlier"
  commits=$HEAD_SHA
  if [ -n "$passed_at" ] && [ "$passed_at" != "$HEAD_SHA" ]; then
    commits=$(gh api "repos/$GH_REPO/compare/$passed_at...$HEAD_SHA" < /dev/null | jq -r '.commits[].sha')
  fi

  prs=""
  while read -r commit; do
    if [ -z "$commit" ]; then
      continue
    fi
    # The commit may be in other pull requests too, open or closed: only the one that merged it into main counts.
    pr=$(gh api "repos/$GH_REPO/commits/$commit/pulls" < /dev/null \
      | jq -r '[.[] | select(.merged_at != null and .base.ref == "main")] | first | .number // empty')
    if [ -z "$pr" ]; then
      echo "No pull request merged as $commit."
      continue
    fi
    # A pull request merged with a merge commit has several commits in the range.
    if [[ " $prs" != *" $pr "* ]]; then
      prs+="$pr "
    fi
  done <<< "$commits"

  told="<!-- main-failed: $job -->"
  for pr in $prs; do
    comments=$(gh api --paginate "repos/$GH_REPO/issues/$pr/comments?per_page=100" --jq '.[].body' < /dev/null)
    if grep -q -F -- "$told" <<< "$comments"; then
      echo "#$pr was already told that $job failed on main."
      continue
    fi
    body="\`main\`'s \`ios-app\` run failed in \`$job\`"
    if [ -n "$step" ]; then
      body+=", at \"$step\""
    fi
    body+=" ([the run](https://github.com/$GH_REPO/actions/runs/$RUN_ID)), and this pull request merged after"
    body+=" that job last passed there."
    others=""
    for other in $prs; do
      if [ "$other" != "$pr" ]; then
        others+="${others:+, }#$other"
      fi
    done
    if [ -n "$others" ]; then
      body+=" So did $others: any of them may have broken it."
    fi
    body+=" Pull requests build the Apple apps only when labeled \`run-apple-builds\`, so \`main\`'s run is the"
    body+=" first to build most changes. If this one broke it, fix it in a pull request with that label. See"
    body+=" [A break on main](https://github.com/$GH_REPO/blob/main/docs/ci.md#a-break-on-main)."
    body+=$'\n\n'"$told"
    gh pr comment "$pr" --body "$body" < /dev/null
  done
done <<< "$failed"
