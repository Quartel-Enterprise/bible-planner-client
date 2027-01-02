---
name: create-pr
description: "Create a pull request following all project conventions: ktlint formatting, AI review of the changes with every finding fixed, unit tests, the release notes fragment of a change people notice, Conventional Commits title, description template, assignee, and labels; then add merge-when-green and auto fix the pull request until it merges."
---

# Create PR

This skill formats the code, reviews the changes and fixes what the reviews find, runs the tests,
commits any uncommitted changes, pushes the branch, and opens a pull request with a clear title and
description inferred from the actual changes. Then it adds the `merge-when-green` label and fixes the
pull request's failing checks and review threads until it merges, without asking. It never stops to
ask for a confirmation the steps below don't name, so a session whose person is away (a piece of
[`whatsapp-feedback`](../whatsapp-feedback/SKILL.md)) runs it to the end.

## Step-by-step workflow

### 1. Gather context

Run these in parallel:
- `git status -s` to check for uncommitted changes
- `git diff --stat` to see unstaged changes
- `git log --oneline -1` to get the latest commit
- `git rev-parse --abbrev-ref HEAD` to get the current branch name
- `git log --oneline main..HEAD` to see all commits on this branch
- `git diff main...HEAD --stat` to see total changes vs main

In worktree mode, run every command of this skill against the worktree: `git -C <worktree>`,
`./gradlew -p <worktree>`, `<worktree>/scripts/heavy-check.sh`, `<worktree>/scripts/...`. A command
run in the background doesn't keep a `cd`, so a bare `./gradlew` or `./scripts/...` there runs
against the main checkout instead. The snippets below are written for an in-place task: in worktree
mode, rewrite each path that way, e.g.
`<worktree>/scripts/heavy-check.sh ./gradlew -p <worktree> jvmTest ...` and
`(cd <worktree> && ./scripts/heavy-check.sh ./scripts/readme-hero/generate.sh)`.

### 2. Run ktlint formatter (if needed)

Check whether any `.kt` or `.kts` files are among the changed files gathered in step 1. If none are
present, skip this step entirely.

If there are Kotlin files changed, run from the project root:

```bash
./scripts/ktlint.sh --format
```

This is the ktlint CLI, which is exactly what the `static-analysis` workflow runs in CI. There is no
Gradle ktlint task.

If the command exits with a non-zero code, stop and notify the user:
> "ktlint found issues it couldn't fix automatically. Please review and fix the reported errors, then try again."

Do not proceed until the formatter succeeds.

Formatting rewrites files in place, so re-run `git status -s` afterwards if you need an up-to-date
list of changed files for the steps below.

### 3. Check the current branch

```bash
git branch --show-current
```

Also check the upstream tracking branch:

```bash
git rev-parse --abbrev-ref --symbolic-full-name @{u} 2>/dev/null
```

**If the current branch is `main`**, or it has no type prefix and its upstream tracking branch is
`origin/main`, stop and ask whether the user wants to use the `start-task` skill instead — it's the preferred way to start new
work and will ask whether to use a worktree or work in-place. If they'd rather branch directly here
without going through that flow, continue to step 4 to determine the prefix, then create the branch
in step 5.

**If the current branch is already a feature/fix/enhancement/refactor/chore branch**, take the type
from its prefix and go directly to step 6. Its upstream may well be `origin/main`: that is how
`start-task` creates a branch, until step 12 pushes it.

### 4. Infer the change type

Inspect the uncommitted changes and any commits ahead of origin/main:

```bash
git remote update
git diff HEAD
git log origin/main..HEAD --oneline
```

Pick the `<type>` prefix using the table in [`branch-types.md`](../branch-types.md).

### 5. Create a new branch (if needed)

Derive the branch name from the changes — keep it short, lowercase, hyphen-separated:

```bash
git checkout -b <type>/<short-description>
```

Examples: `fix/whitespace-below-search-bar`, `feature/offline-bible-reading`,
`enhancement/books-screen-filters`, `refactor/release-notes-viewmodel`, `chore/ci-module-graph`.

### 6. Write the release notes fragment (if user-facing)

Before committing, decide whether the person using the app would notice this change, and write its
release notes if they would. The releases publish them and take the version number from them, so
this is the one place a change is told to the people who use the app:
[docs/release-notes.md](../../../docs/release-notes.md) has the format and the rules.

