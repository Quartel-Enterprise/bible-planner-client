#!/usr/bin/env node
// Keeps the layers of the Apple app's screens (iosApp/iosApp/NativeScreens), as moduleGraphAssert does for the Gradle
// modules and web/eslint-rules/layers.js for web/: a screen folder never uses what another screen folder declares, and
// what is shared never uses a screen's. See docs/architecture/native-ui-migration.md, "The screen folders are layered".
//
// The app is one Swift module, so no `import` says who uses whom: this reads the names instead. It takes what each file
// declares at the top level, and the members it adds to Apple's own types (`extension View`), and looks for them in
// the other folders' code, outside comments and string literals.
//
//   node scripts/check_swift_screen_layers.mjs [project root]

import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const SCREENS_DIR = "iosApp/iosApp/NativeScreens";
const SHARED_FOLDER = "Shared";

/** The files that put the screens together, and so may use all of them. Nothing else may use what they declare. */
const COMPOSITION_ROOT = new Set(["ListeningMiniPlayerOverlay.swift", "SwiftUINativeScreenFactory.swift"]);

/**
 * The uses the check lets through, each `{ from, to, name, reason }` with the screen folders' names. Keep it empty:
 * move what two screens need to Shared, or let the composition root put them together. One that stops being needed
 * fails the check.
 */
const EXCEPTIONS = [];

/**
 * The Apple types whose extensions every screen of the module sees, so the members added to them are checked too. An
 * extension of any other type, such as a model of the framework's, is not: its members are too often plain words.
 */
const APPLE_TYPES = new Set([
  "Animation",
  "AnyTransition",
  "Array",
  "Binding",
  "Bundle",
  "CGFloat",
  "CGPoint",
  "CGRect",
  "CGSize",
  "Calendar",
  "Collection",
  "Color",
  "Data",
  "Date",
  "Double",
  "EnvironmentValues",
  "Font",
  "Image",
  "Int",
  "LabelStyle",
  "Notification.Name",
  "NSColor",
  "NSFont",
  "NSImage",
  "NSView",
  "NSViewController",
  "Sequence",
  "String",
  "Text",
  "ToolbarContent",
  "UIColor",
  "UIImage",
  "UIView",
  "UIViewController",
  "URL",
  "View",
]);

const DECLARATION =
  /^[ \t]*(?:@\w+(?:\([^)\n]*\))?\s+)*((?:(?:public|internal|package|fileprivate|private|final|indirect|nonisolated(?:\(unsafe\))?)\s+)*)(?:struct|class|enum|protocol|actor|typealias|func|let|var)\s+(\w+)/gm;
const MEMBER =
  /^[ \t]*(?:@\w+(?:\([^)\n]*\))?\s+)*((?:(?:public|internal|fileprivate|private|static|nonisolated(?:\(unsafe\))?|mutating)\s+)*)(?:func|var|let)\s+(\w+)/gm;
