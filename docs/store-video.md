# Store preview video

Google Play shows one preview video above a listing's screenshots, and autoplays its first 30 seconds muted on home,
search and the listing. Ours is **generated, not edited by hand**: the real Android app recorded on an emulator, on
the store captures' sample reading, inside a 3D phone with parts of the screen lifted out of it, the words of the
narration on screen, a narrator and a music bed. There is one per listing language, the three of
`scripts/store-screenshots/locales.tsv`: **pt-BR**, **en-US** and **es**. Nothing the scripts produce is versioned:
recordings, audio, the video and its thumbnails live in `build/store-video/<locale>/`, and the video goes to YouTube.

```bash
./scripts/heavy-check.sh ./gradlew :androidApp:assembleDebug -Pbibleplanner.storeScreenshots=true
export ANDROID_ADB_SERVER_PORT=<port> ANDROID_SERIAL=emulator-<port>   # the task's own emulator
adb -s "$ANDROID_SERIAL" install -r androidApp/build/outputs/apk/debug/androidApp-debug.apk
scripts/store-video/generate.sh pt-BR                  # records, voices, composes: store-video-pt-BR.mp4
scripts/store-video/generate.sh pt-BR --skip-record    # compose again from the recordings already made
scripts/store-video/generate.sh pt-BR study player     # record only these scenes again, then compose
scripts/store-video/thumbnail.sh pt-BR                 # the YouTube thumbnails
node scripts/store-video/play-link.mjs pt-BR <address> # once it is on YouTube: the listings' video.txt
```

It needs `adb`, `ffmpeg`, `node` and `python3`, an ElevenLabs key, and an emulator of the task's own
([task-emulator.md](../.claude/skills/task-emulator.md)).

## Play's rules the video follows

From [Add preview assets](https://support.google.com/googleplay/android-developer/answer/9866151) (Preview video);
`locales.test.mjs` checks what can be read from a locale's file.

- **A little over 30 seconds.** Play sets no limit, but only the first 30 autoplay: the plan, the episodes and the study
  fit in them, with the episodes on screen within the first 10. In 27 the story felt rushed, and in 39 the voice kept
  going silent: leave 1 to 2 seconds between lines. Scenes follow one another with a push, not a whip.
- **At least 80% of it is the app's real experience**: every screen is a recording of the app, never a mockup; only
  the end card is ours.
- **No fingers on screen**, **no black bars**, a portrait video.
- **Works muted**: the narration's words are on screen.
- **No call to action, ranking or price**: no "Download now", "Best", "Free" or "Sale". The shots of the episodes wear
  the screenshots' Pro badge, since all but the introductions are the paid plan's.
- **Ads off and embeddable** on YouTube.

## What runs

| Piece | What it does |
|---|---|
| [`locales/<locale>.json`](../scripts/store-video/locales/pt-BR.json) | Everything a language changes: the narration's lines, the voice, the scenes to record and the shots the video plays (titles, steps, the lifted cards' rectangles) |
| [`record.py`](../scripts/store-video/record.py) | Starts the app on the sample reading in that language, cleans the status bar, and records each scene |
| [`retime.py`](../scripts/store-video/retime.py) | Turns each slow recorded drag into a smooth eased 60 fps scroll |
| [`elevenlabs.py`](../scripts/store-video/elevenlabs.py) | The narration's takes and the music ([`music.json`](../scripts/store-video/music.json)), then the chosen take for the render |
| [`remotion/`](../scripts/store-video/remotion/src/StoreVideo.tsx) | The composition, with [Remotion](https://www.remotion.dev), in the screenshots' blues (`theme.ts`) |
| [`generate.sh`](../scripts/store-video/generate.sh) | All of it in order, then the loudness YouTube expects (-14 LUFS) |
| [`thumbnail.sh`](../scripts/store-video/thumbnail.sh) | The YouTube thumbnails, 1280x720 and 1080x1920 (the one YouTube shows for a vertical video). Play's feature graphic is [the listing art's](store-listing-screenshots.md), not this one's |
| [`play-link.mjs`](../scripts/store-video/play-link.mjs) | The video's address, in the Play listings of its language |

### The sample reading on Android

A debug build reads `files/store-video` at start (`StoreVideo.kt` in `shared/src/androidStoreScreenshots`), which
`record.py` writes with `run-as`: a language tag, `dark` or `light`, and the code of the screen to open
(`StoreScreenshotsScreen`). The app then runs on the seed the App Store captures share (`shared/src/storeScreenshots`:
the first day of the plan, Genesis 1-3, its study, a chat, every published series of episodes), signed out, on a
fake Supabase, and on a Room and a DataStore of its own, so the developer's data outlives a run. Only a build with
`-Pbibleplanner.storeScreenshots=true` compiles any of it; every other APK, a release's included, has the no-op twin in
`androidStoreScreenshotsOff`.

The first launch seeds the reading in the background and writes `files/store-video.ready`; `record.py` waits for it,
then starts the app again for each scene, straight on its screen. The players run for real on a silent file: the
episode plays a passage of Genesis' published introduction over and over (`StoreScreenshotsTimeline`), and the chapter's
narration lights its words at about the pace the app's voice reads them (`StoreScreenshotsNarration`). `record.py`
deletes the files and puts the app's language back when it ends.

