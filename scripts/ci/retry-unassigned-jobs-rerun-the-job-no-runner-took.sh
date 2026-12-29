#!/usr/bin/env bash
#
# Re-run the job no runner took. Run on a schedule by .github/workflows/retry-unassigned-jobs.yml.
# GitHub hands out fewer macOS runners than ios-app asks for (docs/ci.md, "The macOS queue"): a job
# waits 15 minutes for one and is cancelled. rerun-unassigned-jobs.yml re-runs it at once, twice, into
# the same queue, and a pull request merge-when-green can't merge without the job (docs/ci.md, "A
# macOS job no runner took") then waited for someone to press "Re-run failed jobs". This presses it,
# later, when the runners are free.
#
# A pull request is retried when all of this holds:
#
#   waiting   it is open and labeled merge-when-green: someone reads its checks.
#   settled   the newest ios-app run of its head completed SETTLED_MINUTES ago or more, so
#             rerun-unassigned-jobs.yml had its turn and left the run as it is.
#   untaken   every job of the run's last attempt that didn't pass was cancelled without a runner,
#             with GitHub's "not acquired by Runner" annotation. A job that failed on a runner is
#             never re-run from here: its failure is the pull request's to fix.
#
# And only while the macOS queue is quiet: no macOS job waits for a runner, and the jobs of a re-run
# fit in the FREE_RUNNERS that aren't running one. A re-run that joins a queue takes a runner from a
# newer push and is cancelled 15 minutes later all the same. The queue is the organization's, so the
# jobs of every repository of QUEUE_REPOS count.
#
# Environment: GH_REPO, GH_TOKEN (GITHUB_TOKEN: actions write, checks and pull requests read),
# QUEUE_REPOS, the repositories that share the macOS runners, this one included, separated by spaces
# (the others have to be public, for this repository's token to read their runs), and NOW, the time
# in seconds since the epoch, which only the tests set.
#
set -euo pipefail

SETTLED_MINUTES=10
# GitHub hands out about three macOS runners (docs/ci.md, "The macOS queue"): one stays for a push.
FREE_RUNNERS=2
MACOS_LABEL='^(macos|xcode)-'

now=${NOW:-$(date -u +%s)}

