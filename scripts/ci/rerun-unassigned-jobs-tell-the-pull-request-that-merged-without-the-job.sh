#!/usr/bin/env bash
#
# Tell the pull request that merged without the job. Run by .github/workflows/rerun-unassigned-jobs.yml
# when a run of main ends with jobs no runner took and no re-run left for them. merge-when-green merges
# a pull request without such a job and says in a comment that main's run of the merge is the first to
# run it (docs/ci.md, "A macOS job no runner took"): this adds that main's run didn't either.
#
# A run of main also stands for the pushes it replaced in the queue (docs/ci.md, "Concurrency on
# main"), and a run before it may have ended without the job as well, with no re-run because a newer
# run existed. So for each job, every commit since the last run of main in which a runner took that
# job is looked at, not this run's own alone. Only a pull request with the other comment's marker for
# the same job is told, and once per run.
#
# Environment: GH_REPO, GH_TOKEN (GITHUB_TOKEN: actions read, pull requests write), HEAD_SHA, RUN_ID,
# WORKFLOW_ID, and JOBS, the names of the jobs no runner took, separated by commas.
#
set -euo pipefail

# The runs of main before this one, newest first.
earlier=$(gh api "repos/$GH_REPO/actions/workflows/$WORKFLOW_ID/runs?branch=main&event=push&per_page=30" \
  | RUN_ID="$RUN_ID" jq -r '[.workflow_runs[] | select(.id < (env.RUN_ID | tonumber))] | sort_by(-.id) | .[] | "\(.id) \(.head_sha)"')

while read -r job; do
  if [ -z "$job" ]; then
    continue
  fi
  # The head of the last run in which a runner took the job, whatever it made of it. With none among
  # those runs, only this run's own commit is read.
  ran_at=""
  while read -r id sha; do
    if [ -z "$id" ]; then
      continue
    fi
    ran=$(gh api "repos/$GH_REPO/actions/runs/$id/jobs?per_page=100" < /dev/null \
      | JOB="$job" jq 'any(.jobs[]; .name == env.JOB and .status == "completed" and (.runner_name // "") != "")')
    if [ "$ran" = true ]; then
      ran_at=$sha
      break
    fi
  done <<< "$earlier"
  commits=$HEAD_SHA
  if [ -n "$ran_at" ] && [ "$ran_at" != "$HEAD_SHA" ]; then
    commits=$(gh api "repos/$GH_REPO/compare/$ran_at...$HEAD_SHA" < /dev/null | jq -r '.commits[].sha')
  fi

  while read -r commit; do
    if [ -z "$commit" ]; then
      continue
    fi
    pr=$(gh api "repos/$GH_REPO/commits/$commit/pulls" < /dev/null | jq -r 'first | .number // empty')
    if [ -z "$pr" ]; then
      echo "No pull request merged as $commit."
      continue
    fi
    comments=$(gh api --paginate "repos/$GH_REPO/issues/$pr/comments?per_page=100" --jq '.[].body' < /dev/null)
    if ! grep -q -F -- "<!-- merged-without: $job -->" <<< "$comments"; then
      echo "#$pr didn't merge without $job."
      continue
    fi
    told="<!-- main-ran-without: $job $RUN_ID -->"
    if grep -q -F -- "$told" <<< "$comments"; then
      echo "#$pr was already told about $job in run $RUN_ID."
      continue
    fi
    body="\`main\`'s \`ios-app\` run that stood for this merge ended without \`$job\` too: no macOS runner"
    body+=" took it, and it is not re-run again ([the run](https://github.com/$GH_REPO/actions/runs/$RUN_ID))."
    body+=" A later run of \`main\`, or the next pull request that starts \`ios-app\`, is the first to run"
    body+=" that job on this change."
    body+=$'\n\n'"$told"
    gh pr comment "$pr" --body "$body" < /dev/null
  done <<< "$commits"
done < <(tr ',' '\n' <<< "$JOBS" | sed 's/^ *//; s/ *$//')