### Scenes and shots

A scene opens the app (`open`), waits for a text (`waitFor`), then is one of:

- `still`: a screenshot.
- `record` with `swipe` and `retime`: a slow drag, re-timed. The emulator's recorder captures a fast one unevenly.
- `record` with `tap` and `trim`: from just before the screen answers the tap.
- `record` with `watch`: a screen that moves by itself, an episode playing.

A shot is one line of narration over one or more steps: `play` (a stretch of a recording, with cards that can lift out
of it while it moves), `freeze` (the last frame held while cards lift) and `still`. Cards are rectangles in the
recording's 1080x2400 pixels. Screens change with the video's own push, never the app's transition, which the recorder
catches as flashes.

**The video tells a story, not a list of features**: whoever stopped reading the Bible halfway, today's reading marked
as read, what explains it, and the name. The first frame already shows the question and the phone, and a lifted card
holds only what can be read while it is up. The sample reader is on the first day of the plan
(`StoreScreenshotsReader.FIRST_DAY`), not weeks in as in the screenshots, so the screen answers the question.

**Say only what the recording shows.** The titles start from `scripts/store-screenshots/listing-art/copy.tsv`, which the
user approved, reworded where the story needs it. Neither the chat's title, the same as in the screenshots, nor its
line says "AI", which puts some readers off: they speak of going deeper, and the line adds that it is at one's own pace.
A test holds both. Titles fade in and rise a little, with no per-word bounce or blur.

**Spanish has no narration**: the app narrates no Spanish Bible version, so the es video shows highlights and notes in
that shot's place, and a test refuses the word.

## ElevenLabs

- **The key** is read from `ELEVENLABS_API_KEY` or `~/.elevenlabs_key` (mode 600), never from the repository, and never
  printed. It needs Text to Speech, Voices (read) and Music Generation.
- **The plan must be a paid one**: the free one's audio isn't licensed for commercial use.
- **The script is read in one go**, with the lines written the way people talk, and `elevenlabs.py prepare` cuts it into
  the shots' lines at its pauses. Lines asked for one by one, worded like slogans, sounded chopped and read out.
  `prepare` refuses a take that runs two lines together: pick another one.
- **Credits**: one take of a language's lines is about 300, a track about 450. `elevenlabs.py` never asks twice for the
  same audio, since each file is named after a hash of its request; a fresh checkout has none of them, so it makes new
  takes, to be picked by ear again.
- **The voices**, picked by ear by the user among native speakers: Mayla for pt-BR, Lara for en-US, Liz for es, on
  `eleven_v4`.
- **The music** is one track for the three (`music.json`), kept beside the locales' folders, not in each.

## Publishing

By hand, on YouTube: monetization off, embedding allowed, the 9x16 thumbnail. Each language gets its own channel, all
managed by the app's Google account: [@bible.planner](https://www.youtube.com/@bible.planner) for en-US,
[@bible.planner.brasil](https://www.youtube.com/@bible.planner.brasil) for pt-BR and
[@bible.planner.espanol](https://www.youtube.com/@bible.planner.espanol) for es. YouTube only takes a custom thumbnail
on a channel with a verified phone, and ignores the file without an error on one that has none. YouTube can't move a
video between channels: it is uploaded again, and the old one is left unlisted, not deleted, while a published listing
still points at it. Once a release with the new `video.txt` is live on Play, the old one can be deleted: its address
is in that file's history (`git log -p`).

Then `node scripts/store-video/play-link.mjs <locale> <address>` writes the watch address to
`fastlane/metadata/android/<locale>/video.txt` for every Play locale of the language (es-419, es-ES and es-US share
one). The release's `android upload` lane sends that file with the rest of the listing
([store-listing-metadata.md](store-listing-metadata.md)); a locale without the file keeps what Play has. Never commit an
empty one: it would take the video off the listing. YouTube can't swap a published video's file, so a new version is a
new address: run `play-link.mjs` again.

## Things that bite

- **The recording drives the emulator `ANDROID_SERIAL` names, and refuses to run without one**: a bare `adb` would
  reach a phone that happens to be plugged in.
- **Coordinates are the emulator's**: 1080x2400 at 420 dpi. The `Pixel_9` config the task emulators copy is 2424 tall, so
  set `hw.lcd.height=2400` and drop its `skin` lines.
- **Another language moves the layout**: check each card's rectangle on its frame (`public/*.png`) before trusting it.
- **Nothing else should load the Mac while it records**: a busy emulator stalls the app and the scrolls stutter.
- **The emulator is put back as it was**: the animation scales, Show taps, demo mode, the dark theme and the suspended
  apps.
- **A drag must not start on something that a long press opens.**
- **`overrides` in `remotion/package.json`** keeps `ws` at `8.23.4` or newer for `@remotion/renderer`, which pins the
  exact `8.23.0` that Dependabot flags (the socket the renderer drives Chrome through). Drop it once a Remotion release
  pins `8.23.4` or newer itself.
- **Remotion's license** is free for individuals and companies of up to three people
  ([remotion.pro](https://www.remotion.pro/license)).