# Prints "<jobs> <names>" for a run whose last attempt ended with jobs no runner took and nothing
# else that didn't pass, and nothing otherwise. A request that fails returns 1: bash drops -e inside
# $(…), and an empty answer would read as "nothing to retry".
untaken_jobs() {
  local run_id=$1 attempt=$2 unpassed id name runner conclusion found names="" count=0
  # Each job as the newest attempt that ran it left it: one that failed on a runner earlier and that
  # the last attempt didn't run again (someone re-ran another job alone) is still a failure.
  unpassed=$(ATTEMPT=$attempt gh api --paginate "repos/$GH_REPO/actions/runs/$run_id/attempts/$attempt/jobs?per_page=100" \
    --jq '[.jobs[] | select(.run_attempt <= (env.ATTEMPT | tonumber))] | group_by(.name) | map(max_by(.run_attempt))[]
      | select(.conclusion != "success" and .conclusion != "skipped")
      | "\(.id) \(.conclusion // "none") \(if (.runner_name // "") == "" then "-" else "taken" end) \(.name)"') || return 1
  while read -r id conclusion runner name; do
    [ -z "$id" ] && continue
    if [ "$conclusion" != cancelled ] || [ "$runner" != - ]; then
      return 0
    fi
    found=$(gh api "repos/$GH_REPO/check-runs/$id/annotations" \
      --jq 'any(.[]; (.message // "") | test("not acquired by Runner"))') || return 1
    if [ "$found" != true ]; then
      return 0
    fi
    names+="${names:+, }$name"
    count=$((count + 1))
  done <<< "$unpassed"
  if [ "$count" -gt 0 ]; then
    echo "$count $names"
  fi
}

# Prints the status of every macOS job of a repository that waits for a runner or runs, one a line.
macos_jobs_in_the_queue() {
  local repo=$1 status ids id
  ids=$(for status in queued in_progress; do
    gh api --paginate "repos/$repo/actions/runs?status=$status&per_page=100" --jq '.workflow_runs[].id' || exit 1
  done) || return 1
  while read -r id; do
    [ -z "$id" ] && continue
    LABEL=$MACOS_LABEL gh api --paginate "repos/$repo/actions/runs/$id/jobs?per_page=100" \
      --jq '.jobs[] | select(.status == "queued" or .status == "in_progress")
        | select(any(.labels[]?; test(env.LABEL))) | .status' || return 1
  done <<< "$(sort -u <<< "$ids")"
}

# Whether a pull request is still open, labeled and at this head: the pass read it a while ago.
# Returns 1 when it moved on, and 2 when GitHub didn't say.
still_waits() {
  local as_it_is
  as_it_is=$(gh api "repos/$GH_REPO/pulls/$1" \
    --jq '"\(.state) \(.head.sha) \(any(.labels[]; .name == "merge-when-green"))"') || return 2
  [ "$as_it_is" = "open $2 true" ]
}

pull_requests=$(gh pr list --state open --label merge-when-green --limit 100 --json number,headRefOid \
  --jq 'sort_by(.number)[] | "\(.number) \(.headRefOid)"')

# One line a pull request to retry: "<pull request> <head> <run> <jobs> <names>".
retries=""
while read -r pr sha; do
  [ -z "$pr" ] && continue
  # The newest run: a pull request marked ready for review or reopened gets another one of the same commit.
  run=$(gh api "repos/$GH_REPO/actions/runs?head_sha=$sha&event=pull_request&per_page=100" \
    | jq -c '[.workflow_runs[] | select(.path == ".github/workflows/ios-app.yml")] | sort_by(.created_at, .id) | last // empty')
  # A run that passed has no job to retry, and neither has one still going.
  if [ -z "$run" ] || [ "$(jq -r '.status == "completed" and .conclusion != "success"' <<< "$run")" != true ]; then
    continue
  fi
  run_id=$(jq -r .id <<< "$run")
  if [ "$((now - $(jq -r '.updated_at | fromdate' <<< "$run")))" -lt "$((SETTLED_MINUTES * 60))" ]; then
    echo "#$pr: run $run_id ended less than $SETTLED_MINUTES minutes ago: left to rerun-unassigned-jobs for now."
    continue
  fi
  untaken=$(untaken_jobs "$run_id" "$(jq -r .run_attempt <<< "$run")")
  if [ -z "$untaken" ]; then
    continue
  fi
  retries+="$pr $sha $run_id $untaken"$'\n'
done <<< "$pull_requests"

if [ -z "$retries" ]; then
  echo "No pull request labeled merge-when-green waits for a job no runner took."
  exit 0
fi

# This repository's queue has to be read. Another's that can't be (made private, renamed, a refused
# token) is left out with a warning, rather than stopping every retry from then on.
queue=""
for repo in $QUEUE_REPOS; do
  if of_the_repo=$(macos_jobs_in_the_queue "$repo"); then
    queue+=$of_the_repo$'\n'
  elif [ "$repo" = "$GH_REPO" ]; then
    exit 1
  else
    echo "::warning::The macOS queue of $repo could not be read: its jobs are not counted."
  fi
done
waiting=$(grep -c -x queued <<< "$queue" || true)
busy=$(grep -c -x in_progress <<< "$queue" || true)
if [ "$waiting" -gt 0 ]; then
  echo "::notice::$waiting macOS job(s) wait for a runner: nothing re-run until the queue is quiet."
  exit 0
fi

while read -r pr sha run_id jobs names; do
  [ -z "$pr" ] && continue
  # A run with more jobs than free runners is still re-run when no macOS job runs at all: it would
  # never fit otherwise.
  if [ "$busy" -gt 0 ] && [ "$((busy + jobs))" -gt "$FREE_RUNNERS" ]; then
    echo "::notice::#$pr waits for $names, but $busy macOS job(s) run or were re-run: left for the next time."
    continue
  fi
  # Read again right before the re-run: a push since the pass began started a newer run in the same
  # concurrency group, which a re-run of this one would cancel, and nothing reads the checks of a
  # pull request that merged, closed or lost its label. A push in the second or two after this still
  # loses its run to the re-run, as in rerun-unassigned-jobs.yml.
  moved=0
  still_waits "$pr" "$sha" || moved=$?
  if [ "$moved" -eq 2 ]; then
    echo "::warning::#$pr could not be read again: not re-run."
    continue
  elif [ "$moved" -ne 0 ]; then
    echo "#$pr is no longer open, labeled and at $sha: not re-run."
    continue
  fi
  echo "::notice::No runner took $names of #$pr and the macOS queue is quiet: re-running the failed jobs of run $run_id."
  # A run that can't be re-run (one that just was, by hand) doesn't keep the others back.
  if gh run rerun "$run_id" --failed; then
    busy=$((busy + jobs))
  else
    echo "::warning::Run $run_id of #$pr could not be re-run."
  fi
done <<< "$retries"
