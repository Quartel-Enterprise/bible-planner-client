#!/usr/bin/env python3

"""
Check that every string resource declared in the default locale is referenced by the code.

Shared strings: each `<module>/src/commonMain/bundledStrings/values/strings.xml` generates, through the
`bundledStrings` plugin, a `BundledStrings` object in `bibleplanner.<module path>.generated.strings` with one
property per `<string>`, so a string is used when a file that imports that object reads `BundledStrings.<name>`.
A file may import it under another name with `Strings` in it (`BookStrings`): the `translations` workflow knows a read
by that word, so the reads through any other name don't count.

Android resources: each `<module>/src/<sourceSet>/res/values/strings.xml` is used when some Kotlin
code references `R.string.<name>`/`R.plurals.<name>` (also through an alias such as
`import ...designsystem.R as DesignSystemR`), or some XML references `@string/<name>`.

Android Lint's `UnusedResources` can't do this job: it doesn't see the generated `BundledStrings` reads.

Exits with a non-zero status when anything is unused, so it can gate CI.
"""

import os
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

# Root package every module's generated `BundledStrings` object lives under
RES_PACKAGE_ROOT = 'bibleplanner'

# Android resources the build or the platform reads by name, never through code
ANDROID_RESERVED_NAMES = {'app_name'}

# Directories that never contain source files
EXCLUDE_DIRS = {
    'build', '.gradle', '.kotlin', '.git', '.idea', '.claude',
    'node_modules', 'generated', 'intermediates', 'tmp',
}


def find_project_root():
    """Find the project root by searching upward for `settings.gradle.kts`."""
    current = Path(__file__).resolve().parent
    for _ in range(10):
        if (current / 'settings.gradle.kts').exists():
            return current
        parent = current.parent
        if parent == current:
            break
        current = parent
    return Path(__file__).resolve().parent.parent


def find_source_files(root):
    """Return every file outside of excluded directories, sorted."""
    found = []
    for folder, subfolders, names in os.walk(root):
        # Why: pruned here, so a checkout's worktrees, build folders and node_modules are never walked.
        subfolders[:] = [name for name in subfolders if name not in EXCLUDE_DIRS]
        found.extend(Path(folder, name) for name in names)
    return sorted(found)


def find_files(files, pattern):
    """Return the files matching `pattern`, in the order given."""
    return [path for path in files if path.match(pattern)]


def read_resources(path):
    """Return the `(kind, name)` pairs of every `<string>`/`<plurals>` declared in a strings.xml."""
    resources = []
    for element in ET.parse(path).getroot():
        name = element.get('name')
        if element.tag in ('string', 'plurals') and name:
            resources.append((element.tag, name))
    return resources


def module_dir(strings_path):
    """Return the module directory owning `<module>/src/<sourceSet>/<kind>/values/strings.xml`."""
    return strings_path.parents[4]


def generated_package(root, strings_path, kind):
    relative = module_dir(strings_path).relative_to(root)
    return '.'.join((RES_PACKAGE_ROOT, *relative.parts, 'generated', kind))


def bundled_string_names(kotlin_files):
    """Map each `BundledStrings` package to the names read as `BundledStrings.<name>` in the files importing it."""
    import_line = re.compile(r'^import\s+([\w.]+)\.BundledStrings(?:\s+as\s+(\w*Strings\w*))?\s*$', re.MULTILINE)
    names = {}
    for source in kotlin_files:
        for match in import_line.finditer(source):
            name = re.escape(match.group(2) or 'BundledStrings')
            # Why: a Kotlin keyword key is generated in backticks (BundledStrings.`in`).
            names.setdefault(match.group(1), set()).update(re.findall(rf'\b{name}\.`?(\w+)`?', source))
    return names


def android_string_references(kotlin_files, xml_sources):
    """Return the `(kind, name)` pairs of the Android resources that the Kotlin code or an XML file references."""
    # Why: one pass over the sources. A search of all of them per string took a minute and a half on CI.
    references = set()
    for source in kotlin_files:
        references.update(re.findall(r'R\.(string|plurals)\.(\w+)', source))
    for name in re.findall(r'@string/(\w+)', xml_sources):
        references.update((('string', name), ('plurals', name)))
    return references


def annotate(path, message):
    """Emit a GitHub Actions error annotation when running in CI."""
    if os.environ.get('GITHUB_ACTIONS') == 'true':
        print(f"::error file={path}::{message}")


def main():
    root = find_project_root()
    # Why: one walk of the checkout, which every search below filters.
    files = find_source_files(root)
    kotlin_files = [path.read_text(encoding='utf-8', errors='ignore') for path in find_files(files, '*.kt')]
    xml_sources = '\n'.join(
        path.read_text(encoding='utf-8', errors='ignore')
        for path in find_files(files, '*.xml')
        if path.parent.name != 'values' and not path.parent.name.startswith('values-')
    )
    bundled_names = bundled_string_names(kotlin_files)
    android_references = android_string_references(kotlin_files, xml_sources)

    problems = []
    checked = 0

    for strings_path in find_files(files, 'bundledStrings/values/strings.xml'):
        bundled = bundled_names.get(generated_package(root, strings_path, 'strings'), set())
        unused = [name for _, name in read_resources(strings_path) if name not in bundled]
        checked += 1
        if unused:
            problems.append((strings_path.relative_to(root), unused))

    for strings_path in find_files(files, 'res/values/strings.xml'):
        unused = [
            name for kind, name in read_resources(strings_path)
            if name not in ANDROID_RESERVED_NAMES
            and (kind, name) not in android_references
        ]
        checked += 1
        if unused:
            problems.append((strings_path.relative_to(root), unused))

    if problems:
        count = sum(len(unused) for _, unused in problems)
        print(f"❌ Unused strings check failed ({count} unused strings):\n")
        for path, unused in problems:
            message = f"never referenced: {', '.join(unused)}"
            annotate(path, message)
            print(f"  {path}: {message}")
        print("\nDelete them from values/strings.xml and from every translation next to it.")
        return 1

    print(f"✅ Every string in {checked} resource files is referenced by the code")
    return 0


if __name__ == '__main__':
    sys.exit(main())
