#!/usr/bin/env bash
# The YouTube thumbnails of one locale's store video (docs/store-video.md), from its recording's stills:
#
#   scripts/store-video/thumbnail.sh <locale>
#
# writes build/store-video/<locale>/thumb-<locale>-16x9.{png,jpg} (1280x720) and -9x16 (1080x1920, the one YouTube
# shows for a vertical video). The words and stills are the locale JSON's `thumbnail`, the name its end card's. Play's
# feature graphic is the listing art's (scripts/store-screenshots/listing-art/search-art.mjs), not drawn here.
set -euo pipefail

HERE="$(cd "$(dirname "$0")" && pwd)"
ROOT="$(cd "$HERE/../.." && pwd)"
LOCALE=${1:?usage: thumbnail.sh <locale>}
JSON="$HERE/locales/$LOCALE.json"
OUT="$ROOT/build/store-video/$LOCALE"
PUBLIC="$OUT/public"
[[ -f "$JSON" ]] || { echo "No scripts/store-video/locales/$LOCALE.json" >&2; exit 1; }
for tool in ffmpeg node npm; do
  command -v "$tool" >/dev/null || { echo "$tool is missing (docs/store-video.md)" >&2; exit 1; }
done

node -e '
  const fs = require("fs");
  const [json, publicDir, out] = process.argv.slice(1);
  const { endCard, thumbnail } = JSON.parse(fs.readFileSync(json, "utf8"));
  if (!thumbnail) throw new Error(`${json} has no thumbnail`);
  for (const still of [thumbnail.back, thumbnail.front]) {
    if (!fs.existsSync(`${publicDir}/${still}`)) throw new Error(`${still} is not recorded yet: run generate.sh first`);
  }
  const props = { ...thumbnail, name: endCard.name };
  fs.writeFileSync(out, JSON.stringify(props));
' "$JSON" "$PUBLIC" "$OUT/thumbnail-props.json"

cp "$ROOT/iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/bible_planner_logo.png" "$PUBLIC/icon.png"
cd "$HERE/remotion"
# A Remotion bump changes the lock: npm's own copy of it is then older, and the packages are installed again.
[[ node_modules/.package-lock.json -nt package-lock.json ]] || npm ci --no-audit --no-fund
# One bundle for the two stills, instead of each still bundling the project again
BUNDLE="$OUT/thumbnail-bundle"
rm -rf "$BUNDLE"
npx remotion bundle src/thumbnail-index.ts --out-dir="$BUNDLE" --public-dir="$PUBLIC" --log=error
for size in Thumbnail:thumb-$LOCALE-16x9 ThumbnailVertical:thumb-$LOCALE-9x16; do
  png="$OUT/${size#*:}.png"
  npx remotion still "$BUNDLE" "${size%%:*}" "$png" --props="$OUT/thumbnail-props.json" --log=error
  ffmpeg -y -v error -i "$png" -q:v 2 "${png%.png}.jpg"
  echo "$png"
done
