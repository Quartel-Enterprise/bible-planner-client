# CI

## Gradle cache

[`.github/actions/gradle`](../.github/actions/gradle/action.yml) sets up JDK 21 and
`gradle/actions/setup-gradle`. Every Gradle job goes through it, and it decides who may write to the
repository's 10 GB cache budget:

- **`main`** always writes. Every pull request restores from those entries.
- **`GRADLE_CACHE_WRITE_ON_PULL_REQUESTS=true`** lets a job write on a pull request too, scoped to
  that pull request's ref, so the next push compiles only what changed. The job on the critical
  path sets it: `build`. `unit-tests` stays read-only and restores `main`'s entry. The jobs of
  `ui-tests` set it too until they moved off the pull request path (see
  [Tests off the pull request path](#tests-off-the-pull-request-path)); on a pull request they now
  only read.
- **`GRADLE_CACHE_READ_ONLY=true`** never writes, even on `main`. It is for jobs that barely use
  Gradle (`module-graph`) or that are expected to end before the longest one (`watchos`, which
  compiles [the Apple Watch app](architecture/watchos-app.md)'s Kotlin from scratch on Linux, on every
  pull request; give it an entry on `main` if it becomes the job they wait for): their entries would take
  up the budget, and since setup-gradle falls back to the most recent entry of any job, another
  job could restore one of them instead of a useful one.

On a pull request, every job except the read-only ones restores only its own entry. Without that,
the fallback picks the newest entry of any job: `unit-tests` on #464 restored the one `ktlint` had
saved on `main`, which holds little more than the ruleset jar, and ran all 1227 of its tasks with
no cache hit. On `main` the fallback stays on, so a new job's first run starts from another job's
entry instead of from nothing.

`cleanup-pr-caches` keeps a pull request's entries within what its latest push uses, and deletes
them all when it closes. Every push saves a new transforms and build cache bundle per writer job,
hundreds of MB each, that the next push no longer needs, since it restores the newest home entry of
its job and that one names the newest bundles; before this, three pushes of one pull request held
12.5 GB of the budget and had pushed out `main`'s entries for `build`, the `android` shards and
`ios`, so every new pull request started cold. Once the writer workflow of a push (`build-and-test`) has succeeded,
the `prune` job runs [`scripts/prune_pr_caches.sh`](../scripts/prune_pr_caches.sh) with the time
that push's runs started; the rule, what stays and what goes and the cases it cannot tell apart, is
in the script's header. It can be tried by hand without deleting anything:

```bash
./scripts/prune_pr_caches.sh --dry-run refs/pull/585/merge 2026-10-11T12:57:50Z
```

When the pull request closes, the `cleanup` job cancels its runs that are still going and waits
for them, since a cancelled job still saves its cache in the post step, and then runs the script
with `--closed`, which deletes the entries of every closed pull request.

`./.github/actions/gradle` sets `GRADLE_BUILD_ACTION_CACHE_KEY_PREFIX` for the whole job, which
setup-gradle puts in front of every home entry's key. Bumping it (`v2-` since 2026-12-02) makes every
job start from an empty Gradle home once, for a cache that went bad: after #778, `main`'s homes made
every JVM job fail with "Could not find foundation-desktop-1.12.2.jar" and other Compose desktop and
Koin jars, without asking Maven Central, which serves them. The bundles are found through a home
entry, so a new home starts them over too. `scripts/prune_pr_caches.sh` strips the prefix before it
reads a key.

A bump clears the bad homes only once. setup-gradle saves a job's home even when the job failed, so
a job that fails with "Could not find" keeps saving the home that makes it fail: the `desktop` job of
`ui-tests` (since removed, with the shared Compose UI tests it ran) did from the run of #781 on, after
Maven Central answered 404 for `kotlin-stdlib:2.4.10`. It got out by retrying once with
`--refresh-dependencies` when its run failed with "Could not find" and no test failed, which makes
Gradle ask the repositories again and saves a healthy home. Add such a retry before bumping the prefix
again if another job gets stuck the same way.

The `GRADLE_ENCRYPTION_KEY` secret encrypts the configuration cache. Without it the configuration
cache is dropped between runs and every job configures the build from scratch.

R8 takes about two thirds of the `build` job and reruns whenever its inputs change. Only a build
signed with the release keystore (the release workflow's, or the watch's from `build_wear`) embeds
the commit and a Crashlytics mapping file id and uploads its mapping file. Every other release build leaves both out:
the id is random per build and the commit changes on every run, so either would keep R8 from ever
coming from the cache, even for a pull request that doesn't touch the app's code.

The ktlint job uses the action from ktlint-rules and needs no Gradle: it caches the ktlint CLI and
the ruleset jar, each keyed by its own version.

### Downloads

A job downloads whatever its restored home lacks, and on a pull request many jobs restore a home
that lacks a lot. `main`'s pushes save about 5 GB per merge (`build`, `unit-tests`, `react`,
`xcode-build`, `macos-app`, the konan and SwiftPM caches) into the 10 GB budget, which evicts the
least recently used entries first: the homes of the `ui-tests` jobs (and, before they were removed, the
screenshot workflows'), which `main` only saves from the nightly schedule, are
gone by the next merges. Those jobs then start from no home at all, or from the nightly's home of an
older `main` commit: the morning after the Gradle 9.9.3 bump (#965), `verify` on #964 restored the
home of 832b0fa, from before it, and downloaded the Gradle distribution, `kotlin-dsl` 6.7.13 and its
Kotlin 2.4.21 classpath again. A dependency bump does the same to every job until `main` saves new
homes. Caching cannot rule this out within the budget, so Gradle's dependency, plugin and wrapper
downloads are made to survive the repositories' hiccups instead. Kotlin/Native's toolchain downloads
(`~/.konan`) don't go through Gradle's repositories and aren't covered:

- **429 and 5xx.** Gradle retries an HTTP 408, 429, 5xx or a connection error, but by default three
  times over 3 s, shorter than Maven Central's rate limit lasts: #966's `verify` failed on
  "Received status code 429" for a jar of `org.jetbrains.kotlin.plugin.compose`. On CI,
  `./.github/actions/gradle` appends `org.gradle.internal.repository.max.tentatives=6` and
  `initial.backoff=2000` to `~/.gradle/gradle.properties`, which waits 2, 4, 8, 16 and 32 s. Local
  builds keep Gradle's default, so an offline laptop fails as fast as before. (Gradle 9.9.3 reads
  these names when it resolves dependencies and plugins. The similar
  `org.gradle.internal.network.retry.*` only retries publishing, and the
  `org.gradle.internal.repository.max.retries` of some guides doesn't exist.) A 429 still fails the
  build once the retries run out: Gradle disables a repository that keeps failing and never moves on
  to the next one. The wrapper retries the distribution download 3 times too (`retries=3` and
  `retryBackOffMs=2000` in `gradle-wrapper.properties`). `./gradlew wrapper` keeps both when a bump
  rewrites that file: since Gradle 9.9 the task carries the wrapper's existing settings over.
- **Spurious 404.** Maven Central sometimes answers 404 for artifacts it serves, which Gradle takes as
  "not there" and never retries: #966's `build` and `react` failed on "Could not find
  org.jetbrains.kotlin:kotlin-stdlib:2.4.21", and the `desktop` job above on `kotlin-stdlib:2.4.10`.
  Every repository list has Google's mirror of Maven Central
  (`maven-central.storage-download.googleapis.com`): right after `mavenCentral()` for dependencies,
  and after `gradlePluginPortal()` for plugins, so a plugin only the Portal serves never waits on the
  mirror. Gradle asks the mirror when the repositories before it answer 404 for a module's POM.
  `build-logic` declares its repositories once, in its `settings.gradle.kts`. A jar that 404s after
  its POM came from Central still fails, since Gradle takes a module's files from the repository
  that served its metadata: for that one, the `--refresh-dependencies` retry above stays the remedy.

When the Plugin Portal fails, Gradle reports only "Plugin [id: 'org.gradle.kotlin.kotlin-dsl', …]
was not found" without the status code, as on #964 and #965. The retries cover that case too when it
was a 429 or a 5xx.

### Concurrency on main

The workflows that write a Gradle cache on `main` (`build-and-test`, `ui-tests`, `ios-app`, `web`
and `windows`) each have one `concurrency` group per ref, which cancels a run in
progress only on a pull request (`cancel-in-progress: ${{ github.event_name == 'pull_request' }}`).
`ui-tests` also runs from `schedule` and `workflow_dispatch`, so it cancels on
any ref but `main` (`cancel-in-progress: ${{ github.ref != 'refs/heads/main' }}`), and group a run
`run-ui-tests` dispatched with the pull request's own runs through its `pr` input.
On `main` a run always finishes: pull requests restore `main`'s entries, and a cancelled run saves
none, so the next pull requests would recompile from scratch. The runs of one workflow wait for each
other instead, and while one runs a newer push replaces the one waiting: a burst of merges runs the
first commit and the last one, and skips those in between, which the last run covers anyway.

A replaced run shows as cancelled on its commit in `main`'s history. It means a newer push took its
place, not that it failed. When the last run of a burst fails, the cause can be any commit since the
previous run: re-run the workflow on the commits in between to find which one. On a pull request a re-run stays in the pull request's group, so re-running an older commit's run cancels the newest commit's run in progress. A re-run of a run
on `main` (`github.run_attempt` above 1) gets a group of its own, its run id: in `main`'s group it
would replace the push waiting in the queue, the newest commit, which no run would then check.

Before this every commit had a group of its own. Merges came every 20 to 40 minutes during the
native UI migration while `ios-app` took 25 to 40, so two or three runs of `main` were often going at
once, each holding macOS runners. GitHub runs only a few macOS jobs at a time per account, and pull
requests queued behind those runs for up to 22 minutes before their `xcode-build`, `ios` or
`macos-framework` job even started. Each of those runs also saved hundreds of MB per job, entries the
next run replaced minutes later, which pushed older but still used entries such as the `~/.konan`
ones out of the 10 GB budget, so the next pull request rebuilt the Kotlin/Native library caches cold.

### macOS runners

Every job that builds an Apple app runs on the `xcode-27` label: `ios-app`'s `xcode-build`,
`macos-app` and `watch-app`, and the release's `ios-build` and `macos-build`. The release's upload jobs build nothing
and stay on `macos-latest`, which has Xcode 26; its submit jobs only call App Store Connect's API and
run on `ubuntu-latest`. Two things ask for Xcode 27:

- **App Store Connect.** From April 2027 it refuses an iPhone or iPad app built with an older SDK than
  iOS 27's. Release 2.16.0, the last one built with Xcode 26, was taken with the warning ITMS-90725.
- **Kotlin/Native.** Its Apple platform libraries are generated from one Xcode's SDKs (Xcode 27 since
  Kotlin 2.5), and the macOS framework linked with the macOS 26 SDK fails on the symbols that SDK lacks
  (`Undefined symbols … AVFoundation`).

Both apps then build with one Xcode, so Swift code needs no `#if compiler` for an API of the iOS 27
SDK, only `if #available`. The five jobs select Xcode through `.github/actions/select-xcode`: `^27.3`, the
first with the SDK the code uses (macOS 27.3's `AppStore.showManageSubscriptions(from:)`), so an image without it fails at that step; a local build needs it too
([prerequisites](getting-started.md)). When Apple or a Kotlin release asks for a newer SDK, move all
five jobs together.

`xcode-27` is a standard label, free on a public repository like `macos-latest`, on the same machine as
its M1 (3 cores, 7 GB). The two queue alike: in the `ios-app` runs of mid-December 2026, 14 of 20
`macos-latest` jobs and 14 of 19 `xcode-27` ones started within 15 seconds, and the others waited 1 to
11 minutes on both. The `~/.konan` entries of the iOS jobs (`konan-ios-watch-macOS-…`, which hold the
watch's libraries too, since the iPhone app embeds the watch's) and the Mac ones
(`konan-macos-target-macOS-…`) stay apart, since each holds the library caches of its own target.
Neither names the Xcode: the iOS entry `macos-latest` had saved restores on `xcode-27`.

When GitHub is short of hosted macOS arm64 runners, a job waits for one for 15 minutes and is then
cancelled with `The job was not acquired by Runner of type hosted even after multiple attempts`. No
step ran, but its run completes failed, which reads as a broken build and keeps `merge-when-green` from
merging. On 2026-12-15 that was 8 of the 88 `ios-app` runs. `rerun-unassigned-jobs.yml` runs when
`ios-app` completes failed and re-runs the failed jobs of a run that has such a job, at most twice per
run: it counts the earlier attempts that ended this way, not the re-runs `merge-when-green` and
`run-checks` make of a run `review-gate` held. Only the newest run of its branch is re-run, since a
re-run of an older one would cancel the run of the push after it, which shares its concurrency group.
On a pull request it also has to be open with that commit as its head, which leaves out a closed one
and one whose branch moved on without a new `ios-app` run (a push the `paths` filter skipped). A job
that failed on a runner is never the reason for a re-run. `release.yml` is left out: re-run its job by
hand. A workflow that gains a macOS job joins the list of `rerun-unassigned-jobs.yml`.

Those two re-runs join the queue that had just left the job without a runner, so a shortage that
lasts uses them up in half an hour. `retry-unassigned-jobs.yml` then takes over, every 15 minutes
(`scripts/ci/retry-unassigned-jobs-rerun-the-job-no-runner-took.sh`): it re-runs the failed jobs of
the newest `ios-app` run of an open pull request labeled `merge-when-green`, when all of this holds:

- **The run settled.** It completed 10 minutes ago or more, so `rerun-unassigned-jobs.yml` had its
  turn and left it as it is.
- **No runner took what didn't pass.** Every job of its last attempt that didn't pass was cancelled
  without a runner, with GitHub's `not acquired by Runner` annotation. A job that failed on a runner
  is the pull request's to fix, and a re-run of the failed jobs would run it again too.
- **The macOS queue is quiet.** No job on a `macos-` or `xcode-` label waits for a runner, and the
  jobs of the re-run fit in two runners with the ones running, the re-runs of the same pass counted:
  of the three runners GitHub hands out (see [The macOS queue](#the-macos-queue)), one stays for a
  push. A run with more jobs than that is re-run only when no macOS job runs at all. The queue is
  the organization's, so the jobs of Blitz Split count too (the workflow's `QUEUE_REPOS`, whose
  other repositories have to be public for this one's token to read their runs: one that can't be
  read is left out with a warning). A re-run into a full queue takes a runner from a newer push and
  is cancelled 15 minutes later all the same.

It retries the oldest pull request first, after reading it once more right before the re-run (still
open, labeled and at the same head), and has no limit of its own: a pull request stops being
retried when it merges, is closed, loses the label or gets a new commit. Other pull requests are
left out, since nothing waits on their checks: there, press "Re-run failed jobs".

A pull request labeled `merge-when-green` doesn't always wait for those re-runs: when a job that
passed built the change, it merges without it (see
[A macOS job no runner took](#a-macos-job-no-runner-took)). When a run of `main` has no re-run left
for a job, the workflow's last step looks at the pull request of each commit since the last run of
`main` in which a runner took that job: this run's own, those of the pushes it replaced in the queue
(see [Concurrency on main](#concurrency-on-main)) and those of a run before it that ended the same
way. It tells in a comment the ones that had merged without the same job: `main`'s run was the first
that would have run it.

A hosted macOS runner has 3 cores and 7 GB of memory, less than `gradle.properties`' 8 GB Gradle heap
plus its 4 GB Kotlin daemon. In the jobs that pass `fit-macos-runner: 'true'` (`xcode-build`,
`macos-app` and `watch-app`), `./.github/actions/gradle` appends
`org.gradle.jvmargs=-Xmx4608M`, `kotlin.daemon.jvmargs=-Xmx1024M` and `org.gradle.workers.max=2` to
`~/.gradle/gradle.properties`, which wins over the project's and which the Gradle run of Xcode's
`Compile Kotlin Framework` build phase reads too. Kotlin/Native compiles and links inside the Gradle
daemon, so it gets most of the memory, and two workers keep at most two links in that heap at once.
The release jobs leave it out: the release link needs a far larger heap (see
[iOS release link](#ios-release-link)). The release's `macos-build` links the Mac's release framework
the same way, so expect the same order of minutes there.

Only `main` saves the macOS jobs' other caches, `~/.konan` and the Swift packages; a pull request
restores `main`'s entry and saves nothing. An entry a pull request saves is readable by that pull
request alone, and each `~/.konan` copy (half a gigabyte or more) pushed `main`'s entries out of the
budget, so that the next pull requests found none. The release jobs only restore it too. The cost is on a pull request that bumps the version catalog: every push restores `main`'s older entry and compiles the bumped libraries' caches again, until it merges. The Swift packages fall back to the last entry when `Package.resolved` changes, so only the changed packages are fetched. A `~/.konan`
entry is saved after the job succeeds, and only when the restore was not an exact hit: a key that
exists is never overwritten, so the entry is refreshed when the version catalog changes, not when a
module starts depending on a library already in it, whose cache the links then compile each run.

### The macOS queue

The Free plan runs five macOS jobs at once for the whole organization, standard and larger runners
together (Pro and Team allow five too, Enterprise fifty), and Blitz Split's `apple` workflow shares
them. GitHub hands out fewer. The figures of this page about the queue count the runs created until
14:36 UTC of 2026-12-22. By then that day had `ios-app` runs of 146 pushes to 37 pull requests and
of 31 pushes to `main`: fewer than five macOS jobs were running for about three quarters of the time
one was waiting, and the waits are those of a queue of three runners. Of the organization's 400
macOS job attempts, 156 got a runner, after a median of 15 minutes and 42 at the 90th percentile,
and 158 were cancelled without one, 72 of them after waiting 14 minutes or more. A quiet day shows
the same shortage: on 2026-12-15 more than a third of the jobs missed their first assignment.

So the queue is short of runners, and no order of the jobs makes up for that. A push costs about 26
runner-minutes (`xcode-build` 11.5, `macos-app` 15), and a stack of pull requests multiplies the
pushes: a fix on a lower branch is merged into each branch above it, and every merge is a push. Those
hours' pushes, replayed through a model of the queue (runners handed out in arrival order, a newer
push cancelling the jobs of the one before):

| | Wait for a runner (median / p90) | Last push to green (median / p90) |
|---|---|---|
| As it ran, three runners | 18 / 30 min | 34 / 49 min |
| Five runners | 1 / 9 min | 18 / 25 min |
| Three runners and a Mac of our own, taken as three times as fast | 1 / 7 min | 15 / 22 min |
| Asking for the runners once the commit's Linux build passed | 9 / 22 min | 42 / 55 min |
| Asking only for a commit with the `merge-when-green` label and a green Linux build | 3 / 19 min | 38 / 49 min |
| The trims of [What a change reaches](#what-a-change-reaches) | 14 / 27 min | 33 / 46 min |

Holding the macOS jobs back saves runner-minutes (7% and 26% in those two rows) but no time: the wait
it removes comes back as the Linux build it waits for. What shortens the way to green is more runners
or less work per push:

- **A Mac of our own as one more runner.** A self-hosted runner is free of GitHub's charges on a
  public repository. It needs what a public repository asks of one: an approval before any outside
  contributor's workflow runs, a macOS user of its own, so that a job never touches a developer's
  Gradle home, and a Linux job that picks the hosted label while the Mac is off.
- **No Gradle on a push that changes none of its inputs**, which is worth less than the pushes
  suggest. Every job links the `Shared` framework again, which no cache keeps, even on a push that
  changes Swift alone. By the head commits' trees (`core/`, `feature/`, `shared/`, `build-logic/`,
  `gradle/` and the root's Gradle files), 27% of the pull requests' `ios-app` runs of 2026-12-08 to
  2026-12-22 had the inputs of an earlier push of the same pull request or of a commit of `main`.
  But 55% of the fortnight's runs never got a macOS runner, and 37% finished a build, so few left a
  framework behind. Of the 376 macOS jobs that ran, 38 (10%) started after a job of the same kind had
  finished with the same inputs, and the minutes they took beyond five each, about what the Swift
  build needs, were 4% of the fortnight's, before what packing and storing a framework would cost.
  Nothing reuses a linked framework.
- **A plan or a runner that is paid for.** Enterprise raises the limit to fifty and is priced per
  member; larger runners are billed per minute on a public repository too.

## Merge when green

Adding the `merge-when-green` label to a pull request makes the `merge-when-green` workflow squash
merge it once every check on its head commit has passed, then remove the label. GitHub's own
auto-merge is not enough here: it waits only for the required checks, and most checks are not
required. On a pull request labeled `run-ui-tests` it also requires `ui-tests` to have
run on the head commit (not only the skipped checks of a push before the
label), so it waits for the run the label dispatched, and that run's completion starts it like a
pull request workflow's.

The workflow runs when the label is added and each time a pull request workflow completes, so the
last check to finish is the one that triggers the merge. A push to the pull request moves its head
commit and the new checks have to pass again. A failed check leaves the pull request open with the
label on; re-running the check and getting it green merges it.

A job waiting on another has no check until it starts, so right after `review-gate` passes every
check of a pull request can be green while its workflows still have jobs to start. A run of a
workflow that calls `review-gate` therefore counts as unfinished until it completes, and its
completion starts `merge-when-green` again; the list of those workflows is in its `Check whether
every check passed` step.

A green pull request with an unresolved review conversation is not merged: the workflow removes the
label and comments on the pull request instead. See
[Unresolved conversations](#unresolved-conversations).

### A macOS job no runner took

GitHub hands out fewer macOS runners than `ios-app` asks for (see
[The macOS queue](#the-macos-queue)), so a pull request can sit green but for a job that never
started: cancelled after 15 minutes without a runner, re-run, cancelled again. `merge-when-green`
merges without that job, or without `macos-app` and `watch-app` together, when all of this holds
(`scripts/ci/merge-when-green-set-aside-the-job-no-runner-took.sh`):

- **A job that passed built the change.** `xcode-build` and `macos-app` each compile most of what the other
  does, so one of them can be missing, never both: with both missing nothing built the change for an Apple
  target, and the pull request waits. `watch-app` can be missing, alone or next to `macos-app`, when
  `xcode-build` ran on this head and passed: it builds the watch app inside the iPhone's. A change to the
  watch app's folders alone skips `xcode-build`, so `watch-app` is waited for, and so it is next to a
  missing `xcode-build`.
- **No runner took it, at least once.** In the newest `ios-app` run of the head, an attempt of the job
  ended cancelled, without a runner's name and with GitHub's `not acquired by Runner` annotation, and
  the job has no runner now: it ended that way again or waits in a re-run. One wait of 15 minutes is
  enough: no re-run is waited for. A job in its first wait is
  waited for, and so is one a runner took. One that failed on the last runner that took it stays a
  failure whatever came after: `rerun-unassigned-jobs` re-runs every failed job of the run, the one
  that really failed too, and that re-run may find no runner.
- **The pull request changes nothing that job alone compiles.** `xcode-build` and `macos-app` are each
  waited for on what it alone compiles or tests:

  | Waited for | On a change to |
  |---|---|
  | `macos-app` | A `macosMain`, `macosTest`, `macosArm64Main` or `macosArm64Test` source set, `iosApp/macosApp/`, and what only its tests run: an `appleTest` source set and the `appleMain` of `:core:image` and `:core:provider:billing` |
  | `xcode-build` | An `iosMain`, `iosArm64Main`, `iosSimulatorArm64Main` or `iosAndWatchosMain` source set, `iosApp/BibleDownloadWidget/`, `iosApp/iosAppStoreScreenshots/`, and the files of `iosApp/iosApp` the Mac's target leaves out |
  | The one whose app compiles them | The lines of a Swift file under an `#if os(…)` |
  | The one whose target they are of | The files the Xcode project has a target leave out: the Mac's for `macos-app`, any other target's for `xcode-build` |
  | The one whose `actual` may be missing | An `expect`, in a pull request that also changes a source set only the other job compiles (`iosMain` and the like for `macos-app`, `macosMain` for `xcode-build`) |
  | Both | An `#if` that comes or goes in a Swift file, and a list of files left out whose target the diff doesn't show |

  What each job builds its own way from files the other reads too is not waited for: `ios-app.yml`, its
  actions and scripts, the rest of `iosApp/iosApp.xcodeproj/`, what configures the Gradle build (every
  `*.gradle.kts`, the version catalog) and an `expect` whose `actual`s are in code both compile. So a
  change to a job's own steps can merge without that job having run them. Until 2026-12-29 both jobs were waited for on those, which left a
  pull request waiting for the scheduled retry, 45 minutes or more, on about half the changes. The job
  that passed read the same files, the break that only the other target shows is rare, and `main`'s run
  builds both: a comment on the pull request says when it didn't (see [macOS runners](#macos-runners)).

How the script reads each of those:

- **A moved file** counts by the path it left too.
- **The files the Mac's target leaves out** are its exceptions for the `iosApp` folder in
  `project.pbxproj`, read at the pull request's head. When the project doesn't say, `xcode-build` is
  waited for.
- **The files a target leaves out** are the lines a `membershipExceptions` list of `project.pbxproj`
  gains or loses in the diff, under the `Exceptions for … in "<target>" target` that the same hunk
  shows. A hunk that starts inside a list doesn't show whose it is, and both jobs are waited for.
- **An `expect`** is a hunk of a Kotlin file with a line that declares one: the line the hunk
  changes, one next to it, or the one git names after the hunk's `@@`. It is only looked for when
  the pull request changes a source set of the other app's own, where an `actual` for that app
  alone would be.
- **Swift under an `#if os(…)`.** About a third of the Swift files both apps compile have lines only
  one of them does. The script reads each changed file at the head and takes each changed line for
  one both apps compile, one app's (`#if os(iOS)`, `#if os(macOS)`, their negations, and the `#else`
  of each, which is the other app's) or one it can't tell (any other condition on the platform,
  where both jobs are waited for). A removed line counts as the two around the place it left. An
  `#if`, `#elseif`, `#else` or `#endif` that the change adds or removes moves code between the two
  apps, so both jobs are waited for.
- **The Apple-only tests' modules** are the ones `macos-app`'s `Run the Apple-only tests` step names:
  the script's tests fail when the two lists differ.

So a pull request merges about 15 minutes after the push when one job finds no runner, instead of
waiting for up to two re-runs of 15 minutes each. When the script can't tell (a request to GitHub
fails, the pull request's diff is too large to send), the pull request waits, and the step says so in
a warning. A pull request this leaves waiting, with `xcode-build` and `macos-app` both without a runner
after two re-runs or a change one job alone compiles, is retried by `retry-unassigned-jobs` when the queue is quiet (see
[macOS runners](#macos-runners)) and merges once the job passes.

After the merge, the `Say which job the pull request merged without` step cancels the run, where
`rerun-unassigned-jobs` may have started the job again: it would take a Mac for a merged pull
request. Then it comments on the pull request, which is the record that the job never ran on that
change, with a line for each job when there are two. `main`'s `ios-app` run of the merge is the first to run it
(`watch-app` aside, which never runs there: `xcode-build` builds the watch app), and when no runner takes it there
either, `rerun-unassigned-jobs` adds a second comment (see [macOS runners](#macos-runners)). A
re-run that `rerun-unassigned-jobs` starts in the second between the merge and the cancel is left to
GitHub's 15 minutes.

Neither workflow checks the repository out for this. Each reads the scripts it needs through the
contents API, only once it needs them (checks of `ios-app` are all that is unfinished, or a run of
`main` has no re-run left), at the commit its own file comes from: `main`'s on a `workflow_run`, the
pull request's merge on a label, where the workflow's file is the pull request's too. The scripts'
tests (`node --test scripts/ci/merge-when-green-set-aside-the-job-no-runner-took.test.mjs`, in
`build-and-test`'s `store-art-scripts` job) answer each request with a stand-in for `gh`, run the
workflows' steps as they are written, and fail when `ios-app` gains a macOS job the script doesn't
name: decide then what that job waits for.

The merge uses the `MERGE_WHEN_GREEN_TOKEN` secret, not `GITHUB_TOKEN`: a merge made with
`GITHUB_TOKEN` triggers no other workflow, so the push to `main` would run no checks and
`cleanup-pr-caches` would not delete the pull request's caches. The secret is a fine-grained
personal access token restricted to this repository, with Contents, Pull requests and Workflows set to
Read and write. The merge shows up as made by the token's owner. When the secret is missing, the
workflow fails with an error that names it. When the token expires, it fails with GitHub's "Bad
credentials", which doesn't.

Without Workflows, most pull requests still merge, and so do those that change a workflow whose file
on `main` stayed the same meanwhile. GitHub refuses only a merge that writes a version of a workflow
no branch has yet, which happens when `main` changed the same file after the branch last took `main`
in. Its answer names no permission, only "the base branch policy prohibits the merge" on a pull request
that meets every rule, so the run adds an error that names the token.

When a workflow is added to or renamed in the pull request checks, update the `workflow_run` list in
`merge-when-green.yml` too, and, when it calls `review-gate`, the list of those workflows in its
`Check whether every check passed` step. A workflow missing from it still blocks the merge while
running, but its completion does not trigger one. When it is one of the workflows that write the
Gradle cache on pull requests, update the `workflow_run` list and the `WRITERS` variable of
`cleanup-pr-caches.yml` as well, or the pruning stops without an error.

## AI review

Claude reviews pull requests at three points:

- **Before it opens**, the `create-pr` skill runs `/code-review high`, which looks for correctness
  bugs and for cleanups of the changed code (reuse, simplification, efficiency), and the project's
  `review-conventions` skill, which checks the change against the docs under `docs/`, the
  product invariants listed in the skill, and the pull request description written before the
  review. Findings stop the skill until the author fixes them or chooses to go on. It is skipped
  when the author asks, and when the branch only changes docs, release notes (fragments included), the version, the
  version catalog or store metadata. This runs on the author's Claude subscription.
- **On GitHub, when it opens**, `ai-review` runs the same `/code-review high`, on Opus, with
  `--fix`: a second opinion on the code the author pushed, which applies its findings and pushes
  them to the branch as a commit of its own. It then posts the findings as one review: the fixed
  ones in its body, the ones it left for the author as an inline comment each, labelled with its
  severity and, when the fix fits the commented lines, a suggestion to commit. The workflows that
  build and test the app wait for it (see [Fixes and the review gate](#fixes-and-the-review-gate)).
  A draft is reviewed when it is marked ready for review instead. Pushes after the pull request
  opens, its own fix commit included, and reopening it, don't review it again, with one exception:
  GitHub starts no pull request workflow while the pull request conflicts with its base, so one
  opened (or marked ready) with a conflict gets no review on that event. `ai-review` also runs
  on pushes for that case: on a push, the shared `review` action looks for a `ai-review` run
  between the pull request's opening (or a draft's last marking as ready) and this one, and with
  none the push that solved the conflict is reviewed. Every other push ends the run in seconds
  without reviewing. Each push runs in a concurrency group of its own, so it neither cancels the
  opening review nor waits behind it.
- **On GitHub, on request**, adding the `ai-review` label runs `ai-review-on-request`, which
  reviews the pull request again the same way, only commenting, then removes the label. Use it
  after new pushes.
  When another review of the pull request is still running, it starts nothing and only removes the
  label. Since every push starts a short `ai-review` run, it first waits up to two minutes for
  unfinished `ai-review` runs to end, so a label added right after a push isn't dropped for it.

The review can't read the earlier reviews on the pull request, so the action hands it the findings
they left, inline comments and review bodies alike (a draft marked ready a second time, a review on
request), for it not to raise the same issues again.

Both fail only when the run itself does (an expired token, the 30-minute timeout), never because of
what they found. They are skipped on pull requests from forks, which get
no secrets, and the `ai-review` label then has to be removed by hand. The action also refuses to run
when the pull request changes the workflow file that started it: the file has to match the one on
`main`, so a change to either workflow can only be tried out after it merges. The run then ends
green with a "workflow validation" warning and posts nothing.

The review step they share, the gate and the threads lookups are the `review`, `gate` and `threads`
actions of [Quartel-Enterprise/ai-review](https://github.com/Quartel-Enterprise/ai-review),
shared with blitz-split-client. Every `uses:` of them (`ai-review.yml`,
`ai-review-on-request.yml`, `review-gate.yml`, `run-checks.yml`, `merge-when-green.yml`) pins
the same exact release: a fix there ships as a release, then a bump of all of them here, which
`ai-review-refs.yml` checks on every pull request that touches a workflow. Renovate opens
that bump as one pull request as soon as the release ships (see [Dependency updates](#dependency-updates)),
and the review skips it. What runs comes from
that release, never from the pull request under review, so a pull request can't change the review
that judges it. How the review works, which Bash commands it may run and how it keeps the tokens out
of its comments are in that repository's README.

Their findings never fail a check, but each one left for the author is an inline comment, and an
unresolved comment blocks the merge (see [Unresolved conversations](#unresolved-conversations)).
Since `ai-review` reviews the head commit the pull request opened with, or a draft was marked
ready on, or the push that solves a conflict it opened with, `merge-when-green` waits for it to
finish there, and a run that failed (an expired token) holds the merge until it is rerun. On every
other push the `ai-review` run ends in seconds without reviewing, so the merge no longer waits
for the review.

The action hides Claude's output, since the logs of this repository are public. A tool the review
was denied, or a Bash command its guard refused, still shows as a warning on the run; allowing one
is a change to the shared repository (see its README, "Security"). Only someone who can push a
branch to this repository can try a prompt injection, since forks are never reviewed. If a token
ever shows up in a comment, a commit or a log, revoke it: create a new OAuth token with
`claude setup-token` and update `CLAUDE_CODE_OAUTH_TOKEN`; the GitHub tokens expire with the job.

The review on request is a workflow of its own because every label added to a pull request starts
it, and the job of a label other than `ai-review` is skipped. Its job is named `review-on-request`,
so those skipped checks never hide the `review` check of the opening review. They do hide a review
on request still running: `merge-when-green` reads only the latest check of each name, so adding a
label after `ai-review`, `merge-when-green` included, lets the pull request merge without waiting
for that review.

It authenticates with the `CLAUDE_CODE_OAUTH_TOKEN` secret, created with `claude setup-token` on the
maintainer's account, so the reviews count against that Claude subscription instead of being billed
per token. When the token expires or is revoked, the run fails on authentication: create a new one
and update the secret. The action posts as the Claude GitHub App, which has to be installed on the
repository.

Both reviews also read the maintainer's agent memories. This repository is public, so they live in
the private repository `PierreVieira/bible-planner-agent-memory`, passed to the action as
`memory-repository` by both review workflows, which have to change together. The review step checks
out only its `feedback_*` files (`memory-files`, which has no default), the conventions asked for in
past sessions, into `.agent-memory` with the `AGENT_MEMORY_DEPLOY_KEY` secret, the private half of a
read-only deploy key of that repository. The `project_*` memories and the index hold figures and
ids, so they never reach the runner, and the review is told never to quote a convention in a
comment. Without the secret, or when the checkout fails, the review runs without them and the run
shows a warning. The skill's own agents judge findings against `CLAUDE.md`, so how much weight the
memories get on GitHub is up to its orchestrator.

Locally, the `review-conventions` skill reads every memory from Claude Code's memory folder
(`scripts/agent-memory-dir.sh`), and `create-pr` and `finish-task` push them to the private
repository with `scripts/sync-agent-memory.sh`.

Both GitHub reviews run the `/code-review` skill bundled with Claude Code, the one `create-pr` runs,
so the three reviews share one recipe. All three pass `--max-findings all`: by default the skill
keeps only the ten most severe findings, so every round of fixes on a large pull request surfaced
the next ten and needed another review on request (#585 took 27 rounds). How many `all` reports is
up to the recipe: locally, where it reports through a tool, high effort still stops at 32; on
GitHub, where it ends with JSON, the recipe sets no maximum. The skill remembers the choice for
later runs on the same machine, so after `create-pr` a `/code-review` typed by hand reports every
finding too, until it is given `--max-findings default`. At high effort it looks for correctness
bugs, `CLAUDE.md` violations and cleanups of the changed code (reuse, simplification, efficiency, a
fix made at the wrong depth), as far as the variant of the recipe for the model covers them. The
model is what differs: Opus on GitHub (`--model` in the shared `review` action), the author's
session model locally. On GitHub the model invokes the skill itself with the level, the pull request
number and `--max-findings all` (plus `--fix` for the opening review), and ends its reply with the
findings as JSON; the model posts nothing. The skill's findings carry no severity and no fix, so the
model adds three fields to each one: a `severity`, a `fix` and, only when replacing the commented
lines fully fixes it, a `suggestion` with their new text. Each comment opens with the severity: 🔴
**Must fix** (a bug users would hit, a security hole, a race that corrupts state), 🟡 **Should fix**
(a real problem with a limited impact, or a convention the change breaks) or ⚪ **Nitpick**
(optional), and the review's summary counts them; the findings are posted most severe first.
Nitpicks are inline comments too, so they hold the merge until resolved: one in the review body
would lose its suggestion's commit button. A suggestion becomes a GitHub suggestion block, which the
author can commit from the pull request, only on a comment anchored to the exact lines the finding
names. Anchored anywhere else, GitHub would apply it to the wrong lines, so it is shown as a plain
code block naming the lines it was written for. The model reads those lines from the reviewed
commit, since with `--fix` the working tree holds its own changes, and a finding it fixed gets no
suggestion. A review body is kept under the 65,536 characters GitHub allows: past that, the findings
it lists lose their suggestions, then the last ones are left out, with a link to the run. A Stop
hook of the session (`stop-hook.sh` of the shared `review` action) then hands that JSON to
`post-review.sh`, which posts it as one review with an inline comment per finding, one notification,
rather than through the skill's `--comment` flag, which posts one review per finding. The hook runs
inside the session, so the review comes from `claude[bot]`, with the Claude GitHub App's token the
action gives the session and revokes when it ends. When the hook didn't post, a step of the action
posts the same findings with the workflow's token, as `github-actions`, and the run shows a warning.
The review is anchored to the head commit the workflow checked out, so a push during the review
doesn't move the comments. GitHub only anchors a comment to a line inside the diff, so a finding on
another line of a changed file (the recipe reports bugs on unchanged lines of a touched function on
purpose) is anchored to the nearest changed line of that file, naming its own line, and still opens
a thread; a finding in a file the diff doesn't touch goes in the review's body, which opens no
thread and so doesn't hold the merge. With no findings the review says so, and a reply with no
findings list (a skill that stopped early, a session that never ran) gets a review pointing at the
run, so the pull request shows the review ran. The exception is the job's 30-minute timeout: GitHub
cancels the job and nothing is posted, so the failed check is the only signal. The scripts the hook
runs are copied out of the action's release before the review, into a directory made read-only, and
the model's file tools are blocked (with `fix`, editing is allowed only inside the checkout, never
under `.git`, `.github`, `.claude` or `.agent-memory`). The hook's markers live in a state directory
of their own, outside the checkout, where the session can't write, and what it acts on (when the
review started, whether it commits fixes) comes in its arguments. A marker is still checked before
it counts: the posting step looks the review up on GitHub, on any commit, and only trusts `.posted`
when GitHub can't be read, and `post-review.sh` only lists findings as fixed in the commit `.pushed`
names when that commit is the checkout's head, on top of the reviewed one. At high effort the skill
runs its angles one after another in a single context, so a large pull request may take long: the
workflows give it 30 minutes.

Until October 2026 the two reviews ran the `code-review` plugin of the official marketplace instead,
a fixed recipe: five Sonnet agents, a shallow scan for bugs plus a `CLAUDE.md` check, nothing under
80% confidence, no effort level. It answered "No issues found" to most pull requests the local
review had findings on. Two things it did are gone with it: it skipped automated or trivial pull
requests, and it skipped a pull request it had already commented on (the earlier comments handed to
the review now cover that case).

### Fixes and the review gate

Until October 2026 the opening review only commented, while every other workflow ran on the same
commit. It almost always found something, so the author pushed a fix and every check ran a second
time. Now the review fixes what it found, and the checks wait for it:

- **The review fixes.** `ai-review` passes `fix: 'true'` to the action, which invokes the skill
  with `--fix` and lets the model edit the files of the checkout, never under `.git`, `.github`,
  `.claude` (settings and hooks a session would pick up) or `.agent-memory`. It can't create a file.
  It is told to fix only what is clear and contained, and to leave what needs the author's call (a
  design choice, a product behaviour, a fix that needs a new file) as it is. Each finding comes back
  with an outcome: `fixed`, `skipped` or `no_change_needed`.
- **The hook commits.** Before posting, the Stop hook runs `commit-fixes.sh`: it commits the tracked
  files the review changed, as `claude[bot]`, and pushes the commit to the branch with the Claude
  GitHub App's token. A push with that token starts the pull request's workflows, which one with
  `GITHUB_TOKEN` wouldn't. Nothing is pushed when no finding is marked fixed, when a fix touches
  `.github` (the App has no workflows permission anyway) or `.claude`, when the working tree has an
  untracked file (a fix that would be pushed without it), or when the branch moved during the
  review: the push is never forced. The review then lists the fixed findings at the end of its body,
  under the fix commit, so they open no thread, and only the others as inline comments. Without a
  push, every finding is an inline comment, as before.
- **The checks wait.** `build-and-test`, `static-analysis`,
  `module-graph`, `ios-app`, `web` and `windows` start with a `review-gate` job, the reusable
  `review-gate.yml`. On the commit a pull request opened with, or a draft was marked ready for review
  on (those workflows add `ready_for_review` to their `pull_request` types for it), and on the
  review's fix commit (a push by `claude[bot]`), it waits for the `ai-review` run of the reviewed
  commit to end, checking once a minute: six workflows wait on the same review with
  `GITHUB_TOKEN`'s 1,000 requests an hour. On a draft marked ready, only a review run the same event created counts, since the commit
  may already have a skipped or completed one. When the pull request's head moved meanwhile (the fix
  commit), it skips the other jobs: that push started them again on the new commit, and cancels this
  run anyway. Every other event (an author's push, the one that solves a conflict and is reviewed
  included, a reopened pull request, `main`) skips the gate job itself, so it starts no runner, and
  the other jobs run on a skipped gate: on that reviewed push they run right away, and again on the
  review's fix commit, if any. A draft or a fork passes it right away, and so does a failed or
  cancelled review, GitHub's API failing three times in a row, or a review still running after 40
  minutes. `translations` and `duplication` don't wait: both are required checks of `main`'s
  ruleset, which a held gate would skip, and GitHub counts a skipped required check as passed. They take a minute at most.
- **The checks are held for open threads.** Once the review ended and the head didn't move, the gate
  counts the review's unresolved threads (`claude[bot]`'s, or `github-actions[bot]`'s when the
  fallback step posted). With one open, the other jobs are skipped and the gate fails, in its `Hold
  for the open threads` step, so the pull request shows why nothing ran and `merge-when-green`
  doesn't take the skipped checks for green. The author is about to push the fixes, and that push
  runs the checks. Resolving the threads without a push (a finding answered instead of fixed) starts
  no workflow: add the `run-checks` label, and `run-checks.yml` re-runs every held run of the head
  commit, whose gate then lets the checks through. With a thread still open it re-runs nothing and
  comments instead. Either way it removes the label. `merge-when-green` re-runs them too, see
  [Unresolved conversations](#unresolved-conversations). On the fix commit the review is seconds
  from ending, so the gate checks on it every 10 seconds instead of every minute.

`review-gate.yml` is a thin wrapper of the shared `gate` action, which waits and counts the threads;
the wrapper only fails the hold, in its `Hold for the open threads` step. The shared `threads`
action holds what `run-checks` and `merge-when-green` have to agree on with the gate: which threads
count as the review's, and which runs were held (any failed run of the commit whose `Hold for the
open threads` step failed, so no list of the gated workflows has to be kept).

So a pull request whose review found nothing runs its checks once, after the review; one whose
review fixed everything it found runs them once, on the fix commit; one whose review left threads
runs them once, on the author's next push or on `run-checks`. Either way the checks finish later
than when they ran next to the review, but they never run twice, except on the push that solves a
conflict the pull request opened with: that push isn't gated, so its checks run right away and again
on the review's fix commit, if any.

The review's checkout doesn't persist `GITHUB_TOKEN` (`persist-credentials: false`): checkout keeps
its header in a file of its own, which `claude-code-action` doesn't find when it swaps in the App's
token, so git kept sending the read-only token and the fix push was refused (#600, the first pull
request after the fixes shipped). A refused push now logs git's error lines, with any credentials
in a url masked.

The fix commit isn't reviewed again; the `ai-review` label reviews it, only commenting. It isn't
built before the push either: the review has no Gradle, so a fix that breaks the build or ktlint
shows up in the checks of the fix commit. And the local branch is one commit behind afterwards:
pull before pushing to it again.

Anthropic's managed Code Review is not used: it is only available on Team and Enterprise plans, and
enabling it next to these workflows would review every pull request twice.

### Unresolved conversations

The `Main rules` ruleset requires every review conversation to be resolved before a pull request
merges into `main` ("Require conversation resolution before merging", with no approvals required).
GitHub greys out the merge button while one is open, and `merge-when-green` checks first: when
everything else is green, it removes its label and comments on the pull request instead of failing
on the merge.

For each Claude finding, either fix it, or reply with why the code stays as it is, then resolve the
conversation. Resolving one starts no workflow, so add the `merge-when-green` label again
afterwards. When the opening review's threads held the checks (see
[Fixes and the review gate](#fixes-and-the-review-gate)), `merge-when-green` doesn't count the
failed gates as failed checks: with a conversation still open it removes its label and comments, as
above, and once every conversation is resolved it re-runs the held runs, keeps its label and merges
when they pass. To run the held checks without merging, add `run-checks` instead. The ruleset has no
bypass, so this applies to admins too.

## Tests off the pull request path

The slow tests stay out of every pull request's checks, as in Blitz Split: a pull request runs the
unit tests, the ViewModel tests, the coverage rules, lint and the builds (`build-and-test`,
`static-analysis`, `duplication`, `module-graph`, `translations`, `ios-app`, `web` and `windows`). The
[UI tests](#ui-tests) (with the end-to-end flows) and the screenshot tests (since removed)
took the longest of any check, the emulator and the iOS simulator failed most often for reasons
that had nothing to do with the change (a corrupt SDK download, a lost runner, no macOS runner at
all), and none of them is a required check, so they held merges without finding bugs. They are
not deleted, and run:

- **Every night on `main`**, at 06:00 UTC (03:00 in Brasília), from a `schedule` trigger on
  `ui-tests.yml`. A red night run means a merged change broke a flow: fix it in a pull request of
  its own. It also keeps `main`'s Gradle entry for that job warm. `ios-app`'s `xcode-build` saves its
  own `~/.konan` entry on `main`.
- **On a pull request labeled `run-ui-tests`**. The label stays on: every push to the pull request
  (an `ai-review` fix commit included) runs the workflow on its
  merge commit, as before, while on an unlabeled pull request their jobs are skipped. Adding the
  label starts no run of these workflows itself, since each other label would leave skipped checks
  of the same names that hide the real ones; the `run-ui-tests` workflow instead dispatches it
  for the current head with the pull request's number, and their jobs check out
  `refs/pull/<number>/merge`. Add it when the change touches a screen, the navigation, the
  end-to-end flows or the test infrastructure itself; remove it to stop. A fork's pull request gets
  the runs of its pushes, not the dispatch.
- **By hand**, from the Actions tab (`workflow_dispatch`), on any branch.

The store screenshots were already manual: `store-screenshots` runs from the Actions tab or from
`release.yml`, never on a pull request. The native screens' unit tests in `build-and-test` still
render the Play listing shots of the screens that moved to `android/*`, since they are unit tests on
the Android host and take about a minute.

## UI tests

The `ui-tests` workflow runs `:androidApp`'s [end-to-end flows](testing/end-to-end-tests.md) on an
emulator, in its `android` job. The shared modules' Compose UI tests left with the shared Compose UI,
so the flows are all it runs, through `scripts/ui_test_shard.sh`, which builds or runs `:androidApp`'s `androidTest`
flows.

The job boots an API 35 `x86_64` emulator with KVM and writes the placeholder `google-services.json`
`:androidApp` needs. It assembles the test APKs before the emulator boots: that gives Gradle all four
cores, and a compile error fails the job before the SDK download and the boot. The emulator and its
system image are installed in their own step, with three attempts, because the emulator runner fails
the job on the first corrupt download. Then the job stops the Gradle and Kotlin daemons the assemble
left behind (up to 12 GB of heap between them): with them resident, the emulator on the 16 GB runner
died within a minute of starting in December 2026, and the runner hung until the job timed out,
which uploads no log. The connected run starts fresh daemons with their heaps capped (3 GB for
Gradle, 1 GB for Kotlin), since every task is up to date by then. A step after the emulator's, which
runs unless the run was cancelled, writes the free memory, the kernel's out-of-memory kills and the
end of the connected run to the job's summary, which a hung job still keeps, and kills any emulator
left behind; the run's whole output is also uploaded with the reports when the job fails, and each
failed test's name and stack trace go to the job log, since the connected run itself only says that
tests failed. The step has a 25-minute timeout, under the job's 45: a hung run then still uploads its
reports.

`:tools:baseline-profile` is in no workflow. Its tests sit in `src/main`, as a `com.android.test`
module's do, so the script never finds it, and they are the macrobenchmarks: they run by hand on a
physical device nothing else is using. See [Performance](performance.md).

## iOS app build

The `ios-app` workflow builds the Xcode project, `iosApp/iosApp.xcodeproj`, the way a developer
runs it on the simulator: the app in Debug, through the `iosAppStoreScreenshots` scheme built for testing (which also
builds the [App Store capture](store-listing-screenshots.md#swiftui-captures) UI tests, without running them), for
`generic/platform=iOS Simulator`, with
`CODE_SIGNING_ALLOWED=NO` and `ARCHS=arm64` (no x86_64 slice). Nothing else compiles the Swift code before `release.yml` does, and the
SwiftUI screens of the [native UI migration](architecture/native-ui-migration.md) are in Swift, so
without it a Swift compile error, or a change to a Kotlin type that Swift no longer compiles against,
would merge and only fail the next release.

- **Kotlin.** The project's `Compile Kotlin Framework` build phase runs
  `./gradlew :shared:embedAndSignAppleFrameworkForXcode`, in Debug with `-Pbibleplanner.storeScreenshots=true`,
  which links the debug `Shared` framework
  for `iosSimulatorArm64`. It inherits the job's environment, so it uses the JDK and Gradle cache
  `./.github/actions/gradle` set up, and a `~/.konan` cache of its own, which setup-gradle leaves
  out: the Kotlin/Native toolchain and the compiled cache of every library the framework links, about
  15 minutes of a cold link. The key follows the Kotlin version and the version catalog and falls back
  to the last entry for the same Kotlin version; `main` saves it after the build, on a miss only, since
  `actions/cache` never overwrites a key. A debug link skips the link-time optimization that makes the
  release link take up to 26 minutes (see [iOS release link](#ios-release-link)). The job is a
  default reader of the Gradle cache: it restores `main`'s entry on a pull request and writes on
  `main`.
- **No secrets.** Nothing is signed, and `local.properties` is left out: a missing key compiles to
  an empty string. `GoogleService-Info.plist` is gitignored and only the release decodes it from a
  secret, but the `Upload Crashlytics dSYMs` build phase validates it and fails the build without
  one, so the job writes a placeholder with made-up values before building. It is never committed,
  and pull requests from forks, which get no secrets, build too.
- **No shared scheme.** The repository commits none, and `xcodebuild` creates the schemes from the
  targets. fastlane's gym reads only shared schemes: with none, it takes the project's name, `iosApp`,
  for the only one, so the `mac build` lane shares a `macosApp` scheme for its archive and removes it
  after (`with_mac_scheme` in the `Fastfile`).
- **No index store.** `COMPILER_INDEX_STORE_ENABLE=NO` skips the index every Swift and Clang compile
  writes for Xcode's code navigation, for the app and its Swift packages (Firebase, Google Sign-In,
  ads), which no CI step reads.
- **Swift packages.** `-derivedDataPath iosApp/build/DerivedData` puts the packages in
  `iosApp/build/DerivedData/SourcePackages`, where the `Upload Crashlytics dSYMs` build phase finds
  Firebase's run script (`-clonedSourcePackagesDirPath` would move them out of its reach). They are cached under a key from the repository's name (the folder holds
  absolute paths into the workspace, which a rename moves) and `Package.resolved`: fetching them took 1 to
  2.5 minutes per job. Only this job saves the entry, on `main`; `macos-app` and pull requests restore
  it.

The same workflow's `macos-app` job builds the native macOS app (the `macosApp` target, see
[the macOS app](architecture/native-ui-migration.md#the-macos-app)), Debug and unsigned, which compiles the SwiftUI
screens for the Mac and links the debug `Shared` framework for `macosArm64`. Before it, `./gradlew
compileKotlinMacosArm64` compiles every module's main sources for the Mac, so a macOS actual that is missing or no
longer compiles fails with Gradle's own error rather than inside the Xcode build. The modules' tests stay JVM-only
there: some use JVM-only APIs (`synchronized`, `MutableList.replaceAll`) and never compiled for an Apple target. The
exceptions are `:core:image:macosArm64Test`, which runs `:core:image`'s `appleTest` (the photo size reader is
ImageIO code only Apple runs), and `:core:provider:billing:macosArm64Test`, which runs the Mac's billing over its
StoreKit bridge (`macosMain` sits on `MacStoreBilling`, which only the Mac app implements): no JVM test reaches either. The job keeps a
`~/.konan` entry of its own (`konan-macos-target-…`), saved on `main` only, since the iOS jobs' entries hold
library caches built for the simulator. It restores `xcode-build`'s Swift packages. As `xcode-build` does for
iOS, it writes a placeholder `iosApp/macosApp/GoogleService-Info.plist` with made-up values before the Xcode
build, for the "Upload Crashlytics dSYMs" phase; it is never committed. The release's `macos-build` restores
this job's `~/.konan` entry and decodes the real plist, iOS's, from the `GOOGLE_SERVICE_INFO_PLIST` secret
instead (see [the Mac App Store](release-process.md#mac-app-store)); it is the only build that signs the Mac
app.

Its third macOS job, `watch-app`, builds [the Apple Watch app](architecture/watchos-app.md) and its widgets (the
`watchApp` target) for the watchOS simulator, Debug and unsigned. It runs only on a pull request that reaches them
(below), and never on `main`: a third job on every push would hold one of the few runners. The scheme Xcode
makes for a watch app builds the iPhone app that embeds it too, so the job writes the same placeholder
`GoogleService-Info.plist` as `xcode-build` first (`scripts/ci/ios-app-write-a-placeholder-firebase-file.sh`). `xcode-build` compiles the
watch app there, inside the iPhone's, on a push that starts the workflow for something else too. It
restores `xcode-build`'s `~/.konan` entry. `main` saves it only when it has none for that key, and only after the build,
so an entry always has the watch's library caches in it.

### What a change reaches

Each run asks for up to three of the few macOS runners (see [The macOS queue](#the-macos-queue)), so the
workflow leaves out what a change can't reach, at three levels.

**What starts it.** A pull request, or a push to `main`, that touches `iosApp/`, `shared/`, `watchShared/`,
`feature/`, `core/`, `build-logic/`, the Gradle files, `.github/actions/gradle/`,
`.github/actions/select-xcode/`, `version.xcconfig` (which `Config.xcconfig` includes and the root
Gradle script reads), the workflow itself or its scripts (`scripts/ci/ios-app-*.sh`). Markdown doesn't
start it. `main`'s pushes leave out `watchShared/` and the watch app's folders, whose job never runs
there, their `Info.plist` aside, and are otherwise on the pull requests' list, which the script's tests check. The run
starts with the `review-gate` job. It is not a required check, so a pull request it skips is not
held; `merge-when-green` waits for it when it runs.

**What asks for a Mac.** On a pull request, the `changes` job reads the paths the change touches,
from GitHub's merge of the pull request against its base
(`scripts/ci/ios-app-look-at-what-the-change-reaches.sh`). It runs on Linux, which no pull request
waits for, and `xcode-build` and `macos-app` are skipped when its `apple` answer is `false`: nothing
the two apps are built from is left once Markdown, the watch app's folders
(`iosApp/watchApp`, `iosApp/watchWidgets`, but not their `Info.plist`, which Xcode checks against the iPhone
app's as it embeds the watch's), the Windows app (`windows/`: its bridge's build script still starts
the run, through `**/*.gradle.kts`, but asks for no Mac, since `build-and-test` and `windows` configure it) and the source sets neither job compiles are taken out.
Those are `androidMain`, `androidHostTest`, `jvmMain`, `jvmTest`, `jsMain`, `jsTest`, `webMain` and
`watchosMain`, which `build-and-test`'s `watchos` job compiles on Linux.
The script names each of them rather than a prefix, so a source set added later asks for a Mac until
someone decides it shouldn't, and a `commonTest` still does: `:core:image` and
`:core:provider:billing` compile theirs for the Mac.

Leaving the bridge's build script out takes a small risk: Gradle configures it on a Mac too, so one that
fails there alone, or that reaches into another project, first shows up on `main`'s run.

`paths` could leave those source sets out before a run even starts, and doesn't. GitHub doesn't say
whether its filter sees the path a file was moved from, and a file moved from `commonMain` into
`androidMain` takes it away from the Apple code that used it: a filter on the new path alone would
start nothing, on the pull request and on `main`. The script reads both paths of a moved file.

`watch-app` follows an answer of its own, `watch`: a change to those folders, to `watchShared/`, to
`core/watch/` and `core/presentation/`, the presenters and the bridge to them the watch's Swift calls, to
`core/provider/app_check/` and `core/provider/crashlytics/`, whose token provider and crash reporter it implements, to `shared/src/storeScreenshotsReading/` and
`shared/src/appleStoreScreenshotsStorage/`, whose sample reading its Debug build compiles too, to
`NativeLocalization.swift`, `ListeningSpeedNumber.swift`, `UserClock.swift`, `AppCheckConfiguration.swift`, `IosCrashReporter.swift` and `lora.ttf`, which it takes from the iPhone
app, to the Xcode project, its Swift packages or its settings, or to
what every build reads (`build-logic/`, `gradle/`, the root's Gradle files, `version.xcconfig`, the
workflow). A change to another module doesn't ask for it, since `build-and-test`'s `watchos` job
compiles that module for the watch on Linux. A Kotlin name the watch's Swift uses and such a change
renames is what this misses, until the next pull request that does reach the watch app. `core/model` is one of those
modules on purpose: the watch's Swift reads a few of its types, and far more pull requests touch it than rename one.

**What `macos-app` skips.** Two of its steps follow the script's other answers:

- **`Compile every module for macOS`** is skipped on a change to the Swift apps alone: nothing under
  `core/`, `feature/` or `shared/`, and no Gradle file outside `windows/`. Every module is as the base compiled it, and
  the Xcode build still compiles the ones the framework links.
- **`Run the Apple-only tests`** is skipped on a change that touches nothing under `core/` and
  nothing of the build (`build-logic/`, `gradle/`, the root's Gradle files, `version.xcconfig`).
  Both tested modules sit under `core/`, and so does every module they depend on, all the way
  down.

A change to the workflow, to the Gradle or the Xcode action or to the script runs all of it, so it
is seen working before it merges, unless no runner takes a job: `merge-when-green` then merges without
it, and `main`'s run is the first to run that job's new steps (see
[A macOS job no runner took](#a-macos-job-no-runner-took)). So does a diff that fails or lists no file, and a `changes` job
that fails. So does every run of `main`, `watch-app` aside, where that job is skipped: a run of `main` also stands for
the pushes it replaced in the queue (see [Concurrency on main](#concurrency-on-main)), which its own
diff wouldn't list.

The script's tests (`node --test scripts/ci/ios-app-look-at-what-the-change-reaches.test.mjs`, in
`build-and-test`'s `store-art-scripts` job) hold the workflow to the script: every path that starts
it asks for a Mac, the Windows bridge's build script aside, and the jobs and steps read the answers. They also follow what the build scripts
of the Apple-only tests' modules depend on, module after module, with the modules the convention
plugins of `build-logic` name, and fail when one sits outside `core/`: widen the script's `tests`
rule then. The module graph's rules (see [Module graph](code-quality.md#module-graph)) wouldn't hold
that: they leave the test source sets out.

Both jobs run on every other change, a Swift one included: the folder `iosApp/iosApp` belongs to both
apps' targets (the Mac's leaves 13 of its files out), so only a change to `iosApp/macosApp/` alone
could spare `xcode-build`, which one pull request in a fortnight was. Replayed over the pull
requests' runs since `macos-app` gained its tests step, at 16:28 UTC of 2026-12-15 (268 runs, 3,150
runner-minutes), the three levels save 4% of the minutes: the five runs of two web-only pull
requests ask for no Mac, and 36 `macos-app` jobs skip the tests.

## Screenshot tests

The `screenshot-tests` and `record-screenshots` workflows left with the shared screens they checked
(see [Screenshot tests](testing/screenshot-tests.md)): no native screen has screenshot tests yet.

## iOS release link

The numbers below are from before the iPhone app carried the Apple Watch's, whose framework the job now links too, once per
[device slice](architecture/watchos-app.md#the-three-slices). Nobody measured those links yet: expect a longer job.

Most of the release workflow's `ios-build` job is one Gradle task,
`:shared:linkReleaseFrameworkIosArm64`. Compiling the 79 modules it depends on takes under five
minutes from a cold cache; the link takes the rest. A release framework is built with link-time
optimization, every module compiled and optimized together, and for this app that needs about
13 GB in the Gradle daemon and another 3 to 6 GB in the linker it starts. No standard runner has
that much, so how long the link takes follows from the machine, not from the build's settings.
Measured with Xcode 26, in September 2026:

| Machine | Link | Swap in use |
|---|---|---|
| `macos-latest`: M1, 3 cores, 7 GB | 26 min | 4.4 GB |
| `macos-latest`: M2 Pro, 5 cores, 14 GB | 10 min | none |
| `macos-15-intel`: 4 cores, 14 GB | 22 min | 4.2 GB |
| A developer's M4 Max, 14 cores, 36 GB | 5 to 6 min | |

`macos-latest` hands out either of the first two. Of 21 jobs measured in one evening, on
2026-09-28, 7 were given the M2 Pro; the pinned labels (`macos-26`, `macos-15`, `macos-14`) gave
the M1 in all 25.

`ios-build` runs on `xcode-27` since December 2026 ([why](#macos-runners)), which gives up the chance of
an M2 Pro. Three unsigned archives of the Release app there, all on the M1, took 17, 21 and 25 minutes in
all, the link and the Swift build included; release 2.16.0's whole `ios-build` job took 33 minutes on
`macos-latest`'s M1. The job's first step says on the run's page which machine it got.

What was measured and ruled out, each of them once, with the heap of 8 GB `gradle.properties`
asks for as the baseline:

| Change | On the M1 runner | On the Intel runner | On the M4 Max |
|---|---|---|---|
| Heap of 6 GB | 16% slower | 43% slower | 8% slower |
| Heap of 5 GB | | | runs out of heap |
| Heap of 12 GB | | | no change |
| Parallel collector, heap of 6 GB | not done after an hour | | not done after 18 minutes |
| G1 returning unused heap (`G1PeriodicGCInterval`, `MaxHeapFreeRatio`) | no change | 21% slower | no change |

The last one does lower the daemon's peak from 13 GB to 8.7 GB on the M4 Max. With 7 GB the link
swaps either way. The Intel runner is no way out either: its link is four minutes shorter, and
everything else on it is slower.

What would shorten it, each at a price that is not the build's to pay on its own:

- **A larger runner.** `macos-latest-xlarge` is the M2 Pro above, every time, but has Xcode 26, which
  `ios-build` refuses: it would take `xcode-27-xlarge`, not measured here. They are billed per minute
  on a public repository too, and need a plan that offers larger runners.
- **The release binary cache** (`kotlin.native.binary.enableReleaseBinaryCache`). Each module is
  compiled into a cache of its own instead of all together: 10 minutes on the M1 instead of 26,
  7 on the M2 Pro instead of 10, 37 seconds locally once the caches exist. It gives up link-time
  optimization across modules, the static framework grows from 287 MB to 444 MB, and Kotlin's
  documentation still calls its runtime performance a work in progress. That changes what ships.

Xcode buffers the output of the build phase that runs Gradle, so the release's log cannot tell
compiling from linking. To measure the link again, run the task on its own with `--profile`.

## React web app

`web.yml` checks the React app in `web/` (see
[native UI migration](architecture/native-ui-migration.md#the-react-web-app)): it builds the site
the way `web-site.yml` publishes it, with `scripts/build_web_site.sh` (the shared JS library with
`./gradlew :shared:jsBrowserProductionLibraryDistribution`, then `npm ci` and `npm run build`, which
typechecks before `vite build`), then runs lint and the Vitest tests. `web/package.json` depends on
the library's build folder (`file:`), so the Gradle build has to come first. Any Kotlin change can change the library or
its TypeScript definitions, so it runs on changes to the shared modules and the build as well as
`web/`, and skips Markdown-only ones. It is not a required check; `merge-when-green` waits for it.
Its job keeps the default cache switch (it writes on `main`, reads on pull requests) rather than
`GRADLE_CACHE_READ_ONLY`, which is for jobs that barely use Gradle: it compiles every module's js
target, which no other job's entry holds, so its own entry on `main` is what spares pull requests a
cold build.

`web-site.yml` builds the public website from `web/`: it runs only by hand (`workflow_dispatch`),
only on `main`, in the `Production` environment, whose approval guards the `LOCAL_PROPERTIES` secret.
A stable release deploys the site too, from the same steps (the `web-deploy` action), in
`release.yml`'s `react` job, at the released version and with its notes
([release process](release-process.md)). `web-site.yml` is for publishing `main` between releases,
never while one is going: until its merge-back lands, `main` still has the previous version.
BuildKonfig bakes local.properties' keys into the shared library as plain strings that anyone can
read in the published bundle, so the job writes only the keys a browser may see
(`scripts/build_web_site.sh --write-properties`, which keeps its `BROWSER_KEYS`), and fails on an
empty secret or when one of its `REQUIRED_KEYS` has no value. The RevenueCat Web Billing pair comes from the
repository secrets `REVENUECAT_WEB_BILLING_API_KEY` and `REVENUECAT_WEB_PURCHASE_LINK`, which win over
`LOCAL_PROPERTIES`.
It then runs `scripts/build_web_site.sh` (the library, `npm ci` and
`npm run build`), lint and the Vitest tests, uploads the build's source maps to Firebase Crashlytics and deletes
them (below), uploads `web/dist` as the `web-site` artifact, and
deploys it with `wrangler pages deploy` to the Cloudflare Pages project `bible-planner-web`, served at
`https://web.bibleplanner.app` (added under the Pages project's Custom domains, which Cloudflare
needs before it serves the domain, plus a CNAME at the domain's DNS host to
`bible-planner-web.pages.dev`; the workflow sets up neither).
The deploy reads the Production environment's `CLOUDFLARE_API_TOKEN` (an account token with
Cloudflare Pages: Edit) and `CLOUDFLARE_ACCOUNT_ID`; without them the job warns and only uploads the
artifact (the release's job fails instead). wrangler is pinned to an exact version, since it runs
with the token, and both deploy jobs share the `web-deploy-production` concurrency group, so a second deploy
waits rather than cancelling one that is deploying. GitHub keeps one pending job per group: a newer
deploy cancels the one already waiting, which has to be run again. `web/public/_headers`, which Vite
copies into `web/dist`, gives Pages the response headers: COOP and COEP (`credentialless`) so the
SQLite worker's fallback OPFS VFS gets `SharedArrayBuffer`, and an immutable cache for `assets/`.
The source maps go to Crashlytics with `firebase crashlytics:sourcemap:upload`, under the version the build baked in
(`node web/app-version.mjs`, see
[Crash reports on the web](architecture/native-ui-migration.md#crash-reports-on-the-web)), so the stack of an error
of that build is read back to its source. The step reads the Production environment's
`FIREBASE_CRASHLYTICS_SERVICE_ACCOUNT_JSON`, the key of a service account with the roles Firebase Telemetry Admin
Admin (`roles/firebasetelemetryadmin.admin`: the doubled word is its name), Storage Object User and Storage Bucket Viewer. Those roles can't create the bucket the maps go to
(`firebasecrashlytics-sourcemaps-<project number>-<location>`), so an Owner runs the upload once from a checkout
before the first deploy, which creates it. Crashlytics for the web is a preview, so a missing secret or a
failed upload, of every map or of some, only warns: the site is published and its errors are reported with minified stacks. The maps are
deleted from `web/dist` either way, before the artifact and the deploy, since they hold the app's source.
firebase-tools is pinned to an exact version, as wrangler is.
`index.html` loads the hashed bundles in `assets/`, which a host can cache for good, and the app
fetches the files of `web/public` (the fonts) with relative URLs, so the site is served from the
domain's root. The app never changes the URL, so it needs no rewrite of other paths to `index.html`. Its job
is named `react` like `web.yml`'s, since the Gradle cache is keyed by the job id: it restores that
job's entry on `main`, which holds the same js targets, and reads `GRADLE_CACHE_READ_ONLY` so it
never writes over it.

## Windows app

`windows.yml` runs on `windows-latest` when the Windows app, the shared code or the Android texts it reads change. It
tests the bridge and the modules whose JVM code depends on how Windows names files, collects the bridge's jars, tests the
C# client library and builds the app. Then it builds the installer, signs it with a certificate made for the run, installs it and
waits for the reading plan to show (`windows/app/Package/check-install.ps1`). Last, it compiles the bridge
with the sample reading of the README's image, which only the capture builds otherwise. See
[The Windows app](architecture/windows-app.md).

`windows-package.yml` builds the package for the Microsoft Store. It runs only by hand, on `main`, in the
`Production` environment, since it bakes the production keys in. `scripts/write_windows_package_properties.sh`
keeps only the keys the app needs and fails, naming them, when one is missing. The ones `LOCAL_PROPERTIES` doesn't have can
be secrets of their own: `REVENUECAT_WEB_BILLING_API_KEY`, `REVENUECAT_WINDOWS_PURCHASE_LINK`, `GA_MEASUREMENT_ID`,
`GA_MEASUREMENT_API_SECRET` and `SENTRY_DSN`. The package is the `windows-package` artifact, kept for a day.

## Translations check

The `check-translations` job of the `translations` workflow is a required check, so it has no `paths` filter: it starts
on every pull request, and its `Look at what the change touches` step
(`scripts/ci/translations-look-at-what-the-change-touches.sh`) decides which of the other steps run. A change to none of
their files takes a few seconds. On `main` they all run. A check that starts to read another file needs that file added
to its group in that script, whose tests (`node --test scripts/ci/translations-look-at-what-the-change-touches.test.mjs`,
in `build-and-test`) hold each step to its group. The checks of the strings are in
[code-quality.md](code-quality.md#string-resources).

## Release notes check

The `check-translations` job also checks the release notes, when the change touches them or the scripts and workflows
that handle them:
`scripts/check_release_notes.py` on the bundled JSON files,
`node scripts/release/release-notes.mjs check` on the fragments pull requests leave in
`release-notes/unreleased/` (and on a version added by hand to the bundled files), and the script's tests
(`node --test scripts/release/release-notes.test.mjs`), which also hold `release.yml` to folding
the fragments in every job that packs or reads the notes, and run the script that sends a version's
notes to the site against a site made for the test. Node comes with the runner image, and
the script has no dependencies. See [release-notes.md](release-notes.md).

The same job runs `scripts/store-screenshots/watch-listing.test.mjs`, so a change to the listing text alone, which
`build-and-test` skips, can't leave [the watches' paragraphs](store-listing-metadata.md#the-watches-paragraph) without
their heading or over the stores' limit.

## Dependency updates

[Renovate](https://docs.renovatebot.com/) proposes the new releases of every platform: the Gradle catalog, the
settings plugins and the Gradle wrapper, the npm packages of `web/` and of the Room web worker, the Swift packages of
the Xcode project (a regex manager in `renovate.json`) and of `iosApp/exportedNativeBridge/`, and the `uses:` of the
workflows and actions. It runs as the Mend Renovate GitHub App, free, which has to list this repository among the ones
it can access; `renovate.json` is its whole configuration. It replaced Dependabot, which only bumped the two
Quartel-Enterprise actions.

- Every minor and patch goes in one pull request a week, `chore: bump the libraries of every platform`, opened on
  Monday before 9:00 (São Paulo). A major gets a pull request of its own, so its breaking changes are fixed apart from
  the rest; the packages that must share a version (React, Tailwind, GoogleSignIn) move their major together.
- The ai-review refs move together in one pull request, the ktlint ruleset and its action in another, and
  copied-code-check in one of its own, all as soon as a release ships.
- The stability rule and the pins are those of the `bump-versions` skill: a stable release only moves to a newer
  stable one; `@js-joda/core` follows kotlinx-datetime by hand; `typescript` and `@types/node` stay on their majors;
  the CI runtimes, the runner labels and the Android SDK levels change only when the build needs them.
- Renovate's pull requests get ai-review like a person's: `ai-review.yml` lists `renovate` in the action's
  `allowed-bots`, without which claude-code-action refuses a run a bot started and the `review` job fails.
- Renovate never merges. Its pull requests run the checks like any other: read the release notes it links, fix what
  breaks on the branch (or run the `bump-versions` skill for a major that needs code changes), and add
  `merge-when-green`. Once anyone (or ai-review's fix commit) pushes to a Renovate branch, Renovate stops rebasing it:
  merge `main` into it by hand instead, and never tick the pull request's rebase checkbox, which would throw those
  commits away.
- Renovate edits `project.pbxproj` but not `Package.resolved`. When a Swift package moves, resolve it on the branch and
  commit the result: `xcodebuild -resolvePackageDependencies -project iosApp/iosApp.xcodeproj -scheme iosApp`.
- The Dependency Dashboard issue is off (the `:disableDependencyDashboard` preset), so Renovate opens only pull
  requests, on the schedules above: for a bump now, run the `bump-versions` skill. What Renovate skipped or failed is
  in the repository's logs on the
  [Mend Developer Platform](https://developer.mend.io/github/Quartel-Enterprise/bible-planner-client). A
  "Maven Central rate limiting" warning there is Maven Central answering Mend's servers, shared by every user of the
  app, with 429s. The `mavenContent` filters of `settings.gradle.kts` only say what Google's repository serves, so
  Renovate would also ask Maven Central for the `androidx`, `com.android` and Google libraries and plugins it doesn't
  have: a package rule in `renovate.json` looks those groups up on Google's repository alone. Renovate asks no other
  repository for what that rule matches, so it lists fewer groups than `settings.gradle.kts`: add a group there only
  after checking that Google's repository has its newest release (`com.google.devtools.ksp` and
  `com.google.android.horologist` are on Maven Central). A warning left for a library of Maven Central needs nothing:
  the next run looks it up again. Only an invalid `renovate.json` still opens an issue, "Action Required: Fix
  Renovate Configuration", and Renovate stops until it is fixed.

To check a change to `renovate.json` before it merges:
`npx --package renovate@latest renovate-config-validator --strict renovate.json`.

## Adding a workflow

- Decide whether it belongs on every pull request. A slow or flaky test workflow goes
  [off the pull request path](#tests-off-the-pull-request-path) instead, like `ui-tests`: the same
  triggers, `pr` input, job `if` and checkout `ref`, plus an entry in the list `run-ui-tests.yml`
  dispatches and in the `run-ui-tests` check and both lists of `merge-when-green.yml`.
- Scope it with `paths` or `paths-ignore`, so a docs-only change doesn't run a build — unless it is
  a required check, which GitHub never reports for a workflow skipped by path filtering.
- Use per-ref `concurrency` groups, and on `main` never cancel a run in progress if it writes a
  Gradle cache: a cancelled run saves no cache. Pull requests still cancel theirs, so such a
  workflow sets `cancel-in-progress: ${{ github.event_name == 'pull_request' }}` rather than `false`
  (see [Concurrency on main](#concurrency-on-main)).
- If it builds or tests the app on pull requests, start it with the `review-gate` job, with the
  same `pull_request` types and `if` as the other callers, and make its other jobs need it (see
  [Fixes and the review gate](#fixes-and-the-review-gate)). Add it to both lists of
  `merge-when-green.yml` too (see [Merge when green](#merge-when-green)).
- If it has a macOS job on pull requests or on `main`, add it to the `workflow_run` list of
  `rerun-unassigned-jobs.yml` and to the runs `retry-unassigned-jobs.yml`'s script looks at, which
  are `ios-app`'s alone (see [macOS runners](#macos-runners)), and ask for no Mac on a change
  no Apple target compiles, as `ios-app`'s `changes` job does (see
  [What a change reaches](#what-a-change-reaches)): macOS runners are the ones pull requests wait for.
- Set up Gradle through `./.github/actions/gradle`, pass `secrets.GRADLE_ENCRYPTION_KEY`, and pick
  one of the two cache switches above if the job is not a default reader.
