# continue_in_app_clicked

**Tier:** P2 | **Domain:** Web

A phone visitor of a shared episode link chose the installed app.

## When it fires

Open in the Continue in the app banner.

## Trigger source

`web/src/features/episode-link/ContinueInAppBanner.tsx`

## Parameters

None.

## Notes

- The link goes to the episode's public address, which the installed app takes.
- Web only, logged by the page itself rather than a ViewModel (see [Web](../README.md#web)).
