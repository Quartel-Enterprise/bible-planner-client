// What Google Play asks of a preview video, and what keeps each locale's video true to its app, checked on the
// locales' files: nothing here needs a recording.
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { join } from "node:path";
import { test } from "node:test";
import { parseCopy, TABLES } from "../store-screenshots/tables.mjs";
import { playLocalesOf, readVideos, secondsOf, shotSecondsOf } from "./locales.mjs";

const SCREEN = { width: 1080, height: 2400 };
// The screenshots' titles (docs/store-listing-screenshots.md), which the chat's shares with the video.
const COPY = parseCopy(readFileSync(join(TABLES, "listing-art/copy.tsv"), "utf8"));
// "AI" puts some readers off, so the chat's title and line never say it.
// Case-sensitive: Portuguese's "ia" (went) is a word of its own.
const AI = /(?<!\p{L})(AI|IA)(?!\p{L})|[Aa]rtificia\p{L}*/u;
// Prices, rankings and calls to action Play refuses, in the three languages.
const REFUSED = /#\s?1(?!\d)|(?<!\p{L})(gr[aá]tis|gratuit\p{L}*|free|baix(e|ar|a|ando)|downloads?|desc[aá]rg\p{L}*|inst[aá]l\p{L}+|melhor(es)?|mejor(es)?|best|n([ºo°.]|[uú]mero|umber)\s?(1|um|uno|one)|ofertas?|sale)(?!\p{L})/iu;
// Spanish has no narrated Bible version.
const NARRATION = /(?<!\p{L})(ou[çc]a|listen\p{L}*|esc[uú]ch\p{L}*|narra\p{L}*)(?!\p{L})/iu;

test("the words Play refuses are found however they are written", () => {
  const refused = ["O app #1", "Descárgala", "Vale baixar", "Los mejores planes", "O número 1", "Number one", "Grátis", "Instálalo"];
  assert.deepEqual(refused.filter((text) => !REFUSED.test(text)), []);
  assert.deepEqual(["Os 66 livros", "Baixo", "Start again with", "#12"].filter((text) => REFUSED.test(text)), []);
});

test("the narration's words are found however they are written", () => {
  assert.deepEqual(["Escúchala", "Escucha", "La narración", "Listening"].filter((text) => !NARRATION.test(text)), []);
  assert.deepEqual(["Resalta y anota", "Planner Bíblico"].filter((text) => NARRATION.test(text)), []);
});

test("the words for AI are found however they are written", () => {
  assert.deepEqual(["Ask the AI.", "Pergunte à IA", "Inteligencia artificial", "AI-powered"].filter((text) => !AI.test(text)), []);
  assert.deepEqual(["Eu ia ler", "Go deeper.", "Vá mais fundo.", "Ve más a fondo."].filter((text) => AI.test(text)), []);
});

for (const [locale, video] of readVideos()) {
  const words = [...video.lines, ...video.shots.flatMap(({ title }) => title), video.endCard.name, ...video.endCard.slogan, ...video.endCard.chips, ...video.thumbnail.headline];

  test(`${locale}: it is short, and the plan, the episodes and the study fit in the 30 s Play autoplays`, () => {
    assert.ok(secondsOf(video) <= 45, `${secondsOf(video)}s`);
    const study = video.shots.findIndex(({ steps }) => steps.some(({ img }) => img === "study.png"));
    const end = shotSecondsOf(video).slice(0, study + 1).reduce((sum, seconds) => sum + seconds, 0);
    assert.ok(study > 0 && end <= 30, `the study ends at ${end}s`);
  });

  test(`${locale}: at least 80% of it is the app`, () => {
    assert.ok(video.endSeconds / secondsOf(video) <= 0.2);
  });

  test(`${locale}: the episodes start within the first ten seconds`, () => {
    const index = video.shots.findIndex(({ steps }) => steps.some(({ clip }) => clip === "player"));
    const start = shotSecondsOf(video).slice(0, index).reduce((sum, seconds) => sum + seconds, 0);
    assert.ok(index > 0 && start < 10, `the player starts at ${start}s`);
  });

  test(`${locale}: every shot has its line, and the end card one`, () => {
    assert.equal(video.lines.length, video.shots.length + 1);
  });

  test(`${locale}: no word Play refuses`, () => {
    assert.deepEqual(words.filter((text) => REFUSED.test(text)), []);
  });

  test(`${locale}: every shot shows a scene it records`, () => {
    const clips = video.scenes.map(({ record }) => record).filter(Boolean);
    const stills = video.scenes.map(({ still }) => still && `${still}.png`).filter(Boolean);
    const steps = video.shots.flatMap(({ steps }) => steps);
    assert.deepEqual(steps.filter(({ clip }) => clip && !clips.includes(clip)), []);
    assert.deepEqual(steps.filter(({ img }) => img && !stills.includes(img)), []);
    assert.deepEqual([video.thumbnail.back, video.thumbnail.front].filter((still) => !stills.includes(still)), []);
  });

  test(`${locale}: every lifted card is inside the screen, and follows a step that moves`, () => {
    for (const { steps } of video.shots) {
      assert.notEqual(steps[0].kind, "freeze");
      for (const { x, y, w, h } of steps.flatMap(({ cards }) => cards ?? [])) {
        assert.ok(x >= 0 && y >= 0 && x + w <= SCREEN.width && y + h <= SCREEN.height, JSON.stringify({ x, y, w, h }));
      }
    }
  });

  test(`${locale}: the chat's title is the screenshots', and neither it nor its line says AI`, () => {
    const chat = video.shots.findIndex(({ steps }) => steps.some(({ img }) => img === "chat.png"));
    assert.ok(chat >= 0, "no shot shows the chat");
    assert.deepEqual(video.shots[chat].title, COPY.get(locale)?.get("chat")?.title);
    assert.deepEqual([...video.shots[chat].title, video.lines[chat]].filter((text) => AI.test(text)), []);
  });

  test(`${locale}: some Play listing shows it`, () => {
    assert.ok(playLocalesOf(locale).length > 0);
  });

  if (locale === "es") {
    test("es: no narration, which the app has in no Spanish version", () => {
      assert.deepEqual(words.filter((text) => NARRATION.test(text)), []);
      assert.ok(!video.scenes.some(({ open }) => open === "listening"));
    });
  }
}
