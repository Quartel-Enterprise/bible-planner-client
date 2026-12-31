# Code quality

The project uses ktlint for formatting and style, extended with the custom rules in
[`Quartel-Enterprise/ktlint-rules`](https://github.com/Quartel-Enterprise/ktlint-rules). What those rules enforce, and the
conventions behind them, is documented in [Code style](architecture/code-style.md).

## Running it

`scripts/ktlint.sh` runs the same check CI runs:

```bash
./scripts/ktlint.sh            # check (what CI runs)
```

```bash
./scripts/ktlint.sh --format   # autocorrect what can be autocorrected
```

The script is a small wrapper that comes from ktlint-rules and never changes here. It reads
`quare-ktlint-rules` in `gradle/libs.versions.toml` and downloads that release's runner, the ruleset jar,
and the ktlint CLI the release is built against, once per version into `~/.cache/ktlint`. There is no
Gradle ktlint task: the CLI checks the files on disk without configuring the build.

The runner comes from the release tag on GitHub, trusted the same way as a GitHub Action pinned to a tag
(ktlint-rules releases are immutable, so a tag can't be moved). The jar and its POM come from Maven Central
and the runner refuses them unless they are signed by the Quare release key. CI always checks the signature;
a machine without gpg falls back to the `.sha1` checksum with a warning, which catches a corrupt download but
not a tampered one, so install gpg (`brew install gnupg`) to get the same guarantee locally.

The ktlint plugin for Android Studio can show the violations while typing; its setup is in the
[ktlint-rules README](https://github.com/Quartel-Enterprise/ktlint-rules#in-the-ide).

## Changing a custom rule

The rules are shared with the other Quare projects, so a new or changed rule goes to
[ktlint-rules](https://github.com/Quartel-Enterprise/ktlint-rules) first. To try it here before it is
released, build the jar there (`./gradlew jar`) and point the script at it, from any directory:

```bash
KTLINT_RULESET_JAR=~/StudioProjects/ktlint-rules/build/libs/ktlint-rules-<version>.jar ./scripts/ktlint.sh
```

Once it is released, bump the version in its two places, together: `quare-ktlint-rules` in the catalog,
which picks the rules and the runner everywhere, and the `ktlint-rules` action ref in
`.github/workflows/static-analysis.yml`, which only versions the CI steps (the action warns when the two
differ). A ktlint upgrade is a ruleset release too: the ruleset picks the ktlint version, so it never
drifts from the rules.

Project-specific settings go in `.editorconfig` instead of the ruleset: turning a rule off for some
files, `ktlint_quare_composable_extra_suffixes` for a composable suffix only this app uses, or
`ktlint_quare_named_arguments_ignored_callees` for a Java or interop function the app calls by position. It
matches by simple name, so a Kotlin function of the same name is skipped too: add the name only to the section of
the source set the interop call is in (`androidMain`, `iosMain`, `jvmMain`, …), not to `[*.{kt,kts}]`.

## In CI

The `static-analysis` workflow runs the same script, through the ktlint-rules action, on every pull
request — and on every push to `main` — that touches a `.kt` or `.kts` file, the version catalog, the
ktlint script or `.editorconfig`.

## Copied code

`./scripts/cpd.sh` runs [jscpd](https://github.com/kucherenko/jscpd) on the production Kotlin and Swift and fails on
copied code `.jscpd-baseline.json` doesn't list, and on copied code it still lists after it was removed. The
`duplication` workflow runs it on every pull request and every push to `main`, with no paths filter, since `main`'s
ruleset requires it. The check is shared with the other Quare apps
([copied-code-check](https://github.com/Quartel-Enterprise/copied-code-check)). What it counts, the baseline and when to take a copy in are in
[DRY](architecture/dry.md#enforcement).

## Test coverage

[Kover](https://github.com/Kotlin/kotlinx-kover) measures the line coverage of the tests that run on
the `jvm` target (every module's `commonTest` and `jvmTest`), and two rules gate it, both at
**80%**:

- **The merged report.** Every measured module is merged into one report at the root and the total
  has to stay at or above the bar.
- **Each new file.** The total is an average, so a new file with no tests barely moves it.
  `verifyNewFilesCoverage` lists the `.kt` files added since the base branch
  (`git diff --diff-filter=A`) and holds each one to the same bar on its own. Files that are not in
  the report are skipped: the ones the filters below exclude, the ones with nothing to execute
  (interfaces, models without logic), and the platform source sets the `jvm` target does not
  compile (`androidMain`, `iosMain`, `mobileMain`).

```bash
./gradlew :koverVerifyCi :verifyNewFilesCoverage   # both rules (what CI runs)
```

```bash
./gradlew :koverHtmlReportCi                       # build/reports/kover/htmlCi/index.html
```

`verifyNewFilesCoverage` compares against `origin/main`; pass `-Pcoverage.baseRef=<ref>` for another
base. It reads the working tree, so a new file only needs `git add` to be seen, not a commit.

The colon matters: without it Gradle also runs the task of the same name in every module. `Ci` is a
Kover variant that holds only the `jvm` target, so the report runs each module's tests once instead
of once per Android build variant.

### What is measured

Only what a JVM test can reach. Left out:

| Excluded | How | Why |
| --- | --- | --- |
| `@Composable` and `@Preview` functions | annotation filter | no composable has a UI test the JVM runs, see below |
| `*.presentation.content`, `*.presentation.component`, `*.presentation.screen.content`, `*.presentation.screen.component` | package filter | composable-only packages (the reader keeps its screen under `presentation/screen`); the annotation filter leaves their top-level `Dp` constants behind |
| `*.di` | package filter | Koin modules: wiring, no behaviour of their own |
| `*.presentation.*Root`, `*.presentation.*Navigation` | class filter | the `EntryProviderScope` extensions that hand a route to a screen |
| `*_Impl`, `$$serializer`, `ComposableSingletons`, `$DefaultImpls`, `*.generated.files.*`, `*.generated.strings.*` | class filter | generated by Room, kotlinx.serialization, the Compose compiler and the `bundledFiles` and `bundledStrings` plugins (`BundledFiles`, `BundledStrings`) |
| `*.generated` | package filter | the BuildKonfig objects each module generates |
| `:core:*:testing`, `:shared:testing` | Kover is not applied (`configureCoverage` in `build-logic`) | the fakes and the end-to-end harness tests share: test code that lives in `commonMain` only so other modules can depend on it |
| `:shared`, `:webBridge`, `:androidApp`, `:wearApp`, `:watchShared` | they don't use the multiplatform convention plugin | app entry points, the iOS umbrella and the web's presenters, which only compile for JS |
| `com.quare.bibleplanner.tools.agentcli.MainKt` | class filter | the [agent CLI](agent-cli.md)'s entry point, which starts the whole app against the real backend |
| `com.quare.bibleplanner.windows.bridge.MainKt` | class filter | the same for the [Windows app](architecture/windows-app.md)'s process |

The filters and both rules live in the root `build.gradle.kts`; the modules only apply the plugin,
through `bibleplanner.kotlin.multiplatform`. A new module is measured as soon as it uses it;
`:tools:agent-cli` and `:windows:bridge`, plain JVM modules, call `configureCoverage()` themselves.
Excluding more code is a change to that table and to the filters, reviewed like any other: the
default for new code is to be measured and tested.

No Compose UI test is left in the report: the shared screens they covered are gone with Compose Multiplatform, and
so is the `desktop` job of `ui-tests` that ran them. That loses nothing, since what they exercised is the composables
the filters leave out. Measuring the composables would take both back: UI tests in the coverage run and the two
filters gone.
With both, the merged report dropped from 95% to 67% (September 2026): the seven screens that had UI tests
sat between 70% and 84%, and about thirty modules whose UI had no tests pulled the total down.
Chat, the paywall, the verse actions and the profile editor were the largest of them. Revisit it once
enough of that UI is covered to clear the bar.

Branch coverage is reported but not gated: `@Serializable` classes carry generated branches
(`write$Self`, the synthetic constructor) that no test of ours should chase.

### In CI

The `unit-tests` job of the `build-and-test` workflow runs `jvmTest` (without the UI tests) and both rules in one Gradle
call with `--continue`, so a coverage failure doesn't hide a test failure, and uploads the HTML
report as the `coverage-report` artifact. On a pull request it first fetches the tip of the
base branch, which the depth-1 checkout does not bring, so the new-files rule has something to diff
against. The `build` job of the same workflow assembles `:androidApp:assembleRelease` and `:wearApp:assembleRelease` — the only
variant R8 runs on, so a missing keep rule fails there instead of on a device. It builds with the placeholder `google-services.json` that
`scripts/write_placeholder_google_services.sh` writes, since the real one lives only in the
`Production` environment, which needs a manual approval.

## Module graph

The dependencies between Gradle modules are checked by
[modules-graph-assert](https://github.com/jraska/modules-graph-assert), configured in the
`moduleGraphAssert` block of the root `build.gradle.kts`. It only looks at production source sets
(test-only dependencies are ignored) and enforces the layering: `:core:provider:koin` is the composition
root and the only core module allowed to depend on `:feature:*`. No feature or other core module may depend on it, a feature never depends on another feature, and no production code depends
on a `:testing` module (they hold the fakes tests share) — see
[Module structure](architecture/module-structure.md#dependency-rules) for where shared code goes
instead.

```bash
./gradlew assertModuleGraph                  # run every check (what CI runs)
```

The height of the graph (its longest dependency chain) is not enforced, since part of it is the
intentional composition root. Keep an eye on it instead, as a deeper graph compiles less in
parallel. Splitting every `core` module into api and impl to flatten it was measured and not adopted: see
[Measured and not adopted](architecture/module-structure.md#measured-and-not-adopted).

```bash
./gradlew generateModulesGraphStatistics     # module count, edge count, height, longest path
```

```bash
./gradlew generateModulesGraphvizText -Pmodules.graph.of.module=:feature:day
```

A new dependency that breaks a rule means the code is in the wrong module, not that the rule needs
an exception: move the shared piece down to a `:core:*` module, or have the composition root hand
it over, instead.

The `module-graph` workflow runs `assertModuleGraph` on every pull request — and on every push to
`main` — that touches a Gradle build script, `build-logic` or the version catalog: the only files
that can change the module graph. It is a separate workflow so that Kotlin-only changes skip the
full Gradle configuration it needs.

## Shared source sets

A target compiles the source sets it is made of (`commonMain`, `appleMain`, `watchosMain` and its own) together, against
its own libraries. Code that holds for each target on its own therefore passes every target's compilation, and still
doesn't compile as the source set those targets share. It has happened in two ways:

- **A number of two widths.** `NSInteger` and `NSUInteger` are 32 bits on `watchosArm64` and 64 on every other Apple
  target (see [the three slices](architecture/watchos-app.md#the-three-slices)). In a source set shared by both, the
  declaration that names one (a status code, a search path directory, a dispatch time) needs
  `@OptIn(UnsafeNumber::class)`, on the smallest declaration that does. Keep such a type out of a public signature,
  or every caller needs the opt-in too: `resolveUserDocumentsDirectory()` and its siblings in `:core:utils` take no
  `NSSearchPathDirectory` for that reason.
- **A function a library declares per platform.** androidx.sqlite's `execSQL` suspends on the web and doesn't
  elsewhere, so common code has none; `androidx.sqlite.async.executeSQL` is the one it can call.

Every app still builds from such code. What fails is `./gradlew assemble`, the only task that also compiled the shared
source sets. `compileSharedSourceSets`, registered in the root `build.gradle.kts` for every Kotlin Multiplatform module,
compiles them and nothing else:

```bash
./scripts/heavy-check.sh ./gradlew compileSharedSourceSets                # every module
./scripts/heavy-check.sh ./gradlew :core:utils:compileSharedSourceSets    # one module, and the modules it depends on
```

A module's shared source sets are compiled against those of the modules it depends on, so its task compiles theirs
too, every one of them: the task graph of `:watchShared:compileSharedSourceSets` has the `iosMain` of the modules the
watch uses, which no watch source set sees (compare the two with `--dry-run`). The `watchos` job of `build-and-test`
relies on that: it runs `:watchShared:compileSharedSourceSets`, which covers the modules the watch framework is made of.
Those are the modules with Apple targets of both widths (the `:testing` modules aside, which have `commonMain` alone),
so a number of two widths can't break anywhere else; a function declared per platform can, in the other modules, and
only the task for every module tells. It isn't in CI for its cost, measured on `ubuntu-latest` in December 2026,
starting from nothing as that job does:

| | Time it adds to the `watchos` job |
|---|---|
| The watch framework's modules, in the Gradle run that compiles the slices | 1 min (58, 61 and 173 s over a step of 3.5 min) |
| The same, as a Gradle run of its own | 2 min 20 s |
| Every module, in the Gradle run that compiles the slices | 3 min 50 s |
| Every module, as a Gradle run of its own | 4 min, and 4 min 40 s in a job of its own |

Most of it is not compiling: Gradle takes 75 s to work out the task graph of every module's shared source sets, and
the Kotlin/Native commonizer, which builds the Apple libraries those source sets are compiled against, half a minute.
Neither is kept between runs, since the job saves no cache (see [Gradle cache](ci.md#gradle-cache)). The job still
ends before `build`, the one pull requests wait for. Run the task for every module after a change to a library's
version or to a module's targets.

## String resources

Two scripts guard the `strings.xml` files, and the `translations` workflow runs them on every push to
`main`, and on the pull requests that touch a `strings.xml` or, for the second one, code that reads a string:

```bash
python3 scripts/check_translations.py   # every string exists in values-pt-rBR and values-es
python3 scripts/check_unused_strings.py # every string is referenced by the code
```

The same workflow runs `python3 scripts/check_ios_translations.py`, on the pull requests that change the SwiftUI screens' tables: every
`.strings` and `.stringsdict` table in the `en.lproj` of `iosApp/iosApp` and `iosApp/watchApp` must exist in `pt-BR.lproj` and
`es.lproj` with the same keys, and each key (each plural variant, in a `.stringsdict`) must use the same
format specifiers in every language.

`check_unused_strings.py` reports a string no code references anymore, so a leftover of a removed
feature doesn't keep being translated. A shared string (`bundledStrings/values/strings.xml`) counts as used
when some Kotlin file that imports its module's `BundledStrings` reads `BundledStrings.<name>`; an
Android `res/` string when some code references `R.string.<name>` or some XML `@string/<name>`.
Android Lint's `UnusedResources` can't do this: it doesn't see the `BundledStrings` reads.

When it fails, delete the reported strings from `values/strings.xml` and from every translation next
to it.