// The extended type keeps its qualified name (`Notification.Name`), so APPLE_TYPES can list a nested type.
const EXTENSION =
  /^[ \t]*(?:@\w+(?:\([^)\n]*\))?\s+)*((?:(?:public|internal|fileprivate|private|nonisolated)\s+)*)extension\s+(\w+(?:\.\w+)*)[^{]*\{/gm;

/** The source without its comments and string literals, keeping what a string interpolates and every line break. */
export function codeOf(source) {
  let code = "";
  let index = 0;

  const lineBreaks = (text) => text.replace(/[^\n]/g, "");

  function skipLine() {
    const end = source.indexOf("\n", index);
    index = end < 0 ? source.length : end;
  }

  /** Skips a block comment, which Swift nests. */
  function skipComment() {
    const start = index;
    let depth = 0;
    do {
      const step = source.startsWith("/*", index) ? 1 : source.startsWith("*/", index) ? -1 : 0;
      depth += step;
      index += step === 0 ? 1 : 2;
    } while (depth > 0 && index < source.length);
    code += lineBreaks(source.slice(start, index));
  }

  /** Reads a string from its opening quotes, `hashes` being the `#` of a raw string. */
  function skipString(hashes) {
    const quotes = source.startsWith('"""', index) ? '"""' : '"';
    const end = quotes + hashes;
    const escape = `\\${hashes}`;
    index += quotes.length;
    while (index < source.length && !source.startsWith(end, index)) {
      if (source.startsWith(`${escape}(`, index)) {
        index += escape.length + 1;
        code += " ";
        readCode(true);
        code += " ";
      } else if (source.startsWith(escape, index)) {
        index += escape.length + 1;
      } else {
        if (source[index] === "\n") code += "\n";
        index += 1;
      }
    }
    index += end.length;
  }

  /** Reads code to the end of the source, or of the interpolation it is in. */
  function readCode(isInterpolation) {
    let depth = 0;
    while (index < source.length) {
      const character = source[index];
      if (source.startsWith("//", index)) {
        skipLine();
      } else if (source.startsWith("/*", index)) {
        skipComment();
      } else if (character === '"') {
        skipString("");
      } else if (character === "#" && /^#+"/.test(source.slice(index, index + 8))) {
        const hashes = /^#+/.exec(source.slice(index, index + 8))[0];
        index += hashes.length;
        skipString(hashes);
      } else {
        if (character === "(") depth += 1;
        if (character === ")") {
          if (isInterpolation && depth === 0) {
            index += 1;
            return;
          }
          depth -= 1;
        }
        code += character;
        index += 1;
      }
    }
  }

  readCode(false);
  return code;
}

/** The code with what sits inside braces blanked, keeping its line breaks: what stays is at the outer level. */
function outerLevelOf(code) {
  let depth = 0;
  let outer = "";
  for (const character of code) {
    if (character === "}") depth -= 1;
    outer += depth > 0 && character !== "\n" ? " " : character;
    if (character === "{") depth += 1;
  }
  return outer;
}

/** The body of the block whose opening brace ends just before `start`. */
function blockAt(code, start) {
  let depth = 1;
  let index = start;
  while (index < code.length && depth > 0) {
    if (code[index] === "{") depth += 1;
    if (code[index] === "}") depth -= 1;
    index += 1;
  }
  return code.slice(start, index - 1);
}

const isFilePrivate = (modifiers) => /\b(?:file)?private\b/.test(modifiers);

/** The types, functions and values a file gives the rest of the module. */
export function declaredNames(code) {
  return [...outerLevelOf(code).matchAll(DECLARATION)]
    .filter(([, modifiers]) => !isFilePrivate(modifiers))
    .map(([, , name]) => name);
}

/** The members a file adds to Apple's own types for the rest of the module. */
export function declaredMembers(code) {
  const members = [];
  for (const match of code.matchAll(EXTENSION)) {
    const [header, modifiers, type] = match;
    if (isFilePrivate(modifiers) || !APPLE_TYPES.has(type)) continue;
    const body = outerLevelOf(blockAt(code, match.index + header.length));
    for (const [, memberModifiers, name] of body.matchAll(MEMBER)) {
      if (!isFilePrivate(memberModifiers)) members.push(name);
    }
  }
  return members;
}

/** Where a file of the screens stands, from its path inside NativeScreens. */
export function layerOf(file) {
  const [top, ...rest] = file.split("/");
  if (rest.length === 0) return COMPOSITION_ROOT.has(top) ? { kind: "root" } : { kind: "shared" };
  return top === SHARED_FOLDER ? { kind: "shared" } : { kind: "screen", name: top };
}

const label = (layer) => (layer.kind === "screen" ? layer.name : layer.kind === "shared" ? SHARED_FOLDER : "the composition root");

function mayUse(from, to) {
  if (from.kind === "root" || to.kind === "shared") return true;
  return from.kind === "screen" && to.kind === "screen" && from.name === to.name;
}

/** `files` maps each path inside NativeScreens to its source. Returns what breaks the layers, and the exceptions no longer needed. */
export function check(files, exceptions = EXCEPTIONS) {
  const sources = Object.entries(files).map(([file, source]) => {
    const code = codeOf(source);
    // Every identifier of the code, so a name it never spells skips the regular expressions below.
    const tokens = new Set(code.match(/\w+/g) ?? []);
    return { file, layer: layerOf(file), code, tokens, names: declaredNames(code), members: declaredMembers(code) };
  });

  const declarations = (key) => {
    const index = new Map();
    for (const source of sources) {
      for (const name of source[key]) index.set(name, [...(index.get(name) ?? []), source]);
    }
    return index;
  };

  const violations = [];
  const used = new Set();
  for (const [key, pattern] of [
    ["names", (name) => new RegExp(`(?<![\\w.])${name}\\b`)],
    ["members", (name) => new RegExp(`\\.${name}\\b`)],
  ]) {
    for (const [name, owners] of declarations(key)) {
      const regex = pattern(name);
      for (const { file, layer, code, tokens, names } of sources) {
        // A name the file declares itself, nested or private, is what its own code means by it.
        if (!tokens.has(name) || names.includes(name) || owners.some((owner) => mayUse(layer, owner.layer))) continue;
        if (!regex.test(code) || new RegExp(`\\b(?:struct|class|enum|protocol|actor|typealias|func|let|var|case)\\s+${name}\\b`).test(code)) continue;
        const [owner] = owners;
        // Two screens may add a member of the same name, and the exception may be for either.
        const exception = exceptions.find(
          (it) => it.name === name && it.from === label(layer) && owners.some((one) => it.to === label(one.layer)),
        );
        if (exception) {
          used.add(exception);
        } else {
          violations.push({ file, from: label(layer), to: label(owner.layer), name, declaredIn: owner.file });
        }
      }
    }
  }
  violations.sort((a, b) => a.file.localeCompare(b.file) || a.name.localeCompare(b.name));
  return { violations, unusedExceptions: exceptions.filter((exception) => !used.has(exception)) };
}

function swiftFiles(directory) {
  return Object.fromEntries(
    fs
      .readdirSync(directory, { recursive: true })
      .filter((file) => file.endsWith(".swift"))
      .sort()
      .map((file) => [file.split(path.sep).join("/"), fs.readFileSync(path.join(directory, file), "utf8")]),
  );
}

function main(root) {
  const files = swiftFiles(path.join(root, SCREENS_DIR));
  if (Object.keys(files).length === 0) throw new Error(`No Swift file in ${SCREENS_DIR}`);
  const { violations, unusedExceptions } = check(files);
  for (const { file, from, to, name, declaredIn } of violations) {
    console.error(`${SCREENS_DIR}/${file}: ${from} uses '${name}' of ${to} (${declaredIn})`);
  }
  for (const { from, to, name } of unusedExceptions) {
    console.error(`The exception ${from} -> ${to} for '${name}' is no longer needed: remove it from EXCEPTIONS`);
  }
  if (violations.length > 0) {
    console.error(
      `\n${violations.length} use(s) break the layers of the screens. A screen folder never uses another one, and ` +
        `${SHARED_FOLDER}/ and the loose files never use a screen: move what they share to ${SHARED_FOLDER}/. ` +
        `See docs/architecture/native-ui-migration.md, "The screen folders are layered".`,
    );
  }
  if (violations.length > 0 || unusedExceptions.length > 0) process.exit(1);
  console.log(`The screen folders keep their layers (${Object.keys(files).length} files).`);
}

// Resolved, so a run through a symlinked path (a worktree under /tmp on macOS) still checks instead of passing silently.
if (process.argv[1] && fs.realpathSync(process.argv[1]) === fileURLToPath(import.meta.url)) {
  main(process.argv[2] ?? path.join(path.dirname(fileURLToPath(import.meta.url)), ".."));
}
