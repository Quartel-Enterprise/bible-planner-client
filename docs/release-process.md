# Release Process

This document explains how Bible Planner is released to the **Google Play Store**, the
**Apple App Store**, the **Mac App Store**, the **Microsoft Store** and the website, **web.bibleplanner.app**, through the automated pipeline defined in
[`.github/workflows/release.yml`](../.github/workflows/release.yml).

## Overview

A release is a single manual action: you run the **release** workflow from the GitHub Actions
tab. The pipeline resolves the version from the [release notes](release-notes.md) the pull requests
left, pauses for your approval, builds and uploads the mobile apps with those notes, deploys the website at the same version, and then tags
the release and merges the version bump back into `main`.

Nothing is created or published before you approve the run, and the stores' credentials live in the
`Production` GitHub Environment — only jobs that pass the approval gate can read them. The few secrets outside it are
in the [configuration reference](#configuration-reference).

## Pipeline at a glance

```mermaid
flowchart TD
    A([Trigger: Run workflow]) --> B[plan<br/>resolve version]
    B --> G{{Production gate<br/>manual approval}}
    G -->|rejected| X([Run stops — nothing built])
    G -->|approved| D1[android-build<br/>AAB]
    G -->|approved, wear on with android| WB[wear-build<br/>watch AAB]
    WB --> WU[wear-upload<br/>Google Play, watch track]
    D2 --> WU
    D3 -.->|waited for, never blocks| WU
    G -->|approved| E1[ios-build<br/>IPA]
    G -->|approved| V[ios-prepare-version<br/>editable App Store version]
    G -->|approved, macos picked| M1[macos-build<br/>.pkg]
    G -->|approved, macos picked| MV[macos-prepare-version<br/>editable Mac App Store version]
    D1 --> D2[android-upload<br/>Google Play]
    D2 -->|screenshots on only| D3[android-screenshots<br/>render + one upload per locale]
    E1 --> E2[ios-upload<br/>binary to App Store Connect]
    E2 --> E3[ios-submit<br/>listing + review submission]
    V -.->|never blocks| E3
    M1 --> M2[macos-upload<br/>binary to App Store Connect]
    M2 --> M3[macos-submit<br/>What's New + review submission]
    MV -.->|never blocks| M3
    G -->|approved, windows on, stable release of both phone apps| N1[windows-app<br/>.msix]
    N1 --> N2[windows-submit<br/>Microsoft Store, listing + certification]
    D2 --> F[finalize]
    E3 --> F
    M3 -.->|waited for, never blocks| F
    F -->|public release only| N2
    G -->|approved, public release of both phone apps only| W[react<br/>web.bibleplanner.app]
    F --> F1[Create release/X.Y.Z branch + version bump<br/>stable: folded notes, fragments removed]
    F1 --> F2[Open + squash-merge the merge-back PR into main]
    F2 --> F3([Publish GitHub Release X.Y.Z])
    F3 -.->|stable only, never blocks| S[site-release-notes<br/>notes to bibleplanner.app]
    S -.->|after every job, whatever its result| T[tell-telegram<br/>message to the owner]
```

| Job | Runner | Gated | What it does |
|-----|--------|-------|--------------|
| `plan` | ubuntu | no | Resolves the version from the release notes' fragments, records the commit it read them from, and shows the version in the run summary |
| `android-build` | ubuntu | yes | Checks out the commit `plan` read, folds the release notes, builds the signed AAB and saves it as a build artifact |
| `android-upload` | ubuntu | yes | Folds the release notes and uploads the AAB to Google Play with its "What's new" |
| `android-screenshots` | ubuntu | yes | Only with `screenshots` on. Calls the `store screenshots` workflow: one job renders the Play screenshots, then one job per locale uploads them |
| `wear-build` | ubuntu | yes | Only when the run has `wear` on, the default, and Android. Checks out the commit `plan` read, builds the watch's signed AAB and saves it as a build artifact |
| `wear-upload` | ubuntu | yes | Folds the release notes and uploads the watch's AAB to its own track on Google Play, with the phone's "What's new". Runs after `android-upload` and, when the run has them, `android-screenshots`, since Play keeps a single edit active per app, and only if the phone's upload succeeded. Nothing waits on it |
| `ios-build` | macOS (`xcode-27`) | yes | Checks out the commit `plan` read, folds the release notes, builds the signed IPA and saves it as a build artifact |
| `ios-upload` | macOS | yes | Uploads the IPA to App Store Connect — the binary only |
| `ios-prepare-version` | ubuntu | yes | Creates the editable App Store version next to `ios-build`, so App Store Connect has copied the previous version's screenshots into it long before `ios-submit`. Non-blocking |
| `ios-submit` | ubuntu | yes | Folds the release notes, updates the App Store listing and submits the uploaded build for review |
| `macos-build` | macOS (`xcode-27`) | yes | Checks out the commit `plan` read, folds the release notes, builds the Mac app signed for the Mac App Store and saves the `.pkg` as a build artifact. Only when the run picked `macos` |
| `macos-upload` | macOS | yes | Uploads the `.pkg` to the macOS platform of the iOS app's App Store Connect record — the binary only |
| `macos-prepare-version` | ubuntu | yes | Creates the editable Mac App Store version next to `macos-build`, as `ios-prepare-version` does. Non-blocking |
| `macos-submit` | ubuntu | yes | Folds the release notes, puts the Mac "What's New", description and keywords on the version and submits the uploaded build for review |
| `windows-app` | Windows | yes | Only with `windows` on, the default, in a stable release of both phone apps. Checks out the commit `plan` read, bumps the version, folds the release notes, builds the Windows app's `.msix` and saves it as a build artifact |
| `windows-submit` | ubuntu | yes | Only for a public release (production track, Android rolled out, `submit_for_review` on), once `finalize` has committed the version. Folds the release notes and sends the package, the listing's texts and "What's new" to the Microsoft Store ([below](#microsoft-store)). Nothing waits on it |
| `react` | ubuntu | yes | For a public release of both phone apps only (stable, production track, Android rolled out, iOS submitted for review). Needs only `plan`, so the site is live before the stores have the version, and a store job that is slow or fails doesn't hold it: checks out the commit `plan` read, bumps the version, folds the release notes and deploys the website with the `web-deploy` action, as `web-site.yml` does. Fails when the Cloudflare secrets are missing. Nothing waits on it. Don't run `web-site.yml` until the merge-back lands: `main` still has the previous version |
| `finalize` | ubuntu | no | Branch + version bump (for a stable version, with the folded notes and without the fragments it told), merge-back PR, GitHub Release |
| `site-release-notes` | ubuntu | yes | Sends a stable version's notes to the site through a pull request there. Nothing waits on it, and without its token it ends green with a notice ([below](#the-sites-release-notes)) |
| `tell-telegram` | ubuntu | no | Tells the owner on Telegram how the run ended, after every other job and whatever their results. Never fails the run ([below](#the-telegram-message)) |

## Retrying a failed run

**Re-run failed jobs** repeats whole jobs, never single steps, so every stage that can fail on
its own is a job of its own, and what one produces reaches the next as a build artifact. Retrying
picks up from the job that failed:

| What failed | What runs again | What does not |
|-------------|-----------------|---------------|
| `android-upload` | The upload | The AAB build |
| `wear-upload` | The watch's upload | The watch's AAB build, the phone's build and upload, the screenshots |
| `ios-upload` | The binary upload | The IPA build |
| One locale's upload job of `android-screenshots` | That locale's screenshot upload, then `wear-upload`, which waits for the screenshots and finds its bundle already on the track | The render, and the other locales' uploads |
| `ios-submit` | The listing update and the review submission | The IPA build, the binary upload, the screenshots |
| `macos-upload` | The binary upload | The package build |
| `macos-submit` | "What's New" and the review submission | The package build, the binary upload |
| `windows-submit` | The submission to the Microsoft Store | The package build |
| `react` | The website's build and deploy | Every store job |

Until the Play Console has the [Wear OS](#wear-os) form factor, `wear-upload` fails in every run with
`wear` on, the default. **Re-run failed jobs** then repeats it whatever else failed, and nothing with it:
no job waits on the watch's upload.

The jobs that depend on the retried one run again after it. Five of them are built for that:

- `ios-upload` and `macos-upload` look the build up on App Store Connect first and skip the upload
  when it is already there, since App Store Connect refuses a build number it has already taken.
- `android-upload` does the same on Google Play, which refuses a versionCode it has already
  taken. When a release on the track that isn't a draft already carries the versionCode, the job
  only updates the listing copy. When the bundle is only in the Play library, it puts that bundle
  on the track with the release notes, without uploading it again. A lookup that fails falls
  back to the upload.
- `wear-upload` does the same on the watch's track, without a listing to update: that is the phone's.
- `finalize` does nothing once the GitHub release is published, so a retry that comes after the
  release was tagged — a retried review submission, say — does not try to tag it a second time.

`react` doesn't wait for the stores, so when a store job fails the site already tells the new version, and
stays that way until the release is finished: re-run the failed jobs, or merge the fix and start a new run, which
deploys the site again. To take the site back meanwhile, roll the `bible-planner-web` project back to its previous
deployment in Cloudflare Pages. If the release is dropped, `web-site.yml` publishes `main`, which still has
the previous version.

`site-release-notes` runs again after `finalize` too, and sends nothing the site already has; it can
also be run on its own ([The site's release notes](#the-sites-release-notes)).

A retried `android-build`, `wear-build`, `ios-build`, `macos-build` or `windows-app` builds the commit `plan` read again, not `main` as it
is by then: a build that failed for something in the code needs the fix merged and a new run. The
other jobs check out `main`, so a lane fixed there (`fastlane/Fastfile`) reaches the retry.

The signed binaries are kept as artifacts for one day and the screenshots for seven, so a retry of a
job that reads them has to happen within that window. After it, start a new run, except for `windows-submit` ([Microsoft Store](#microsoft-store)). `ios-submit` and
`macos-submit` read none: they take the version and the build number from the bumped
`version.xcconfig`, so they can be run again later too.

`finalize` runs only when `android-upload` and `ios-submit` both succeeded. When the run picked
`macos`, it waits for `macos-submit` to end but runs whether or not the Mac got through: Google Play
already holds the run's versionCode, so the bump has to reach `main`. Re-run the failed Mac jobs
within the artifacts' day; `finalize` comes back after them and finds the release published. The screenshot jobs
are the exception to everything above: they never hold a release, see
[Store listing screenshots](#store-listing-screenshots).

### The Mac alone

`finalize` tags the release once both phone apps are in, also when the Mac's jobs failed. A Mac build
that needs a fix then catches up in a run of its own: merge the fix and start the workflow with `macos`
alone. `plan` takes the version and the build number of the last release, which `main` has, in place
of the next ones, and nothing is tagged or committed again. It refuses the run once
`release-notes/unreleased/` has a note, or once a pre-release moved `main`'s versionCode past the
release's: `main` then holds changes that version didn't ship, and the Mac goes out with the next
release.

It catches up only with a Mac build that never reached App Store Connect, one whose `macos-build` or
`macos-upload` failed. App Store Connect holds a build number once it took the package, even one it
then found invalid: `macos-upload` skips a build it already holds, so a fixed package of the same
number would never go up, and `macos-submit` would send the old one. A Mac build that needs a fix
after it was uploaded goes out with the next release.

```bash
gh workflow run release.yml -f android=false -f ios=false -f macos=true
```

## Triggering a release

1. Nothing to prepare for the notes: every pull request with a change people notice left its
   fragment in `release-notes/unreleased/` (see [Release notes](#release-notes-whats-new)).
   `./scripts/suggest-version.sh` prints the version they lead to. What merges after `plan` ran
   waits for the next version, code and note alike: the builds check out the commit `plan` read.
2. Open **GitHub → Actions → release → Run workflow**.
3. Fill in the inputs (all optional):
   - **version** — leave blank to auto-resolve, or type an explicit `X.Y.Z`.
   - **android**, **ios**, **macos** — the platforms to release: Google Play, the App Store and
     the Mac App Store. `android` and `ios` default to `true`; `macos` to `false` until the Mac App
     Store is set up ([Mac App Store](#mac-app-store)). At least one, and `macos` only with both
     `android` and `ios`, or [alone](#the-mac-alone).
   - **wear** — `true` (default) also releases the Wear OS app, to the watch's track of the same
     name. A run without `android` leaves it out. Until the Play Console has the form factor
     ([Wear OS](#wear-os)) its upload fails, which holds nothing of the phone's release.
   - **windows** — `true` (default) also releases the Windows app to the Microsoft Store, only in a stable release of
     both phone apps; any other run leaves it out ([Microsoft Store](#microsoft-store)).
   - **track** — Android Play Store track: `production` (default), `beta`, `alpha`, `internal`.
   - **complete_android_release** — `true` (default) rolls the Android release out, and the watch's when
     `wear` is on; `false` uploads them to the track as drafts you release manually from the Play Console.
   - **submit_for_review** — `true` (default) submits the iOS and macOS builds for App Store
     review and the Windows one for the Microsoft Store's certification; `false` only uploads them to App Store Connect / TestFlight (use it for test runs).
   - **screenshots** — `false` (default) leaves Play's listing screenshots as they are; `true` makes
     them again and uploads them, in a production release.
   - **prerelease** — `false` (default). `true` ships a beta that never reaches the public:
     the version is named `X.Y.Z-beta-N`, Android goes to the Play **internal** track, iOS (and
     macOS, when picked) to TestFlight without review, and the GitHub Release is marked as a
     **pre-release**. `track` and `submit_for_review` are ignored (forced to `internal` /
     off), and `android` and `ios` must both be on.

Alternatively, run `./scripts/release/release.sh` from the terminal — it asks for the same inputs
as a menu (with the same defaults) and prints the link to the dispatched run. The scripts take
the Mac's default from `MACOS_DEFAULT` and the watch's from `WEAR_DEFAULT` in `scripts/release/_common.sh`,
and Windows' from `WINDOWS_DEFAULT`, which match the workflow's. For a full production release on every platform with no prompts, run `./scripts/release/prod/release-prod-all.sh`;
for a pre-release beta with no prompts, run `./scripts/release/release-beta.sh`.
4. Click **Run workflow**.
5. The `plan` job runs and prints the resolved version in the run summary. The run then pauses
   on the **Production** environment.
6. Open the run, review the planned version, and **approve** (or **reject** and start over).
7. The build, upload and finalize steps run automatically.

In the examples, `macos: true` needs the [Mac App Store](#mac-app-store) set up first; until
then, leave it `false`. `wear: true` is the default: until the Play Console has the
[Wear OS](#wear-os) form factor, its upload fails and the run ends red, with the rest of it released.

### Example — full production release of 1.14.0

```text
version:                  (blank — auto-resolved to 1.14.0 from the release notes' fragments)
android:                  true
wear:                     true
ios:                      true
macos:                    true
windows:                  true
track:                    production
complete_android_release: true
submit_for_review:        true
screenshots:              false (true to refresh Play's listing)
```

### Example — safe test run (no production impact)

```text
version:                  (blank)
android:                  true
wear:                     true
ios:                      true
macos:                    true
windows:                  true (builds the package and sends nothing)
track:                    internal
complete_android_release: false
submit_for_review:        false
screenshots:              (ignored — no completed production rollout)
```

Android uploads to the internal testing track as a draft and iOS and macOS land in App Store
Connect / TestFlight without being submitted for review. The `finalize` job only runs when
`android` and `ios` are both on **and** `track = production` (or a pre-release), so a test run
creates no tag, GitHub Release or merge-back PR.

### Example — pre-release beta of 2.4.0

```text
version:                  (blank — auto-resolved, becomes 2.4.0-beta-1)
android:                  true
wear:                     true
ios:                      true
macos:                    true
windows:                  (ignored — stable versions only)
track:                    (ignored — forced to internal)
complete_android_release: true
submit_for_review:        (ignored — forced off)
screenshots:              (ignored — production only)
prerelease:               true
```

Unlike a test run, a pre-release **does** finalize: it tags `2.4.0-beta-N`, squash-merges a
versionCode-only bump back into `main` (the `versionName` in `version.xcconfig` stays at the
last stable until the real release) and publishes a GitHub Release marked as a **pre-release**.
The beta number `N` is computed automatically from the existing
`2.4.0-beta-*` tags. The `beta-N` suffix appears on the Android `versionName`, the tag and the
GitHub Release — Apple rejects suffixed version strings, so the iOS and macOS builds keep the
plain `X.Y.Z` and are distinguished in TestFlight by their build number (the `versionCode`). The store
"What's New" still comes from the plain `X.Y.Z` entry of the release notes, which a beta's jobs
fold from the fragments without committing it: the fragments stay in `main` until the stable
version.

## How the version is resolved

The `plan` job runs [`scripts/suggest-version.sh`](../scripts/suggest-version.sh), which picks
the version in this order:

```mermaid
flowchart TD
    A([Resolve version]) --> B{version input<br/>provided?}
    B -->|yes| C[Use the input]
    B -->|no| D{A new or improved note among<br/>the fragments of release-notes/unreleased?}
    D -->|yes| E[Minor bump of versionName in version.xcconfig]
    D -->|no: only fixed notes, or no fragment| F[Patch bump of versionName in version.xcconfig]
```

- The **`versionCode`** (Android) / **`CURRENT_PROJECT_VERSION`** (iOS) is always the current
  value **+ 1** — including for pre-releases, which is why each beta merges a versionCode-only
  bump back into `main`.
- The version comes from the notes, so the number and the "What's New" tell the same story:
  `versionName` in `version.xcconfig` is the last stable version, the fragments are what changed
  since it, and `betaOnly` notes don't count. See
  [The version a release gets](release-notes.md#the-version-a-release-gets).
- A major version is typed in the `version` input. The commits' prefixes are no longer read: a
  release with no fragment at all is a patch.
- `plan` also records the commit it read (`notes_ref`). The builds check it out and every later
  job folds its fragments, wherever `main` is by then.
- For a pre-release, the resolved `X.Y.Z` additionally gets a `-beta-N` suffix, where `N` is
  one past the highest existing `X.Y.Z-beta-*` tag.

## Release notes ("What's New")

Release notes are written by the pull requests, one **fragment** each in
`release-notes/unreleased/`, with a note's kind (`new`, `improved`, `fixed`), platforms and text in
`en`, `pt` and `es`. [release-notes.md](release-notes.md) has the format, which changes get one and
how a note is written; the `release-notes-updater` skill writes them, and the `translations`
workflow checks them (`node scripts/release/release-notes.mjs check`).

The apps, the stores and the GitHub release read three JSON files, keyed by version and grouped
into platform buckets:

```
feature/release_notes/src/commonMain/bundledFiles/release_notes/{en,pt,es}.json
```

```json
{
  "1.14.0": {
    "common": [
      "You can now change the app language from the 'More' screen."
    ],
    "android": [
      "Fixed content hidden behind the navigation bar."
    ],
    "ios": [
      "The tab bar now uses the system's own look."
    ]
  }
}
```

The buckets are `common`, `android`, `ios`, `desktop` (the Mac app), `web` and `windows`, all optional. Every
platform shows `common` followed by its own bucket, so a platform-specific note never reaches users
who can't see the change. In the app's release notes screen, a version with nothing for the current
platform is hidden.

Nobody edits those files for a new version. The release **folds** the fragments into them
(`node scripts/release/release-notes.mjs collect <version> --ref <commit>`), under the version's
plain `X.Y.Z` key, new notes first and fixes last:

- Every job that packs or reads the files folds first, in its own checkout: `android-build`,
  `ios-build`, `macos-build`, `windows-app` and `react` (the apps and the website bundle them), `android-upload`, `wear-upload`,
  `ios-submit`, `macos-submit` and `windows-submit` (the stores' text) and `finalize` (the GitHub release). They all
  fold the fragments of the commit `plan` read, and the builds check that commit out, so a pull request merged
  while the run waits for approval is in neither the build nor its notes; a test of the script
  fails when a job reads the notes without folding. The upload jobs and `finalize` check out `main`.
- A **stable** version leaves out the `betaOnly` notes. Its merge-back commits the folded files and
  removes from `release-notes/unreleased/` the fragments that commit had.
- A **pre-release** folds every note, and commits nothing of it: the fragments stay for the next
  beta and for the stable version.

[`scripts/check_release_notes.py`](../scripts/check_release_notes.py) runs in the `translations`
workflow and fails the PR when a bucket of the JSON files is unknown or empty, or when the three
languages disagree on versions, buckets or number of notes.

At release time the pipeline reads the entry for the version being shipped:

- **Google Play** — `common` + `android`, written as changelog files for every listing locale
  (`en-US`, `pt-BR`, `es-419`, `es-ES`, `es-US`).
- **App Store** — `common` + `ios`. The listing's locales are discovered at runtime via the App
  Store Connect API, and the notes are matched by language.
- **Mac App Store** — `common` + `desktop` (the Mac app's bucket), matched to the Mac listing's
  locales the same way. The Mac version's description and keywords go with them, from
  `fastlane/metadata/` ([Store listing metadata](store-listing-metadata.md#how-it-ships)). The macOS
  platform's first version has no "What's New", so it is submitted without one.
- **Microsoft Store** — `common`, in the listing's three languages
  ([`scripts/release/microsoft-store.mjs`](../scripts/release/microsoft-store.mjs)).
- **GitHub Release** — the English notes of every bucket, one section per platform
  ([`scripts/github_release_notes.py`](../scripts/github_release_notes.py)), above GitHub's
  generated list of pull requests.

If there is no fragment, and so no JSON entry for the version, the build still ships — the store
"What's New" is just left unchanged, and `ios-submit` and `macos-submit` leave the build
unsubmitted, since the App Store refuses a review without one. The Microsoft Store gets the generic text below. If the entry exists but has nothing for a store's platform, that store gets a
generic "Bug fixes and performance improvements" instead, so the iOS submission for review isn't
held back by a release whose notes are all for other platforms.

## Store listing screenshots

A production release started with `screenshots` on also refreshes Play's listing screenshots,
through the `store screenshots` workflow once the AAB is on the production track with a completed
rollout. That job is non-blocking, so a failure never holds the binary. It is off by default, and
the listing then keeps the screenshots it has. The workflow can't draw them for now, since it has no access to the
illustrated covers: its render fails, and Play's set is made and sent by hand
([The covers](store-listing-screenshots.md#the-covers)).

The App Store's are not part of the release: they are captured from the SwiftUI app on a Mac's
simulator, looked at, and sent by hand through the `app-store-screenshots` workflow **before** the release is
dispatched (see [Sending a set made on a Mac](store-listing-screenshots.md#sending-a-set-made-on-a-mac)).
`ios-prepare-version` creates the version right after the gate, and App Store Connect copies the
previous version's screenshots onto it, so `ios-submit` submits with those when nobody uploaded new
ones. The Mac's are captured from the Mac app's window and go in the same set, onto the Mac's version. The `submit` lane leaves the build unsubmitted when a locale has no screenshots at all, which
Apple would refuse to review: upload that locale's, then submit from App Store Connect or re-run
`ios-submit`.

Play's uploads are one job per locale, run one after the other: each locale goes up on its own, so
a locale the store refused is the only one a retry sends again, and the ones already uploaded stay
where they landed. The order is forced by Play, which keeps a single edit active per app.
How the images are generated, edited and republished between releases is covered in
[Store listing screenshots](store-listing-screenshots.md).

## Play Data safety

The Play Data safety form is versioned too, in `fastlane/metadata/android/data_safety.csv`, the
Play Console's own export format (**App content › Data safety › Export to CSV**). After the AAB is
uploaded, `android-upload` runs `fastlane android upload_data_safety`, which posts the CSV through
the Google Play Developer API (`applications.dataSafety`) — on production releases only, never on
pre-releases or test tracks. To change the declarations, export the current CSV, edit it, and land
it here: the next production release sends it, and editing the console instead gets overwritten.

Not covered by any API, so still done by hand in the stores at release time: Play's **Ads**
declaration ("Contains ads", under App content) and the App Store's **App Privacy** labels (the
API key the pipeline uses cannot edit them).

### Foreground service declarations

Play's **Foreground service permissions** declaration (under App content) has no API either, and
every foreground service type needs its own entry. A build whose manifest adds a type, like
`mediaPlayback` in 2.12.0, fails `android-upload` with "You must let us know whether your app uses
any Foreground Service permissions". Play drops the whole upload, so the new type never reaches the
form, which only lists the types of bundles already on a release. To unlock it:

1. Download the `android-aab` artifact of the failed run and upload it under **Test and release ›
   Latest releases and bundles › Upload new version**. It goes into the library, not onto a track.
2. Create a draft release on the run's track with that bundle (**Add from library**) and save it.
   Its review step now reports the missing declaration; **Go to declaration** opens the form with
   the new type in it.
3. Pick the tasks and paste a link to a video of the feature using the service. A screen recording
   of the emulator, shared on Drive with anyone who has the link, will do. Save it.
4. **Re-run failed jobs** on the run. `android-upload` finds the bundle in the library and puts it
   on the track with the release notes, replacing the draft. It rolls the release out, or leaves
   it as a draft when the run had `complete_android_release` off. `finalize` tags the release after it.

A release finished in the Console instead is fine too. The re-run then finds it released, updates
only the listing copy, and lets `finalize` run.

## Wear OS

The watch app (`:wearApp`, see [wear-app.md](architecture/wear-app.md)) isn't in any store yet. What is ready:

- `fastlane android build_wear` builds its signed bundle, with the same `ANDROID_KEYSTORE_*` variables as the phone's,
  into `wearApp/build/outputs/bundle/release/`. Like the phone's signed build, it sends
  its R8 mapping to Crashlytics. The fastlane version is the one in `.github/actions/fastlane/action.yml`.
- `release.yml` builds it and uploads it in every run with Android, unless the run turns `wear` off: `wear-build` and
  `wear-upload` (`fastlane android upload_wear`), after the phone's upload. A watch that fails holds nothing of the
  phone's release. It goes to the watch's track of the run's `track`: `wear:production`, `wear:beta`, `wear:alpha` or, for
  `internal` and every pre-release, `wear:qa`, the API's name for internal testing
  ([APKs and tracks](https://developers.google.com/android-publisher/tracks)). No upload was ever tried: before step 3
  below Google Play has no track to take it.
- Its version code is the phone's plus 1,000,000, so the two bundles never compete for one. Google Play takes each code
  only once: a watch bundle that needs a fix after its upload waits for the next version code of the phone.

Google Play serves the watch from a release track of its own, on the phone's own listing. Left to do, the first time:

1. Try the debug build on a real watch, next to the phone's debug build: the lists below. No screen of it was ever seen on
   a device.
2. Before the release: check that the watch's paragraph in `fastlane/watch-listing/android/` still says what the app does
   ([The watches' paragraph](store-listing-metadata.md#the-watches-paragraph)), and check
   `fastlane/metadata/android/data_safety.csv` ([Play Data safety](#play-data-safety)). The watch collects what the phone
   does, without ads. The next release overwrites both in the console.
3. In the Play Console, under **Test and release › Advanced settings › Form factors**, add **Wear OS**. The console asks
   for a screenshot of the watch and a bundle on a test track, then for the dedicated release track and its terms
   ([Distribute to Wear OS](https://support.google.com/googleplay/android-developer/answer/13295490)). For the
   screenshots, run `node scripts/store-screenshots/prepare-pictures.mjs`, then `./scripts/heavy-check.sh ./gradlew :wearApp:testDebugUnitTest -PplayArt` and add the ones in
   `build/outputs/play-art-captures/wear/<language>/`, in the order of
   [Wear OS captures](store-listing-screenshots.md#wear-os-captures). Look at them first. For the bundle, take the
   `wear-aab` artifact of a run with `wear` on, whose `wear-upload` fails until this step is done, within the day the
   artifact is kept, and upload it to the test track by hand. Once
   the form factor is there, set
   `PLAY_HAS_WEAR_OS = true` in `fastlane/Fastfile` in a pull request: from then on a release with `screenshots` on, and the
   `store screenshots` workflow, send them with the phone's, and the releases add the watch's paragraph to the
   description. Run that workflow with `validate_only` on right after, since
   no upload of a watch's screenshots was ever tried. Play's copy only goes up with a release, so run one before step 7, which Google reviews against it.
   Start that release, and every full one until step 6 has passed, with `wear` off: it is on by default, and once the
   form factor takes the bundle a full release rolls the watch out to production, untried and without steps 4 and 5.
4. Declare the bundle's foreground service: the player uses `mediaPlayback`, as
   [on the phone](#foreground-service-declarations).
5. Under **App content › App access**, give the reviewers an account with Pro, and say that the watch is connected with it
   from the phone. Without an account the app only shows the connect screen.
6. Run a pre-release with `wear` on: both go to internal testing. Install the phone and the watch app from their internal testing tracks and go through the second list below.
7. Send it to production, with `wear` on in a full release. Google reviews a Wear OS app against its
   [quality list](https://developer.android.com/docs/quality-guidelines/wear-app-quality) before it shows up on watches.
8. Write the release note with that release, for every platform: connecting a watch starts on the watch, but its code can be
   typed in the Profile of the phone, the web and the Mac.

What to try with the debug builds. Both have to carry the same signing key, or the watch doesn't find the phone, and the
[App Check debug token](getting-started.md#register-your-app-check-debug-token-or-edge-functions-are-refused-android-ios-macos-web-windows-agent-cli)
has to be registered, or every episode is refused:

- Connecting: with the phone app open, closed, signed out, and not installed; then with a code.
- Signing out on the phone, and from Connected devices, with the watch app open and closed.
- Marking a reading in airplane mode, then turning the connection on with the app closed.
- The Tile and the complications: adding them, marking from the Tile, and how they look the next day.
- Listening to a chapter and to an episode: on headphones, on the watch's speaker (Android 15 on), with the headphones
  taken away, with the screen off, and the volume on the crown.
- The player's other buttons: the volume and the output in Sound, changed while it plays (below Android 15, in the Bluetooth
  settings), and the crown back on the volume once Sound or the options close.
- The next chapter and the next episode: playing, paused, and refused to a free account, which leaves the first one alone.
- Leaving the player while it plays: its icon on the watch face and in the recents, and the button on Today and Episodes. Each
  opens the player again, and none is left once it stops or the account signs out.
- Changing the Bible version, with "Sync across devices" on and off, and whether the phone follows.
- A Pro episode with and without Pro.
- Every screen with the largest text, on the smallest and the largest round watch.

What only the builds installed from Google Play can prove, since Play signs them and answers for them:

- Connecting with the phone in reach.
- An episode playing. When it says it can't be opened, look at App Check first: Firebase has to know the SHA-256 of the
  key Google Play signs with (**Test and release › App integrity**), which it already does for the phone.

## The iPhone widget's App Group

The widget with the day's reading ([home-widgets.md](architecture/home-widgets.md#iphone-and-ipad)) reads a file the app
leaves in the App Group `group.com.quare.bibleplanner.BiblePlanner`. `ios-build` signs with the profiles match keeps and never
changes them, so the release **fails to sign** when the group isn't in the account and in the two profiles that carry it.
This was done on January 2, 2027, and is only needed again if the group is lost. An admin of the team does it:

1. In [Identifiers](https://developer.apple.com/account/resources/identifiers/list/applicationGroup), **+** › **App Groups**:
   description `Bible Planner`, identifier `com.quare.bibleplanner.BiblePlanner`. Apple adds the `group.` in front, so don't
   type it. The watch's group, which ends in `.watchkitapp`, is another one and stays as it is.
2. In [the App IDs](https://developer.apple.com/account/resources/identifiers/list), for
   `com.quare.bibleplanner.BiblePlanner` and for `com.quare.bibleplanner.BiblePlanner.BibleDownloadWidget`: turn **App Groups**
   on, **Configure**, pick that group, **Continue** and **Save**. Apple warns that this invalidates the profiles of each.
3. Make the iOS profiles of those two ids again, from the repository root, in a real terminal: it asks for the match
   passphrase and for the Apple ID. It keeps the certificate and replaces only these profiles.

   ```bash
   LANG=en_US.UTF-8 LC_ALL=en_US.UTF-8 fastlane match appstore --force --app_identifier com.quare.bibleplanner.BiblePlanner,com.quare.bibleplanner.BiblePlanner.BibleDownloadWidget
   ```

4. The Mac app shares the first App ID, so its profile was invalidated too. Make it again:

   ```bash
   LANG=en_US.UTF-8 LC_ALL=en_US.UTF-8 fastlane match appstore --force --platform macos --app_identifier com.quare.bibleplanner.BiblePlanner
   ```

5. Check that the group is in both iOS profiles: this lists the files of the profiles on this Mac that carry it, and the two
   just made have to be there.

   ```bash
   find ~/Library -name '*.mobileprovision' -path '*Provisioning Profiles*' 2>/dev/null | while read -r file; do security cms -D -i "$file" 2>/dev/null | grep -q 'group.com.quare.bibleplanner.BiblePlanner<' && ls -l "$file"; done
   ```

A release started between steps 2 and 4 fails to sign, so do them in one go, with none running.

## Apple Watch

The watch app (`watchApp` and `watchWidgets` in `iosApp/iosApp.xcodeproj`, see
[watchos-app.md](architecture/watchos-app.md)) reaches people inside the iPhone app's own build, on the same App Store
listing, with the same version and build number: `iosApp` embeds it, so every iPhone release ships it. It has no input of
its own in `release.yml`, and leaving it out of a version would take it away from the people who have it.

`ios-build` signs it with the profiles of its two ids and writes `iosApp/watchApp/GoogleService-Info.plist` from the
`WATCH_GOOGLE_SERVICE_INFO_PLIST` secret, a Firebase app of its own. It fails when the secret or a profile is missing.

`iosApp/watchApp/PrivacyInfo.xcprivacy` declares the system calls Apple asks a reason for. A library that adds another of
[those calls](https://developer.apple.com/documentation/bundleresources/describing-use-of-required-reason-api) needs its
reason there. The data the watch collects is the iPhone's, without ads, so the listing's App Privacy answers cover it: the
account's, analytics events under a random id of the install, and crash reports
([Analytics and errors](architecture/watchos-app.md#analytics-and-errors)). `PrivacyInfo.xcprivacy` declares the events, and
Crashlytics' package its reports. `ios-build` already hands the build the keys of the events (`GA_MEASUREMENT_ID` and
`GA_MEASUREMENT_API_SECRET`), and `ios build` sends the watch's dSYMs to its own Firebase app.
`scripts/upload_dsyms.sh --watch` sends them by hand.

These exist already: the App IDs `com.quare.bibleplanner.BiblePlanner.watchkitapp` and
`com.quare.bibleplanner.BiblePlanner.watchkitapp.widgets`, their App Group
`group.com.quare.bibleplanner.BiblePlanner.watchkitapp`, where the app writes what the widgets draw, the App Store
profiles of both ids, the Firebase app, registered in App Check with **DeviceCheck**, and its secret. The Firebase API key
has no restriction to add the bundle id to.

Before the first release, in order:

1. Run the app on a real watch paired with an iPhone and go through the list below. Build both from Xcode, signed by the
   team: without a signature neither finds the other. `scripts/setup-local-app-check.sh` gives the debug build its token.
2. Send the [Apple Watch screenshots](store-listing-screenshots.md#apple-watch-captures), which App Store Connect requires of
   an app with a watch app: make the whole set and [send it](store-listing-screenshots.md#sending-a-set-made-on-a-mac)
   before the release: the `submit` lane leaves a build without them unsubmitted. In App Store Connect, give the
   reviewers an account with Pro, saying that the watch is connected with it from the iPhone. Without an account the app
   only shows the connect screen.
3. Try the TestFlight build on the watch before the release: only there does App Check answer for the real app. A
   pre-release puts it there without review and releases nothing to the public
   ([the beta example](#example--pre-release-beta-of-240)). Play episode 0.

What to try on a real watch. Screens were seen on the simulator with sample data, and nothing below was:

- Leaving the player while it plays: the button on Today and Episodes, and what the system shows on the watch face and in
  Now Playing with the wrist down and up. Nothing is left once it stops.
- Connecting: with the iPhone app open, closed, signed out and not installed, with the iPhone far away or restarted and
  still locked; then with a code.
- "Read on iPhone", at the end of a plan, with the iPhone app closed: its cold start has to answer within 10 seconds.
- Signing out on the iPhone, and from Connected devices, with the watch app open and closed.
- Marking a reading in airplane mode, then turning the connection on with the app closed.
- The Smart Stack widget and each complication: adding them, marking from the Smart Stack, and how they look the next day.
- Listening to a chapter and to an episode: choosing the headphones, taking them away, with the wrist down until the next
  one starts, from Now Playing, and the volume on the crown, also after closing the player's options.
- The output in the player's options: whether the system's player it opens lets another one be chosen while it plays.
- The next chapter and the next episode: playing, paused, and refused to a free account, which leaves the first one alone.
- Changing the Bible version, with "Sync across devices" on and off, and whether the iPhone follows.
- A Pro episode with and without Pro.
- Every screen with the largest text and with VoiceOver, on the smallest and the largest watch.

After the release, `watch_link_finished` with the `paired_phone` method is what says whether connecting through the iPhone works
(GA4, `platform = watchos`, among the web's events, since the stream is a web one), and the watch's app in Crashlytics has the errors. The reports read `platform`, `method` and
`result` from custom dimensions, registered on December 28, 2026 (**Admin › Data display › Custom definitions**): another
parameter needs one of its own, and GA4 doesn't fill in the days before.

## Mac App Store

The Mac app, the `macosApp` target of `iosApp/iosApp.xcodeproj`, is the macOS platform of the iOS
app's App Store Connect record: it has the iOS app's bundle id, `com.quare.bibleplanner.BiblePlanner`, so the two
are one universal purchase, with one name and the same subscriptions. Its versions follow iOS's:
the same `X.Y.Z` (`ensure_version!` renames the platform's first "1.0" version) and the same build
number, the `versionCode`, which each platform counts on its own.

### Mac App Store signing

`fastlane mac build` fetches, read-only, from the same `bible-planner-certs` match repository the
iOS build uses:

- the **Apple Distribution** certificate, which signs the app (`certs/distribution/`);
- the **3rd Party Mac Developer Installer** certificate, which signs the `.pkg`
  (`certs/mac_installer_distribution/`);
- the Mac App Store profile of `com.quare.bibleplanner.BiblePlanner`
  (`profiles/appstore/AppStore_com.quare.bibleplanner.BiblePlanner.provisionprofile`). match names it
  `match AppStore com.quare.bibleplanner.BiblePlanner macos`, and the lane reads the name from match.

Both certificates are already in the repository, Blitz Split's Mac app signs with them. The profile
is made once, on a Mac, by someone who can write to the repository and whose Apple account is an
admin of the team. The App ID is the iOS app's, `com.quare.bibleplanner.BiblePlanner`, which already has the
capabilities `iosApp/macosApp/macosApp.entitlements` asks for, **Sign in with Apple** and
**Associated Domains**. Then:

```bash
LANG=en_US.UTF-8 LC_ALL=en_US.UTF-8 fastlane match appstore --platform macos --app_identifier com.quare.bibleplanner.BiblePlanner --additional_cert_types mac_installer_distribution
```

Run it from the repository root, in a real terminal: it asks for the match passphrase
(`MATCH_PASSWORD`) and for the Apple account. Without `LANG`/`LC_ALL` the accent in "Antônio" breaks
fastlane. When the profile changes (a new capability on the App ID), run it again with
`--force`.

The Mac shares the iOS app's Firebase app too, since Firebase keys an Apple app by its bundle id.
`macos-build` decodes the iOS release's `GOOGLE_SERVICE_INFO_PLIST` secret into
`iosApp/macosApp/GoogleService-Info.plist`, replacing the placeholder the `ios-app`
workflow's `macos-app` job writes, and fails when the secret is missing. The Info.plist declares
`ITSAppUsesNonExemptEncryption` false, so App Store Connect doesn't hold the build for export
compliance.

### Before the first Mac release

The workflow's `macos` input defaults to `false` until these are done; set it to `true` in
`release.yml` and `MACOS_DEFAULT` in `scripts/release/_common.sh` once the first Mac release landed.
The Mac is released together with Android and iOS: its build takes the run's build number,
which only `finalize` commits, and `finalize` needs both phone apps. `plan` refuses `macos` with one of
them; [alone](#the-mac-alone), it only catches up with the last release.

0. The app itself is ready for the store: the App Sandbox (PR #1026; App Store Connect refuses a
   package without it) and purchases through StoreKit (PR #1028; review rejects the web checkout
   under guideline 3.1.1). Being the iOS record's macOS platform, it sells the iOS subscriptions
   through the iOS RevenueCat app and key, so purchases need no setup of their own
   ([Mac billing](setup_revenuecat.md#4-mac-billing)).
1. The App ID and the match profile, above.
2. The macOS platform of the iOS record, which the July 2026 spike added (its version starts at
   "1.0"). The name, subtitle, privacy policy, App Privacy and age rating are the record's, shared
   with iOS. The description, keywords and support URL belong to each platform's version, though.
   The release sends the description and the keywords from `fastlane/metadata`, and the
   `store-listing` workflow sends them between releases. App Store Connect copied the support and
   marketing URLs from iOS when it made the platform.
3. The Mac screenshots, through the `app-store-screenshots` workflow, which creates the version it is given
   ([Sending a set made on a Mac](store-listing-screenshots.md#sending-a-set-made-on-a-mac)).

The App Store Connect API key, the match passphrase and its SSH key are the iOS release's
secrets, unchanged.

## Microsoft Store

`windows-submit` runs [`scripts/release/microsoft-store.mjs`](../scripts/release/microsoft-store.mjs), which opens a submission as a
copy of the last one published, swaps the package, writes the texts of `windows/store-listing` and "What's new" (the notes for
every platform), and sends it to certification. Once certified it is public by itself.

- **Until the first version is out**, or while its secrets are missing, it sends nothing and ends green with a warning: Microsoft's API only
  takes an app with a submission published by hand. Upload the run's `windows-package` artifact within its day, as
  [Microsoft Store](microsoft-store.md#the-first-version) says.
- **A submission open in the Partner Center** stops it, one the Store refused included, since it may be somebody's work: finish or delete
  that one, then re-run the job.
- **Run again**, it does nothing for a version the Store already has. Once `finalize` is done a new run takes the next version, so when the
  package's day is over re-run `windows-app` in the same run: it builds the package again, and `windows-submit` follows it.
- **A release that leaves Android as a draft** sends nothing either, as it leaves the website alone: Windows would be public first. Its
  package can go up by hand.
- **It waits for `finalize`**, so a phone release that failed sends nothing: the run that fixes it takes the same version, which the
  Store takes only once.
- **A package the certification refuses** goes out fixed with the next release. Delete the refused submission in the Partner Center
  first, or it stops that one too. The Store only takes a version above the last one it published.

## Approval gate

The `android`, `ios`, `macos` and `windows` jobs, and the website's `react`, target the `Production` GitHub Environment,
which has **required reviewers**. The run pauses before those jobs until a reviewer approves it, all of them at
once. `windows-submit`, which starts after `finalize`, asks for one more approval, as `site-release-notes` does
([The site's release notes](#the-sites-release-notes)): give it within the package's day. Because `plan` has
already run, the reviewer can see the resolved version in the run summary before approving.

To use a different version than the one resolved, **reject** the run and start a new one with
the `version` input set.

## After a release

Once the store uploads succeed, `finalize`:

1. Creates the `release/X.Y.Z` branch with the version bump commit (Android, iOS and macOS —
   see [`scripts/bump-version.sh`](../scripts/bump-version.sh)). The same commit carries the
   version's notes, folded into the JSON files, and removes the fragments it told.
2. Opens a `chore: merge back X.Y.Z into main` pull request and squash-merges it into `main`. A pull
   request opened with `GITHUB_TOKEN` starts no workflow, so it reports the two checks `main`'s
   ruleset requires itself: `check-translations` after running the translation and release notes scripts, and
   `duplication`, running the copied-code check only when the bump commit touches what it scans.
3. Publishes a **GitHub Release** `X.Y.Z` with auto-generated notes.

Then, for a stable version, `site-release-notes` sends its notes to the site
([The site's release notes](#the-sites-release-notes)).

For a pre-release the branch is `release/X.Y.Z-beta-N`, the bump commit only advances the
`versionCode` (the fragments and the JSON files stay as they are), and the GitHub Release `X.Y.Z-beta-N` carries the **pre-release** badge. Pre-releases are never marked "Latest", so anything that consumes the latest
release (like `scripts/install-latest-release-android.sh`) keeps seeing the last stable.

## The Telegram message

`tell-telegram`, the run's last job, writes to the owner with [`tell-telegram.mjs`](../scripts/release/tell-telegram.mjs), through a
bot of the releases' own. The bot of `bible-planner-api` that watches the backend is another one:

| Message | When |
|---------|------|
| 🟢 | Nothing failed: the version and the platforms that went out. A platform the run skipped is left out |
| 🟡 | Nothing failed, but a build was left for you to submit: an App Store locale without screenshots or notes, or the Microsoft Store without its secrets or its first version |
| 🔴 | A job failed or was cancelled, a macOS one no runner picked up included: which, what went out anyway, what the failure held back and the link to the run |

It comes once every other job has ended, so an approval that one of them waits for holds it too.
**Re-run failed jobs** sends a new one. The messages and the setup script's prompts are in Portuguese, an exception to the
project's English: only the owner reads them. Apple's and Microsoft's reviews come after the run, and it doesn't follow them.

The bot's `TELEGRAM_BOT_TOKEN` and `TELEGRAM_CHAT_ID` are repository secrets, not `Production`'s, whose approval would hold
the message back. Without them the job ends green with a warning. To connect a bot, create it with Telegram's @BotFather and
run [`scripts/release/setup-telegram.sh`](../scripts/release/setup-telegram.sh), which saves both. A new job in `release.yml` goes in this one's `needs`
and in the script's `JOBS`; the script's test fails until it does.

## The site's release notes

The site, bibleplanner.app, publishes the feed the apps read a version's notes from. Its repository,
[`Quartel-Enterprise/bible-planner-landing-page`](https://github.com/Quartel-Enterprise/bible-planner-landing-page),
keeps one file per version and language ([release-notes.md](release-notes.md#the-site)), and deploys when its
`main` changes.

`site-release-notes`, a stable release's last step before [the Telegram message](#the-telegram-message), calls the
[`site release notes`](../.github/workflows/site-release-notes.yml) workflow once `finalize` tagged the version. It
checks the site out, writes the version's files from the fragments of the commit `plan` read
([`scripts/release/send-release-notes-to-site.sh`](../scripts/release/send-release-notes-to-site.sh)), runs the
site's own check, and opens and squash-merges a pull request there from `release-notes/X.Y.Z`. A pre-release sends
nothing.

The release never depends on it. By the time it runs the builds are in the stores, the version is tagged and the
merge-back is in `main`, and no job waits on it, so a failure only shows as a red job of a finished release.

The job runs in the `Production` environment, where its token is. While that environment has required reviewers
it asks for one more approval after `finalize`, and a run left waiting for it holds the `release` concurrency
group, so the next release queues behind it: approve it, or reject it and send the notes later
([Sending a version again](#sending-a-version-again)).

| What happened | What the job does |
| --- | --- |
| The `SITE_RELEASE_NOTES_TOKEN` secret is missing | Ends green, with a notice naming the secret. Nothing is sent |
| The token expired or was revoked | Fails, naming the secret. Any other failure of GitHub's API fails the job with GitHub's own words |
| The site has no `release-notes/` folder: its feed isn't merged yet | Ends green, with a notice. Nothing is sent; run the job again once the feed is there |
| The site already has the version, sent by an earlier run or written there by hand | Ends green, sends nothing |
| The version has no note | Ends green, sends nothing |
| The site's check refuses the files, or its pull request doesn't merge | Fails. Nothing is pushed before the check passes; a pull request left open is merged by the next run |

### Sending a version again

Any of these sends the notes of a version already released, and none sends what the site already has:

- **Re-run the job**: open the release's run and re-run `Site — release notes / Send`. GitHub allows it for 30
  days.
- **Run the workflow**: **Actions → site release notes → Run workflow** on `main`, with the version and the commit
  its plan read the notes from. The merge-back pull request of the version names that commit ("Its notes were read
  from …"):

  ```bash
  gh pr list --state merged --search "merge back 2.16.0 into main in:title" --json body --jq '.[0].body'
  ```

  ```bash
  gh workflow run site-release-notes.yml -f version=2.16.0 -f sha=<commit>
  ```

- **From a Mac**, signed in to the GitHub CLI as someone who can write to the site's repository, with a clone of
  the site. The script works on a branch `release-notes/X.Y.Z` cut from the site's `main`, and the clone ends on
  `main` once the pull request merges; it stays on that branch only when the script stops before merging:

  ```bash
  ./scripts/release/send-release-notes-to-site.sh 2.16.0 <commit> ../bible-planner-landing-page
  ```

To replace notes the site already has, edit its files there, in a pull request of the site. To have a version
written from the fragments again, delete its files there first.

### The site's token

`GITHUB_TOKEN` can't write to another repository, so the job pushes and merges with a token of its own, the
`SITE_RELEASE_NOTES_TOKEN` secret of the `Production` environment. To create it:

1. **GitHub → Settings → Developer settings → Personal access tokens → Fine-grained tokens → Generate new token**,
   as someone with write access to the site's repository.
2. **Resource owner**: `Quartel-Enterprise`. **Repository access**: only select repositories,
   `Quartel-Enterprise/bible-planner-landing-page`.
3. **Repository permissions**: **Contents**: Read and write (the branch's push), **Pull requests**: Read and write
   (opening and merging the pull request). Metadata: Read-only comes with them. Nothing else.
4. Save it as an environment secret, pasting the token when asked:

   ```bash
   gh secret set SITE_RELEASE_NOTES_TOKEN --env Production --repo Quartel-Enterprise/bible-planner-client
   ```

The secret can be created before the site has its feed: until then the job sends nothing and says so.

A fine-grained token expires, in a year at most when the organization caps it: note the date, and make it again
before then. With it expired the job fails naming the secret, the release itself is untouched, and running the job
again after renewing the secret sends the notes.

## If a store rejects the build

Apple/Google review is still a human gate and can reject a build. If that happens, fix the code
and ship it as the next version — the rejected version's GitHub Release/tag can simply be
deleted. The version code is already consumed, which is fine: version codes only need to keep
increasing.

## Manual version bump (local)

To bump versions outside the pipeline (Android, iOS and macOS at once):

```bash
./scripts/bump-version.sh 1.14.0 23
#                          │      └─ versionCode
#                          └──────── versionName
```

## Configuration reference

| Item | Value |
|------|-------|
| Workflow | `.github/workflows/release.yml` |
| Fastlane lanes | `fastlane/Fastfile` (`android build`, `upload`, `upload_screenshots`, `upload_data_safety`; `ios build`, `upload`, `upload_screenshots`, `finish_screenshots`, `submit`, `prepare_version`; `mac build`, `upload`, `submit`, `prepare_version`, `upload_screenshots`, `finish_screenshots`) |
| iOS and macOS certificates | fastlane match — private repo `bible-planner-certs` |
| Approval gate | `Production` GitHub Environment (required reviewers) |

The secrets are never committed. All but the website's two RevenueCat ones and the Telegram bot's two below are stored in the `Production`
environment:

`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`,
`ANDROID_KEY_PASSWORD`, `PLAY_STORE_SERVICE_ACCOUNT_JSON`, `GOOGLE_SERVICES_JSON`,
`GOOGLE_SERVICE_INFO_PLIST` (iOS's, which the Mac build reads too), `WATCH_GOOGLE_SERVICE_INFO_PLIST` (the Apple Watch's), `APP_STORE_CONNECT_API_KEY_ID`,
`APP_STORE_CONNECT_API_ISSUER_ID`, `APP_STORE_CONNECT_API_KEY_P8`, `MATCH_PASSWORD`,
`MATCH_SSH_PRIVATE_KEY`, `LOCAL_PROPERTIES`, `CLOUDFLARE_API_TOKEN` and `CLOUDFLARE_ACCOUNT_ID`
(the website's deploy, see [docs/ci.md](ci.md)), `FIREBASE_CRASHLYTICS_SERVICE_ACCOUNT_JSON` (the website's source
maps, same section), and `SITE_RELEASE_NOTES_TOKEN` ([The site's token](#the-sites-token)). A release works without
the last two. The Windows jobs read `REVENUECAT_WINDOWS_PURCHASE_LINK`, `GA_MEASUREMENT_ID`, `GA_MEASUREMENT_API_SECRET` and `SENTRY_DSN`, and
`MICROSOFT_STORE_TENANT_ID`, `MICROSOFT_STORE_CLIENT_ID` and `MICROSOFT_STORE_CLIENT_SECRET` ([The secrets](microsoft-store.md#the-secrets)).

`REVENUECAT_WEB_BILLING_API_KEY` and `REVENUECAT_WEB_PURCHASE_LINK` are repository secrets instead: the website's
deploy adds them to its build, over any value in `LOCAL_PROPERTIES`, and fails when either has no value in both
(see [docs/ci.md](ci.md)). So are `TELEGRAM_BOT_TOKEN` and `TELEGRAM_CHAT_ID` ([The Telegram message](#the-telegram-message)).

`LOCAL_PROPERTIES` holds the contents of `local.properties` (minus `sdk.dir`) — the
build-time values consumed by BuildKonfig (Supabase, RevenueCat, donation addresses, the
GitHub token).
The workflow writes it to `local.properties` before building, since that file
is git-ignored and would otherwise be missing on the runner.
