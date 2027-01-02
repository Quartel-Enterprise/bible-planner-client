// The tests of scripts/check_swift_screen_layers.mjs, the layers of the Apple app's screens:
// node --test scripts/check_swift_screen_layers.test.mjs

import assert from "node:assert/strict";
import { execFileSync, spawnSync } from "node:child_process";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { test } from "node:test";
import { fileURLToPath } from "node:url";

import { check, codeOf, declaredMembers, declaredNames, layerOf } from "./check_swift_screen_layers.mjs";

const SCRIPT = path.join(path.dirname(fileURLToPath(import.meta.url)), "check_swift_screen_layers.mjs");

const broken = (files, exceptions = []) =>
  check(files, exceptions).violations.map(({ file, from, to, name }) => `${file}: ${from} -> ${to} ${name}`);

const READ = "struct ReadHighlight {}\n";

test("a screen folder never uses another one's type", () => {
  assert.deepEqual(broken({ "Read/Highlight.swift": READ, "Verse/Picker.swift": "let a = ReadHighlight()" }), [
    "Verse/Picker.swift: Verse -> Read ReadHighlight",
  ]);
});

test("a screen uses its own types, the shared ones and the loose files'", () => {
  const files = {
    "Read/Highlight.swift": `${READ}struct ReadView { let a: ReadHighlight; let b: Kit; let c: Loose }`,
    "Shared/Reader/Kit.swift": "struct Kit {}",
    "Loose.swift": "struct Loose {}",
  };
  assert.deepEqual(broken(files), []);
});

test("neither Shared nor a loose file uses a screen's type", () => {
  const files = {
    "Read/Highlight.swift": READ,
    "Shared/Kit.swift": "let a = ReadHighlight()",
    "Loose.swift": "let b = ReadHighlight()",
  };
  assert.deepEqual(broken(files), [
    "Loose.swift: Shared -> Read ReadHighlight",
    "Shared/Kit.swift: Shared -> Read ReadHighlight",
  ]);
});

test("the composition root uses every screen, and nothing uses the composition root", () => {
  const files = {
    "Read/Highlight.swift": `${READ}let a: SwiftUINativeScreenFactory? = nil`,
    "SwiftUINativeScreenFactory.swift": "final class SwiftUINativeScreenFactory { let b = ReadHighlight() }",
  };
  assert.deepEqual(broken(files), [
    "Read/Highlight.swift: Read -> the composition root SwiftUINativeScreenFactory",
  ]);
});

test("a member added to an Apple type is a use too", () => {
  const files = {
    "Preferences/Styles.swift": "extension View {\n    func rowStyle() -> some View { self }\n}",
    "Profile/Row.swift": "let row = Text(title).rowStyle()",
  };
  assert.deepEqual(broken(files), ["Profile/Row.swift: Profile -> Preferences rowStyle"]);
});

test("an extension with an attribute or a header over two lines is read too", () => {
  const code = codeOf(
    "@available(iOS 26.0, *) extension View {\n    func a() {}\n}\nextension Array\n    where Element == Int {\n    func b() {}\n}",
  );
  assert.deepEqual(declaredMembers(code), ["a", "b"]);
});

test("an extension of a nested Apple type is read by its qualified name", () => {
  const code = codeOf('extension Notification.Name {\n    static let a = Notification.Name("a")\n}');
  assert.deepEqual(declaredMembers(code), ["a"]);
});

test("a nested block comment ends with its outer one", () => {
  const text = "/* a /* b */ ReadHighlight */";
  assert.deepEqual(broken({ "Read/Highlight.swift": READ, "Verse/Text.swift": text }), []);
});

test("a protocol or actor a file keeps to itself is not another screen's", () => {
  const files = {
    "Read/Kinds.swift": "protocol Marker {}\nactor Store {}",
    "Verse/Own.swift": "private protocol Marker {}\nprivate actor Store {}\nlet a: (any Marker, Store)? = nil",
  };
  assert.deepEqual(broken(files), []);
});

test("an exception holds for any of the screens that declare the member", () => {
  const member = "extension View {\n    func rowStyle() {}\n}";
  const files = { "Day/Style.swift": member, "Read/Style.swift": member, "Verse/Row.swift": "a.rowStyle()" };
  assert.deepEqual(broken(files, [{ from: "Verse", to: "Read", name: "rowStyle", reason: "why" }]), []);
});