| The change | The fragment |
|---|---|
| The app does something it couldn't (usually a `feature` branch) | A `new` note |
| Something it already did works or looks better (usually `enhancement`) | An `improved` note |
| Something a person could see going wrong is fixed (usually `fix`) | A `fixed` note |
| A refactor, tests, the build, CI, docs, skills, a dependency bump with no visible effect, code no screen reaches yet | None: skip this step |

Go by what the person sees, not by the branch type: a `fix` of a crash nobody could reach has no
note, and a `chore` that makes the app open faster has an `improved` one. When unsure whether a
change is visible, it has no note: an empty "what's new" is better than one about nothing. The kind
is not a matter of tone: only `fixed` notes leave the next version a patch, and one `new` or
`improved` note makes it a minor.

**Run the `release-notes-updater` skill** to write
`release-notes/unreleased/<short-description>.json`, named after the branch's description, with one
note per change the person notices: its `kind`, the `platforms` whose UI the change reaches
(`["all"]`, or some of `android`, `ios`, `mac`, `web`, `windows`) and its `text` in `en`, `pt` and `es`. The
changes inferred in steps 1 and 4 should be enough context: pass them along so the skill doesn't
need to re-run the git commands.

Never add the note to the JSON files under
`feature/release_notes/src/commonMain/bundledFiles/release_notes/`: the release writes
them from the fragments, and a pull request that edits them conflicts with every other one. When
the branch is rebased onto a `main` that still has its notes in those files (a branch from before
the fragments), move them to its fragment.

Then check it:

```bash
node scripts/release/release-notes.mjs check
```

### 7. Verify analytics catalog (feature/enhancement)

Skip this for `fix`, `refactor` and `chore`. For `feature` and `enhancement`, check whether the diff
adds or changes user actions that should be tracked — i.e. it touches
`feature/**/presentation/model/*UiEvent.kt` (new or changed `UiEvent` cases) or other feature
code introducing user-facing interactions.

The compiler already guarantees every `UiEvent` declares an `analytics` decision, so the gap here
is the part the compiler can't see: the **event catalog and constants**. If the diff added
trackable actions, confirm it also updated:

- `docs/analytics/events/<name>.md` (a new event file) and the index table in
  `docs/analytics/README.md`, and
- `AnalyticsEventNames.kt` / `AnalyticsParams.kt` constants for any new event.

If a user-facing feature added trackable actions but none of the above changed, run the
`add-analytics-event` skill before committing, without asking: it decides, per action, whether it is
tracked or deliberately `NotTracked`. Say in one line what it added.

### 8. Write the pull request description

Write the description now, before the review: the reviewers in step 9 don't see this conversation,
so the description is the only place they learn what the change is meant to do. Write it in English,
at a medium level of detail:

- Describe the problem being solved or the feature being added
- Describe the expected behavior, and the edge cases it covers (logged out, free vs Pro, offline,
  another platform…) when they matter
- Mention the affected screens or areas of the app
- Explain the approach taken, and any decision a reviewer could take for a mistake
- Do NOT list every file changed or describe code line by line
- Do NOT include purely internal implementation details (e.g. which class was refactored)
- Keep it to 3–8 sentences or a short bullet list

The same text becomes the pull request body in step 13.

### 9. Review the changes

Skip this step when the user's request says so (e.g. "sem review", "pula a review"), or when every
file the branch changes, as gathered in step 1 (commits ahead of `main` and uncommitted changes
alike), is one of these:

- Markdown (`.md`), skills included
- The release notes: the fragments under `release-notes/unreleased/`, and the bundled files under
  `feature/release_notes/src/commonMain/bundledFiles/release_notes/`
- `version.xcconfig`, the only file a version bump touches
- `gradle/libs.versions.toml`, for a dependency bump with no code changes
- Store metadata under `fastlane/metadata/`

Those changes have no code for the reviews to judge, and the two reviews take minutes. Say in one
line that the review was skipped and why, then go on to step 10.

Two reviews run on the whole change, the commits ahead of `main` and the uncommitted changes alike.
Both start with a fresh context, so they judge the change rather than the conversation that produced
it:

