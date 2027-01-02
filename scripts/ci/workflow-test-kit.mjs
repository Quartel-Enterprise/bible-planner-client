// What the tests of the workflows' scripts share: a folder with a stand-in for gh (gh-stand-in.mjs), which answers
// each request with what the test stored for it, so no test reaches GitHub, the script of a workflow's step and a
// temporary repository for the scripts that read what a change touches.

import assert from "node:assert/strict";
import { execFileSync, spawnSync } from "node:child_process";
import { chmodSync, existsSync, mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

import { GH } from "./gh-stand-in.mjs";

export const HERE = dirname(fileURLToPath(import.meta.url));
export const REPO = "quartel/bible";

/** The workflow of this name, as it is written. */
export const workflow = (name) => readFileSync(join(HERE, "..", "..", ".github", "workflows", `${name}.yml`), "utf8");

// Why: the developer's own git settings (a signing key, hooks) stay out of the temporary repositories, and so does
// the maintenance a commit may start in the background, which would still be writing when a test removes its folder.
const GIT_ENV = {
  PATH: process.env.PATH,
  GIT_CONFIG_GLOBAL: "/dev/null",
  GIT_CONFIG_NOSYSTEM: "1",
  GIT_CONFIG_COUNT: "2",
  GIT_CONFIG_KEY_0: "gc.auto",
  GIT_CONFIG_VALUE_0: "0",
  GIT_CONFIG_KEY_1: "maintenance.auto",
  GIT_CONFIG_VALUE_1: "false",
  GIT_AUTHOR_NAME: "test",
  GIT_AUTHOR_EMAIL: "test@example.com",
  GIT_COMMITTER_NAME: "test",
  GIT_COMMITTER_EMAIL: "test@example.com",
};

/** A repository in a temporary folder of its own, for a script that reads what the last commit changed. */
export const repository = () => {
  const folder = mkdtempSync(join(tmpdir(), "workflow-changes-"));
  const git = (...args) => execFileSync("git", args, { cwd: folder, env: GIT_ENV, stdio: "pipe" });
  git("init", "--quiet", "--initial-branch=main");
  return {
    folder,
    write: (path, content = `${path}\n`) => {
      mkdirSync(dirname(join(folder, path)), { recursive: true });
      writeFileSync(join(folder, path), content);
    },
    commit: (message = "commit") => {
      git("add", "--all");
      git("commit", "--quiet", "--allow-empty", "--message", message);
    },
    /** Runs the script in the repository as it is, and returns what it wrote for the job. */
    run: (script, environment) => {
      const output = join(folder, ".git", "output");
      writeFileSync(output, "");
      const env = { ...GIT_ENV, GITHUB_OUTPUT: output, ...environment };
      const { status, stderr } = spawnSync("bash", [script], { cwd: folder, encoding: "utf8", env });
      assert.equal(status, 0, stderr);
      return readFileSync(output, "utf8").trim();
    },
    remove: () => rmSync(folder, { recursive: true, force: true }),
  };
};

/** A folder of its own for a test, with the stand-in on its PATH. */
export const standIn = () => {
  const folder = mkdtempSync(join(tmpdir(), "workflow-test-"));
  mkdirSync(join(folder, "bin"));
  writeFileSync(join(folder, "bin", "gh"), GH);
  chmodSync(join(folder, "bin", "gh"), 0o755);
  return {
    folder,
    /** Runs a script against the stand-in, which answers with these. */
    run: (script, answers, environment) => {
      writeFileSync(join(folder, "answers.json"), JSON.stringify(answers));
      return spawnSync("bash", ["-e", script], {
        cwd: folder,
        encoding: "utf8",
        env: {
          PATH: `${join(folder, "bin")}:${process.env.PATH}`,
          GH_LOG: join(folder, "gh.log"),
          GH_ANSWERS: join(folder, "answers.json"),
          GH_REPO: REPO,
          GH_TOKEN: "a-token",
          ...environment,
        },
      });
    },
    /** The calls the stand-in took, one a line as gh would have got them. */
    calls: () => (existsSync(join(folder, "gh.log")) ? readFileSync(join(folder, "gh.log"), "utf8").trim().split("\n") : []),
    remove: () => rmSync(folder, { recursive: true, force: true }),
  };
};

/** The script of the workflow's step of this name, as the runner would run it. */
export const stepScript = (text, name) => {
  const lines = text.split("\n");
  const step = lines.findIndex((line) => line.trim() === `- name: ${name}`);
  const start = lines.findIndex((line, index) => index > step && /^\s+run: \|\s*$/.test(line));
  assert.ok(step >= 0 && start > step, `${name} has a script`);
  assert.equal(lines.slice(step + 1, start).filter((line) => /^\s+- /.test(line)).length, 0, `${name} has a script of its own`);
  const indent = lines[start].search(/\S/);
  const script = [];
  for (const line of lines.slice(start + 1)) {
    if (line.trim() !== "" && line.search(/\S/) <= indent) break;
    script.push(line.slice(indent + 2));
  }
  return script.join("\n");
};

/** One of GitHub's filter patterns: a `**` and a slash is any folders or none, `**` anything, `*` anything but a slash. */
const matcher = (pattern) => {
  const wildcards = { "**/": "(?:.*/)?", "**": ".*", "*": "[^/]*" };
  const source = pattern.replace(/\*\*\/|\*\*|\*|[.+?^${}()|[\]\\]/g, (token) => wildcards[token] ?? `\\${token}`);
  return new RegExp(`^${source}$`);
};

/** The `paths` or `paths-ignore` filter of the workflow's event: its patterns, and whether a change to these files starts it. */
export const pathFilter = (text, event) => {
  const [, block] = text.match(new RegExp(`^  ${event}:\\n((?: {4}.*\\n)+)`, "m")) ?? [];
  const [, kind, list] = block?.match(/^ {4}(paths(?:-ignore)?):\n((?: {6}.*\n)+)/m) ?? [];
  assert.ok(list, `${event} has a filter`);
  const patterns = [...list.matchAll(/^ {6}- '(.*)'$/gm)].map(([, pattern]) => pattern);
  const rules = patterns.map((pattern) => ({ negative: pattern.startsWith("!"), regExp: matcher(pattern.replace(/^!/, "")) }));
  // The last pattern that matches a file decides.
  const matches = (file) => rules.reduce((matched, { negative, regExp }) => (regExp.test(file) ? !negative : matched), false);
  return { patterns, starts: (files) => files.some((file) => matches(file) === (kind === "paths")) };
};
