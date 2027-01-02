#!/usr/bin/env node
// Keeps the layers of the Apple app's screens (iosApp/iosApp/NativeScreens), as moduleGraphAssert does for the Gradle
// modules and web/eslint-rules/layers.js for web/: a screen folder never uses what another screen folder declares, and
// what is shared never uses a screen's. See docs/architecture/native-ui-migration.md, "The screen folders are layered".
//
// The app is one Swift module, so no `import` says who uses whom: this reads the names instead. It takes what each file
// declares at the top level, and what its extensions add to Apple's types (`extension View`) and to the shared ones, and looks for it in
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
 * The Apple types whose extensions every screen of the module sees, so the members added to them are checked, as those
 * added to the shared types NativeScreens declares are. An extension of any other type, such as a model of the Kotlin
 * framework's, is not: its members are too often plain words.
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

/**
 * Calls `visit` with each character and the depth of braces after it. Each branch of an `#if` starts at the depth the
 * `#if` did, so branches that open a brace apiece and share the one that closes it still add up. `visit` returns false
 * to stop.
 */
function walkBraces(code, start, depth, visit) {
  const conditions = [];
  for (let index = start; index < code.length; index += 1) {
    const character = code[index];
    if (character === "#") {
      const directive = /^#(if|elseif|else|endif)\b/.exec(code.slice(index, index + 7))?.[1];
      if (directive === "if") conditions.push(depth);
      else if (directive === "endif") conditions.pop();
      else if (directive && conditions.length > 0) depth = conditions.at(-1);
    }
    if (character === "{") depth += 1;
    if (character === "}") depth -= 1;
    if (visit(character, depth, index) === false) return;
  }
}

/** The code with what sits inside braces blanked, keeping its line breaks: what stays is at the outer level. */
function outerLevelOf(code) {
  let outer = "";
  walkBraces(code, 0, 0, (character, depth) => {
    // The brace that opens a block stays, as the one that closes it does.
    const level = character === "{" ? depth - 1 : depth;
    outer += level > 0 && character !== "\n" ? " " : character;
  });
  return outer;
}

/** The body of the block whose opening brace ends just before `start`. */
function blockAt(code, start) {
  let end = code.length;
  walkBraces(code, start, 1, (_, depth, index) => {
    if (depth > 0) return true;
    end = index;
    return false;
  });
  return code.slice(start, end);
}

const INITIALIZER =
  /^[ \t]*(?:@\w+(?:\([^)\n]*\))?\s+)*((?:(?:public|internal|fileprivate|private|nonisolated|convenience)\s+)*)init[?!]?\s*(?:<[^>\n]*>)?\(\s*(\w+)/gm;

const isFilePrivate = (modifiers) => /\b(?:file)?private\b/.test(modifiers);

/** The types, functions and values a file gives the rest of the module. */
export function declaredNames(code) {
  return [...outerLevelOf(code).matchAll(DECLARATION)]
    .filter(([, modifiers]) => !isFilePrivate(modifiers))
    .map(([, , name]) => name);
}

/** The extensions a file shares with the rest of the module: the type each one extends and its body. */
function extensionsOf(code) {
  return [...code.matchAll(EXTENSION)]
    .filter(([, modifiers]) => !isFilePrivate(modifiers))
    .map((match) => ({ type: match[2], body: blockAt(code, match.index + match[0].length) }));
}

/** The members a file adds for the rest of the module to Apple's types, or to `types`, as `{ type, name }`. */
export function declaredMembers(code, types = new Set()) {
  return extensionsOf(code)
    .filter(({ type }) => APPLE_TYPES.has(type) || types.has(type))
    .flatMap(({ type, body }) =>
      [...outerLevelOf(body).matchAll(MEMBER)]
        .filter(([, modifiers]) => !isFilePrivate(modifiers))
        .map(([, , name]) => ({ type, name })),
    );
}

/** The initializers a file adds to Apple's types for the rest of the module, by the label of their first argument. */
export function declaredInitializers(code) {
  return extensionsOf(code)
    .filter(({ type }) => APPLE_TYPES.has(type))
    .flatMap(({ type, body }) =>
      [...outerLevelOf(body).matchAll(INITIALIZER)]
        // `init(_ value:)` has no label to tell it from the type's own.
        .filter(([, modifiers, argument]) => !isFilePrivate(modifiers) && argument !== "_")
        .map(([, , argument]) => ({ type, name: `${type}(${argument}:)`, argument })),
    );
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
    return { file, layer: layerOf(file), code, tokens, names: declaredNames(code) };
  });
  // The shared types a screen may extend. A screen's own type is already reported where another folder names it.
  const types = new Set(sources.flatMap((source) => (source.layer.kind === "shared" ? source.names : [])));
  for (const source of sources) {
    source.extensions = extensionsOf(source.code);
    source.members = declaredMembers(source.code, types);
    source.initializers = declaredInitializers(source.code);
  }

  /** What the other files are searched for: each declared name with who declares it and whether a file uses it. */
  const uses = new Map();
  const declare = (kind, owner, name, token, isUsedBy) => {
    const key = `${kind} ${name}`;
    const use = uses.get(key) ?? { name, token, owners: [], isUsedBy: [] };
    use.owners.push(owner);
    use.isUsedBy.push(isUsedBy);
    uses.set(key, use);
  };
  for (const owner of sources) {
    for (const name of owner.names) {
      // A lowercase name before a colon is an argument label or a parameter, not the function or value.
      const label = /^[a-z_]/.test(name) ? "(?!\\s*:)" : "";
      const regex = new RegExp(`(?<![\\w.])${name}\\b${label}`);
      declare("name", owner, name, name, ({ code }) => regex.test(code));
    }
    for (const { type, name } of owner.members) {
      const qualified = new RegExp(`\\.${name}\\b`);
      // Inside another extension of the type, `self` goes without saying.
      const bare = new RegExp(`(?<![\\w.])${name}\\b(?!\\s*:)`);
      declare("member", owner, name, name, ({ code, extensions }) =>
        qualified.test(code) || extensions.some((it) => it.type === type && bare.test(it.body)),
      );
    }
    for (const { type, name, argument } of owner.initializers) {
      const regex = new RegExp(`(?<![\\w.])${type.replace(".", "\\.")}(?:\\.init)?\\(\\s*${argument}\\s*:`);
      declare("init", owner, name, argument, ({ code }) => regex.test(code));
    }
  }

  const violations = [];
  const used = new Set();
  for (const { name, token, owners, isUsedBy } of uses.values()) {
    for (const source of sources) {
      const { file, layer, code, tokens, names } = source;
      // A name the file declares itself, nested or private, is what its own code means by it.
      if (!tokens.has(token) || names.includes(name) || owners.some((owner) => mayUse(layer, owner.layer))) continue;
      if (!isUsedBy.some((isUsed) => isUsed(source))) continue;
      if (new RegExp(`\\b(?:struct|class|enum|protocol|actor|typealias|func|let|var|case)\\s+${token}\\b`).test(code)) continue;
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