- The `pre-pr-review` skill (from [`Quartel-Enterprise/quare-skills`](https://github.com/Quartel-Enterprise/quare-skills), running `ai-review --provider antigravity --fallback claude --effort high`) looks for correctness bugs and for cleanups of the changed
  code (reuse, simplification, efficiency) using Gemini/Antigravity first and automatically falling back to Claude on quota or errors.
- `review-conventions` checks the change against the docs under `docs/`, the product invariants, and
  the description from step 8.

Mark untracked new files as intended to be added so `git diff` includes them:

```bash
git add -N .
```

Then run the `pre-pr-review` skill (`ai-review --provider antigravity --fallback claude --effort high --base origin/main`, which reviews every commit ahead of `origin/main` plus uncommitted changes and reports all findings by default), and invoke the `review-conventions` skill with the description from step 8 as its argument. Wait for both results before going on.

If neither reports anything, continue to step 10. Otherwise fix every finding of both reviews, the
cleanups and nitpicks too, without asking the user first. Check each one against the code before
changing it: a finding that turns out wrong (the code already handles the case, or the fix would
contradict a doc under `docs/` or a product decision) stays unfixed. A finding that is a bug gets its
regression test, as the "Who writes the unit tests" section of
[docs/ai_agents.md](../../../docs/ai_agents.md#who-writes-the-unit-tests) says. Ask the user only when
a fix needs a product choice nobody wrote down yet, and fix the others meanwhile.

After fixing, run step 2 again if a Kotlin file changed, and update the description from step 8 if
what the branch does changed. Don't run the reviews again unless the user asks. Then show the user,
grouped by review, the findings fixed and the ones left as they are, each with one line on why, and
go on to step 10.

### 10. Run the unit tests (if needed)

If every file the branch changes is Markdown (`.md`), as gathered in step 1 (commits ahead of
`main` and uncommitted changes alike), skip this step. No test can read those files, and the run
takes minutes.

Otherwise, run:

```bash
./scripts/heavy-check.sh ./gradlew jvmTest :koverVerifyCi :verifyNewFilesCoverage --continue
```

`heavy-check.sh` waits until no other heavy build of this Mac is running, in any worktree of this
project or of Blitz Split, in the order they arrived, then runs the command and exits with its code.
Each worktree's Gradle, Kotlin and Kotlin/Native daemons take more memory than the Mac has for two or
three sessions building at once: side by side they swap and a check of minutes takes an hour. Since
the queue may wait longer than the Bash tool's ten minutes, run it with `run_in_background` and let
its completion call you back. Never wait on it in the foreground with a `sleep` loop, never bypass the
queue with `--no-daemon` or `--max-workers`, and never run `./gradlew --stop`: it stops every daemon
of the machine, and the other sessions' builds with them.

It runs every module's `commonTest` and `jvmTest` on the JVM target, and the two coverage rules the `build-and-test` workflow enforces: 80% of the lines for the merged report and for each file the
branch adds (see [docs/code-quality.md](../../../docs/code-quality.md#test-coverage)). If tests fail
or a rule fails, stop and report it: write the missing tests rather than pushing a red branch, through
the `write-tests` skill when the "Who writes the unit tests" table of
[docs/ai_agents.md](../../../docs/ai_agents.md#who-writes-the-unit-tests) says so.

When the branch changes a `.kt` or `.swift` file, `.jscpd.json`, `.jscpd-baseline.json`,
`scripts/cpd.sh` or a workflow that uses `Quartel-Enterprise/copied-code-check`, also run the check of the `duplication` workflow:

```bash
./scripts/cpd.sh
```

It fails on copied code `.jscpd-baseline.json` doesn't list, and lists both copies with their
lines: extract the copied code into one place the callers share (see "Enforcement" in
[docs/architecture/dry.md](../../../docs/architecture/dry.md#enforcement)). When it fails because the
branch removed copied code, or moved a file that has some, run `./scripts/cpd.sh --update-baseline`
and commit the baseline. A file renamed with its copied code counts as new copied code: extract it
before renaming, or ask the user. Never pass `--allow-new` to get past the check without asking the
user.

#### The README's image

`README.md` opens with an image of the reading plan of the sample reading on Android, the iPhone, the
Mac, Windows and the web, and of its reading of the day on the two watches (see
[The README image](../../../docs/store-listing-screenshots.md#the-readme-image)). Once the tests
pass, decide whether the branch visibly changes something that image shows (the reading plan screen,
a watch's Today, the theme, the bottom bar or sidebar around it, the sample reading). If it does,
refresh it in this same pull request:

```bash
./scripts/heavy-check.sh ./scripts/readme-hero/generate.sh
```

`generate.sh` draws the image only when `build/outputs/readme-hero/` holds the captures of all six
platforms, and a fresh worktree has none. So capture only the platforms the change reaches
(`READMEHERO_CAPTURES=android,web`) only when this checkout already has the others' captures from
the current `main`; otherwise capture all six, as above. The Windows app's captures are versioned, since no
Mac can make them: when the change reaches its plan, make them again on Windows with
`scripts/readme-hero/capture-windows.ps1`, or say in the description that they are owed.

Either way, add one line to the description of step 8 saying which: "The README's image is
refreshed (Android, web)" or "The README's image doesn't show this change".

Skip the refresh when the task's brief says another session refreshes the README at the end, as
[`whatsapp-feedback`](../whatsapp-feedback/SKILL.md) does for its pieces: then write in the
description only whether the change shows in the image, and on which platforms, so that session
knows. That line is required: without it, nothing records that a refresh is still owed if that
session never reaches its end.

The images change on every run, so two open pull requests that both refresh them conflict once one
merges: take `main`'s copies and capture again ("Resolving a conflict with `main`" in step 14).

### 11. Commit all uncommitted changes

If the `release-notes-updater` skill was run in step 6, show the user the fragment it wrote, then go
on without waiting: a note to change is fixed in a later push, as any review fix.

Stage everything (including the release notes fragment) and create a single commit:

```bash
git add -A
git commit -m "<type>: <short description>"
```

The commit message must:
- Start with the type prefix (`fix:`, `feature:`, `enhancement:`, `refactor:`, `chore:`)
- Be concise and in the imperative form (e.g. "fix: remove extra whitespace below search bar")
- Not exceed 72 characters

If there are no uncommitted changes (the user already committed everything), skip this step.

### 12. Push the branch

```bash
git push -u origin HEAD
```

If the push is rejected for lack of access, stop and tell the user. Never force push.

Then push the agent memories, so the code review on GitHub, which runs when the pull request opens,
already sees the ones written during this task:

```bash
./scripts/sync-agent-memory.sh "Update memories for <branch>"
```

A sync that fails (offline, no access, a rebase conflict) doesn't block the pull request: tell the
user and go on.

### 13. Create the pull request

Check first that the branch has no open pull request yet:

```bash
gh pr view --json number,state,url 2>/dev/null
```

If one is open (a second run of this skill, after fixes or a README refresh), don't create a
duplicate: update its body with `gh pr edit --body` if the description changed, tell the user its
URL, and go on to step 14 with that pull request. Otherwise:

```bash
gh pr create \
  --base main \
  --title "<type>: <short description>" \
  --body "<description>" \
  --assignee @me \
  --label "<label>"
```

Take the label from the table in [`branch-types.md`](../branch-types.md). `chore` has no label:
drop the `--label` flag for it.

Also pass `--label run-ui-tests` when the branch changes a screen or the navigation of the Android
app, the end-to-end flows or the UI test infrastructure. The flows drive the Android app alone, so a
screen changed only on iOS, macOS, the web, Windows or a watch gets no label. The UI tests don't run
on every pull request (see [docs/ci.md](../../../docs/ci.md#tests-off-the-pull-request-path)): with
the label they run on every push, and `merge-when-green` waits for them.

Pass `--label run-apple-builds` only when nothing but a Mac can check the change, and say in the
final report that you did. The macOS jobs of `ios-app` (`xcode-build`, `macos-app`, `watch-app`)
don't run on a pull request without it (see [docs/ci.md](../../../docs/ci.md#ios-app-build)):
`main`'s run builds the merged change, and a break there costs one more pull request. With the label
the pull request waits for GitHub's few macOS runners on every push, often for an hour or more, and
takes them from `main`'s run, which is the wait the label exists to avoid. So it is never a default,
and not for a change to Swift or Kotlin that both apps compile, however large. It is for:

- a bump of Kotlin, of the Xcode the jobs select or of a Swift package;
- a change to `ios-app.yml`, its actions or its scripts, or to the Xcode project's targets and build
  phases;
- code that only one Apple target compiles and no local build covered: a `macosMain` or `iosMain`
  source set, the watch app, Swift under an `#if os(…)`.

When you built the Apple app the change touches on this Mac, that build already checked it: leave the
label out.

If `gh` is not installed, ask the user before installing it (`brew install gh`, then
`gh auth status || gh auth login`).

**Title:** Same format as the commit message — type prefix + short imperative description.

**Description:** The one written in step 8, updated if the review fixes changed what the branch
does.

## Example

Given uncommitted changes that remove a `navigationBarsPadding()` modifier from a top bar:

- **Branch:** `fix/extra-whitespace-below-search-bar`
- **Commit:** `fix: remove extra whitespace below search bar on books screen`
- **PR title:** `fix: remove extra whitespace below search bar on books screen`
- **PR description:**
  > The books screen had extra whitespace appearing below the search bar due to `navigationBarsPadding()` being applied to the top bar instead of the screen content. This modifier adds padding matching the system navigation bar height, which caused the top bar surface to grow downward unnecessarily. Removed the modifier from the top bar to fix the layout.

### 14. Merge when green and auto fix

Right after the pull request is created, without asking, add the `merge-when-green` label and turn on
auto fix: from then on the pull request is this session's to drive until it merges, fixing failing
checks, review threads and conflicts with `main` as they show up. The label merges it (see
[docs/ci.md](../../../docs/ci.md#merge-when-green)), unless the user asked to merge right away (e.g.
"mergeia agora"): then merge directly, as below. Skip this step only when the user's request said not
to merge (e.g. "só abre o PR"), and stop after step 13.

```bash
gh pr edit --add-label merge-when-green
```

The workflow squash merges the pull request once every check on its head commit has passed and
every review conversation is resolved, including the checks of the fix commit the opening
`ai-review` pushes. The macOS jobs of `ios-app` are skipped unless the pull request is labeled
`run-apple-builds`, and with that label the workflow waits for them like any other check: don't merge
past one by hand. The label is this project's merge, not GitHub's
auto-merge: don't call `set_auto_merge` or `gh pr merge --auto`. That merge happens minutes later, so
wait for it without blocking the turn, in one of the three ways below. Before ending the turn, tell
the user the label and the wait are on, and that the task gets cleaned up once the merge happens.

- **With the `ccd_pr` tools** (a session in the Claude desktop app), turn on the app's Auto-fix.
  Call `get_status`; if it doesn't report this pull request, bind it with `bind_pr` and its URL.
  Then call `set_monitor` with `auto_fix: true` and the URL: opening the pull request through this
  skill is the user's request for that switch, so don't ask. The app wakes the session with a
  `<ci-monitor-event>` on a failed check, a conflict with `main` and every new comment, the one
  `merge-when-green` leaves when it removes its label included (outcome 3). It sends none on a
  merge, a close, a cancelled check or a check stuck pending, so also run the loop below with
  `autofix=1`: it then reads only the pull request's state and label, not its checks, and exits on a
  merge (0), a close (1) or after two hours (4). If it already exited when a fix is pushed, start it
  again. Handle each event as the outcomes below say, with the loop's filter: a failed
  `review-gate` check is the hold for the review's open threads, not a failure, and a cancelled
  `merge-when-green` run was only replaced by a newer one. A review comment that arrives while the
  label is still on is one of the opening `ai-review`'s threads: it is outcome 3's work, which
  `merge-when-green` starts once every check has passed. Do it then, or sooner when a failed check
  or a conflict already has the session pushing ("Push once per round" below), never twice.
  Diagnose an event with `get_status` or that one look; don't poll the checks yourself. Once an
  outcome says to stop, later events don't start the fixes of that blocker again: stay quiet until
  the user answers or something new shows up. Once the pull request merges or closes, or the user
  says to stop, turn Auto-fix off (`set_monitor` with `auto_fix: false`) before going on with
  outcome 0 or 1.

  The app turns Auto-fix on only for a pull request it is sure this session opened, and may refuse
  one it isn't (e.g. one opened from a worktree the session didn't start in). Then tell the user
  they can turn it on from the PR bar themselves, and wait with the loop below, `autofix=0`. If they
  do, the first `<ci-monitor-event>` says so: stop that loop (`TaskStop`) and start it again with
  `autofix=1`, so only the app's events drive the fixes.
- **With the `subscribe_pr_activity` tool** (a Claude Code cloud session), call it for the pull
  request and end the turn: check results, reviews and comments wake the session as PR events.
  Handle each event as the outcomes below say, with the loop's filter. Call
  `unsubscribe_pr_activity` once the pull request merges or closes, or the user says to stop.
- **Without either**, run the loop with `autofix=0`.

Run the loop with the Bash tool's `run_in_background`, which calls you back when it exits. Its `$pr`
lives only in that call: the snippets after it write `<number>`, the pull request's number, typed
out in each call.

```bash
pr=$(gh pr view --json number -q .number)
autofix=0 # 1 while the app's Auto-fix reports the checks and the label's removal
for _ in $(seq 120); do
  # A failed read (network, rate limit) is no answer: keep waiting.
  case $(gh pr view "$pr" --json state,labels -q '.state + " " + ([.labels[].name] | join(","))' \
    || echo ERROR) in
    MERGED*) exit 0 ;;
    CLOSED*) exit 1 ;;
    ERROR | *merge-when-green*) ;;
    *) [ "$autofix" = 1 ] || exit 3 ;;
  esac
  if [ "$autofix" = 0 ]; then
    # What merge-when-green.yml doesn't take for a failure either: a failed review-gate check is the
    # gate holding the checks for the review's open threads. merge-when-green's own runs don't count,
    # but only when cancelled (a newer run replaced it): its failure is a missing token or a merge
    # GitHub refused (a conflict with main), which keeps the label and leaves no comment. A macOS job
    # of ios-app, which only a pull request labeled run-apple-builds runs, cancelled without a runner
    # is one none took: rerun-unassigned-jobs.yml runs it again. One cancelled on a runner (its
    # timeout, a person) still counts, and so does one whose runner can't be read.
    gh pr checks "$pr" --json name,workflow,bucket,link -q '.[]
      | select(.bucket == "fail" or .bucket == "cancel")
      | select(((.name | startswith("review-gate")) and .bucket == "fail") | not)
      | select((.workflow == "merge-when-green" and .bucket == "cancel") | not)
      | "\(.bucket) \(.workflow) \(.name) \(.link)"' 2>/dev/null | {
      while read -r bucket workflow name link; do
        case "$bucket $workflow $name" in
          "cancel ios-app xcode-build" | "cancel ios-app macos-app" | "cancel ios-app watch-app")
            runner=$(gh api "repos/{owner}/{repo}/actions/jobs/${link##*/}" -q '.runner_name // ""' 2>/dev/null || echo unknown)
            [ -z "$runner" ] && continue
            ;;
        esac
        exit 2
      done
    } || exit 2
  fi
  sleep 60
done
exit 4
```

Every fix below goes the same way, without asking: pull first, before any local commit
(`git pull --ff-only`: the opening `ai-review` may have pushed its fix commit), fix, run step 2
again if a Kotlin file changed and step 10 for the code the fix touches, refresh the README's image
again if the fix changes what it shows (step 10's last part), commit it with step 11's message
rules, push (step 12), and wait again as above. Never amend, rebase or force push what is already on
`origin`, and never skip, disable or loosen a test or a check to get it green.

Push once per round. A push cancels the checks in flight and starts every one of them again, the
UI tests on the emulators included, which are the ones a pull request waits longest for. So before
fixing what woke the session, take one look at everything else the pull request is waiting on, and
put it all in the same push:

```bash
gh pr checks <number>                               # every failed check, not only the one reported
gh pr view <number> --json mergeable -q .mergeable  # CONFLICTING, MERGEABLE, or UNKNOWN for now
```

- **`CONFLICTING`:** merge `main` in as "Resolving a conflict with `main`" below says, in the
  same push. **`UNKNOWN`** means GitHub is still working it out, as it does right
  after `main` moves or a push: ask again after a few seconds before deciding.
- **Unresolved threads** (outcome 3's query): fix or answer them in the same push too, then resolve
  each one as outcome 3 says, and add the label again only if it was removed.
- **Checks still pending:** don't wait for them. Prepare the fix, then read the checks once more
  right before pushing: one that failed meanwhile gets its fix in the same push.

When the loop exits, or a PR event or `<ci-monitor-event>` says the same:

- **0, merged:** run the `finish-task` skill right away, as after a direct merge below.
- **2, a check failed or was cancelled:** see which one (`gh pr checks <pr>`).
  - `merge-when-green` failed: read its run (`gh run view <run> --log-failed`). Its merge step
    fails without removing the label or commenting, so this is where a refused merge shows up:
    - The `MERGE_WHEN_GREEN_TOKEN` secret is missing or expired: remove the label
      (`gh pr edit --remove-label merge-when-green`), tell the user, and merge directly as below.
    - A conflict with `main` (`gh pr view <pr> --json mergeable` says `CONFLICTING`): resolve it as
      in "Resolving a conflict with `main`" below. The label is still on, so the green checks of the
      merge commit merge the pull request.
    - "The base branch policy prohibits the merge" on a pull request that meets every rule and changes a
      workflow `main` changed too: the token lacks the Workflows permission (see
      [docs/ci.md](../../../docs/ci.md#merge-when-green)). Tell the user to add it, and merge
      `origin/main` into the branch meanwhile, as in "Resolving a conflict with `main`" below: the
      branch then has the merged workflow, which the token can merge.
    - GitHub refused the merge for another reason: tell the user what the run says, and stop.
  - `xcode-build`, `macos-app` or `watch-app` cancelled with no step run, on a pull request labeled
    `run-apple-builds`: no macOS runner took it (see
    [docs/ci.md](../../../docs/ci.md#macos-runners)). Don't re-run it by hand yet:
    `rerun-unassigned-jobs` does, twice. Wait again as above.
  - Any other check: read its failed log (`gh run view <run> --log-failed`), reproduce the failure
    locally on the failing module or task alone, through `heavy-check.sh` (`:<module>:jvmTest`, the
    failing `compileKotlin*` or `lintDebug` task, a UI test on the task's emulator as
    [`task-emulator.md`](../task-emulator.md) says), and fix it as above; the label stays on, so the
    green checks of the fix commit merge the pull request. When the failure isn't the branch's (the runner, the network, an
    emulator that didn't boot, a cancelled run), re-run it once (`gh run rerun <run> --failed`) and
    wait again instead. Report it and stop, with the label still on, when it can't be reproduced,
    needs a product choice nobody wrote down yet, or the same check still fails after two fixes.
- **3, label removed:** `merge-when-green` removes its label with a comment saying why. Read its
  latest comment (`gh pr view <pr> --comments`):
  - **Unresolved review conversations**, often `ai-review` findings, after every check passed
    or was held. List them:

    ```bash
    gh api graphql -F pr=<number> -F owner='{owner}' -F repo='{repo}' -f query='
      query($owner: String!, $repo: String!, $pr: Int!) {
        repository(owner: $owner, name: $repo) {
          pullRequest(number: $pr) {
            reviewThreads(first: 100) {
              nodes { isResolved path comments(first: 1) { nodes { body } } }
            }
          }
        }
      }' -q '.data.repository.pullRequest.reviewThreads.nodes[]
        | select(.isResolved | not) | {path, body: .comments.nodes[0].body}'
    ```

    For each one, without asking, fix it as above (checking it against the code first, as in step
    9) or reply with why the code stays as it is. Fix them all before pushing, in one push, then
    resolve each one on GitHub and add the label again. With no push, the held checks don't run
    again by themselves: the label's own run re-runs them (see
    [docs/ci.md](../../../docs/ci.md#unresolved-conversations)). Show the user what was fixed and
    what was answered, then wait again as above, even when no fix was pushed.
  - **A `review-gate` check failed without holding anything**: tell the user what the comment and
    the `merge-when-green` run say, and stop.
  - **No such comment:** someone removed the label by hand. Tell the user and stop.
- **1, closed without merging:** tell the user and stop.
- **4, still open after two hours:** first read `gh pr view <number> --json mergeable`: a pull
  request that conflicts with `main` runs no workflow at all, so on `CONFLICTING` resolve it as
  "Resolving a conflict with `main`" below says and start the loop again instead of stopping.
  Otherwise a check is stuck pending, or no workflow completion is left to start
  `merge-when-green`. Report the pending checks (`gh pr checks <pr>`) and stop; the label
  stays on. With Auto-fix on, a cancelled check also shows up only here: re-run it once
  (`gh run rerun <run> --failed`) and start the loop again instead of stopping. So does, with
  Auto-fix on or off, a macOS job of `ios-app` no runner took after `rerun-unassigned-jobs` used its
  two re-runs up: the loop never takes it for a failure, so re-run it once here. After
  a second two hours with the job still without a runner, tell the user, and ask whether to take the
  `run-apple-builds` label off and merge `origin/main` into the branch: the new head's run skips the
  macOS jobs, so the pull request merges and the build is left to `main`'s run. Taking the label off
  without a push merges nothing, since the cancelled checks stay on the head commit.

Resolving a conflict with `main`, whether `<ci-monitor-event>`, `mergeable` or a failed
`merge-when-green` run reported it: merge `origin/main` into the branch (a merge commit, never a
rebase), resolve the conflicts keeping what both sides meant, then push as above, and add the label
again only if it was removed. The README's two images can't be merged: when they conflict, take
`main`'s copies (`git checkout --theirs` during the merge), finish the merge, and capture them again
(`generate.sh`). Ask the user only when a conflict needs a product choice nobody wrote down yet.

To merge directly, first wait for the opening `ai-review` run: it may push a commit of its fixes to
the branch (see [docs/ci.md](../../../docs/ci.md#fixes-and-the-review-gate)), and a merge before it
ends would leave them out. Then wait for the required checks, of the fix commit when there is one,
and merge:

```bash
sha=$(gh pr view --json headRefOid -q .headRefOid)
for _ in $(seq 20); do
  run=$(gh run list --workflow ai-review.yml --commit "$sha" --json databaseId -q '.[0].databaseId')
  [ -n "$run" ] && break
  sleep 3
done
[ -z "$run" ] || gh run watch "$run" --interval 30 > /dev/null || true
for _ in $(seq 40); do
  [ "$(gh pr checks --required --json name -q '[.[].name | select(. == "check-translations" or . == "duplication")] | unique | length' 2>/dev/null)" = 2 ] && break
  sleep 3
done
gh pr checks --watch --required --interval 5
gh pr merge --squash
```

A ruleset on `main` requires the `check-translations` and `duplication` status checks and every
review conversation resolved, so `gh pr merge` refuses to merge until all of them hold ("the base
branch policy prohibits the merge"). An unresolved `ai-review` finding has to be fixed or
answered, then resolved, before the merge goes through. Right after the push, GitHub hasn't
registered the checks yet and `gh pr checks` fails with "no checks reported", so the loop first waits
up to two minutes for both to show up. If they never do, check the workflow runs with `gh run list
--branch <branch>` and tell the user instead of merging. Never bypass a rule with `--admin`. If a
required check fails, fix it as in the auto fix above, then watch again here. If the merge fails for
another reason (e.g. a conflict with `main`), notify the user and stop. Don't pass `--delete-branch`:
in worktree mode it would try to check out `main` inside the worktree, and the repository deletes
head branches on merge anyway.

Once the squash merge succeeds, immediately run the `finish-task` skill in the same turn; don't
wait for the user to ask for it. Opening the pull request through this skill is also the request to
merge it and clean up the task, unless the user said not to merge. `finish-task` handles both
worktree and in-place tasks and checks the merge before removing the branch (and the worktree and
the emulator, if there are any), so don't duplicate its logic here.

## Edge cases

- If `./scripts/ktlint.sh --format` fails, stop immediately — do not commit or push. The remaining
  errors are ones ktlint cannot autocorrect (e.g. custom `quare:*` rules), so they
  must be fixed by hand
- If there is nothing to commit and the branch is already pushed, still write the description and
  run the reviews (steps 8 and 9), then go directly to PR creation
- If the branch already has an open PR, don't create a duplicate: update its description and go on
  with step 14, as step 13 says
- Always target `main` as the base branch for the PR
- Never force push, and never rewrite commits that are already on `origin`
- The release notes fragment (step 6) is included in the same commit as the rest of the changes — do
  not create a separate commit for it
