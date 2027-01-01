# Microsoft Store

The Windows app's listing and submission. The [release](release-process.md#microsoft-store) sends each version with the texts
below. By hand, in the [Partner Center](https://partner.microsoft.com/dashboard), go the first version, the images with their captions and
the answers of the submission. How the package is made is in [The installer](architecture/windows-app.md#the-installer).

## The texts

`windows/store-listing/<language>/`, one folder per language of the package. They aren't in `fastlane/metadata`, where
`deliver` stops at a folder that is no App Store language. `StoreListingTests` checks the limits.

| File | The Partner Center's field | Limit |
| --- | --- | --- |
| `description.txt` | Description | 10,000 characters, with no addresses |
| `short_description.txt` | Short description | 270 shown, of 1,000 |
| `features.txt` | Product features, one per line | 20 of 200 characters |
| `search_terms.txt` | Search terms, one per line | 7 of 30 characters, 21 words in all |
| `captions.txt` | The screenshots' captions, in the order of the files | 200 characters each |

The name is "Bible Planner" in every language: the Store takes only a name reserved for the app.

The rules of [Editing the copy](store-listing-metadata.md#editing-the-copy) hold here too, and the
[Store Policies](https://learn.microsoft.com/windows/apps/publish/store-policies) add three, so don't take these out of the
description:

- **The Pro prices** (10.8.4). Update them when the web's prices change.
- **Studies and chat are made live by AI** (11.16), and how to report an answer.
- **Pro isn't paid through the Store** (10.8.2).

The app itself follows two more:

- **No donations** (10.8.2). The Store takes them only through a payment API it accepts, and the other apps show addresses to
  copy. `ProfileMapper` hides the option whatever the remote config says.
- **A way to report what the AI wrote** (11.16): the Report button under each answer and study (`ReportDialog`). A new screen
  with text the AI writes live needs one too.

## The images

```powershell
powershell -ExecutionPolicy Bypass -File scripts/store-screenshots/capture-windows.ps1
```

It writes eight screens per language to `build/outputs/microsoft-store`, which isn't versioned. They go up as they are, with
no frame. See [Windows captures](store-listing-screenshots.md#windows-captures).

## The submission's answers

| Page | Answer |
| --- | --- |
| Category | Books & reference |
| Price | Free |
| Privacy policy | <https://www.bibleplanner.app/privacy> |
| Website | <https://www.bibleplanner.app> |
| "Allows users to make purchases, but does not use the Microsoft Store commerce system" | Yes: RevenueCat's page, in the browser |
| "Incorporates generative AI features" | Yes: the studies and the chat |
| "Tested to meet accessibility guidelines" | No, until someone tests it for that |

**Restricted capability, `runFullTrust`:** the app is a WinUI 3 desktop app, which runs with full trust. It starts one
process of its own, the Java that comes in the package, which holds the reading data and talks to the app through its
standard input and output. It asks for no administrator rights and changes nothing outside its own data folder.

**Notes for certification:** reading, progress, highlights and notes need no account. Signing in takes a Google or an Apple
account, in the browser. Pro is optional. AI answers are in a day's study, a chapter's study and the chat
("Ask AI"); each one has a Report button under it, which writes an email to support. The audio goes on in the background:
open Episodes, play an episode and minimize the window.
Testers who need what is behind the account get one there, never here: this repository is public.

## The first version

Microsoft's API only takes an app that already has a submission published by hand, with its age rating answered. So for the first one:

1. Run the release as always. `windows-submit` warns that it sent nothing, and the package is the run's `windows-package`
   artifact, kept for a day.
2. In the Partner Center, upload the package, the texts, the images and the answers above, with "What's new" empty, and answer the age
   rating. The audience is public and the app discoverable: it is in the Store for everyone once certified.
3. Once it is published, save [the secrets](#the-secrets). The next release sends Windows by itself.

Look at the **Pricing** section while there. With a **Review price per market** button, the app is on what Microsoft calls Pricing
Version 2, whose price its API can't read: the first release that sends Windows by itself may then be refused. If it is, send that
version by hand as above, and take the price out of what `withVersion` sends.

What the Store answers about an installed app is only seen from then on: install it from the Store and open an episode, signed in to the
Store and signed out (see [Not there yet](architecture/windows-app.md#not-there-yet)).

It is to be 2.18.0, as `FIRST_WINDOWS_VERSION` says ([Release notes](release-notes.md#the-platforms-and-the-bundled-files)). If another
version goes up first, as after a failed certification, set it to that one in the same build: the build reads it, and would tell of
changes to the other apps instead of saying it is the first.

## The secrets

`windows-submit` signs in to the Partner Center as an application of Microsoft Entra ID:

1. In the Partner Center, in **Account settings**, associate the account with its Entra ID directory (Quare Software's).
2. In **Users**, add an application of that directory with the **Manager** role, one apart from "Bible Planner Server", which serves the
   backend's App Check, and add a key to it. The page shows the key once.
3. Save the three values in the `Production` environment, each typed when the command asks for it:

```bash
gh secret set MICROSOFT_STORE_TENANT_ID --env Production
gh secret set MICROSOFT_STORE_CLIENT_ID --env Production
gh secret set MICROSOFT_STORE_CLIENT_SECRET --env Production
```

The key expires: when `windows-submit` says the Store refused the sign-in, make another and save it.