test("names in comments and strings are no use, and names in an interpolation are", () => {
  const text = [
    "// ReadHighlight",
    "/* ReadHighlight */",
    'let a = "ReadHighlight // not a comment"',
    'let b = #"ReadHighlight"#',
    'let c = """',
    "ReadHighlight",
    '"""',
  ].join("\n");
  assert.deepEqual(broken({ "Read/Highlight.swift": READ, "Verse/Text.swift": text }), []);
  assert.deepEqual(broken({ "Read/Highlight.swift": READ, "Verse/Text.swift": 'let a = "\\(ReadHighlight())"' }), [
    "Verse/Text.swift: Verse -> Read ReadHighlight",
  ]);
});

test("what a file keeps to itself is not what the others mean by the name", () => {
  const files = {
    "Read/Row.swift": "private struct Row {}\nfileprivate enum Tab {}",
    "Books/Row.swift": "let a = Row(); let b = Tab()",
    "Day/Highlight.swift": "struct Card {\n    struct ReadHighlight {}\n    let a = ReadHighlight()\n}",
    "Read/Highlight.swift": READ,
  };
  assert.deepEqual(broken(files), []);
});

test("an exception lets its use through, and one no longer needed is told", () => {
  const files = { "Read/Highlight.swift": READ, "Verse/Picker.swift": "let a = ReadHighlight()" };
  const needed = { from: "Verse", to: "Read", name: "ReadHighlight", reason: "why" };
  const stale = { from: "Day", to: "Read", name: "ReadHighlight", reason: "why" };

  assert.deepEqual(broken(files, [needed]), []);
  assert.deepEqual(check(files, [needed, stale]).unusedExceptions, [stale]);
});

test("the declarations of a file are its outer level's, but for the private ones", () => {
  const code = codeOf(
    "struct A {\n    let inner = 1\n}\n@Observable\nfinal class B {}\nprivate struct C {}\nfunc d() {}",
  );
  assert.deepEqual(declaredNames(code), ["A", "B", "d"]);
});

test("the members are those of the Apple types' extensions", () => {
  const code = codeOf(
    "extension View {\n    func a() -> some View { let local = 1; return self }\n    private func b() {}\n}\n" +
      "extension EnvironmentValues {\n    @Entry var c = false\n}\nextension Model {\n    var d: Int { 1 }\n}",
  );
  assert.deepEqual(declaredMembers(code), ["a", "c"]);
});

test("a folder of NativeScreens is a screen, but for Shared", () => {
  assert.deepEqual(layerOf("Read/ReadView.swift"), { kind: "screen", name: "Read" });
  assert.deepEqual(layerOf("Shared/Covers/CoverView.swift"), { kind: "shared" });
  assert.deepEqual(layerOf("Platform.swift"), { kind: "shared" });
  assert.deepEqual(layerOf("SwiftUINativeScreenFactory.swift"), { kind: "root" });
});

test("the command fails on a use that breaks the layers, and passes without it", (context) => {
  const root = fs.mkdtempSync(path.join(os.tmpdir(), "layers-"));
  context.after(() => fs.rmSync(root, { recursive: true, force: true }));
  const screens = path.join(root, "iosApp/iosApp/NativeScreens");
  fs.mkdirSync(path.join(screens, "Read"), { recursive: true });
  fs.mkdirSync(path.join(screens, "Verse"));
  fs.writeFileSync(path.join(screens, "Read/Highlight.swift"), READ);
  assert.match(execFileSync("node", [SCRIPT, root], { encoding: "utf8" }), /keep their layers \(1 files\)/);

  fs.writeFileSync(path.join(screens, "Verse/Picker.swift"), "let a = ReadHighlight()");
  const result = spawnSync("node", [SCRIPT, root], { encoding: "utf8" });

  assert.equal(result.status, 1);
  assert.match(result.stderr, /Verse\/Picker\.swift: Verse uses 'ReadHighlight' of Read \(Read\/Highlight\.swift\)/);
});

test("the app's own screens keep their layers", () => {
  execFileSync("node", [SCRIPT], { encoding: "utf8" });
});
