import fs from 'node:fs'
import path from 'node:path'

/*
 * The layers of src, mirroring the Gradle rule `:feature:.* -X> :feature:.*` (docs/architecture/module-structure.md):
 * a feature never imports another feature, and what two of them need goes down to a shared folder, never sideways.
 * Only the composition root (src/app and src/main.tsx) imports features, and puts one's screen inside another's.
 *
 * Why a rule of its own: no-restricted-imports only reads the text of an import, so it can't tell `../read/format`
 * from a folder of the feature itself, follow a path that climbs and comes back, or see a type's `import()` or a
 * test's `vi.mock()`. This one resolves the path and compares where the two files stand.
 */

const ALIAS = '@/'
const ROOT_FILES = new Set(['main.tsx', 'main.ts', 'main'])
/** Vitest's calls that name a module to load or replace, by the method of `vi`. */
const VITEST_MODULE_CALLS = new Set(['mock', 'doMock', 'unmock', 'doUnmock', 'importActual', 'importMock'])
/** The extensions an import may leave out, as Vite resolves them. */
const MODULE_EXTENSIONS = ['.ts', '.tsx', '.mts', '.js', '.jsx', '.mjs', '.json']

/** Whether an import that leaves out the extension names a file, rather than a folder's index. */
function isModuleFile(file) {
  return MODULE_EXTENSIONS.some((extension) => fs.existsSync(file + extension))
}

/** The path with its links followed, so it compares with src however either was reached; as given when it doesn't exist. */
function realPath(file) {
  try {
    return fs.realpathSync(file)
  } catch {
    return file
  }
}

/**
 * Where a path of src stands: a feature (by its folder's name), the composition root, or a shared folder; null for a
 * path outside src, which is another tree's (the Kotlin modules' bundled files) or a package's.
 */
export function layerOf(file, src) {
  const relative = path.relative(src, file)
  if (relative === '' || relative.startsWith('..') || path.isAbsolute(relative)) return null
  const [top, second, ...rest] = relative.split(path.sep)
  // Why: a file standing loose in src/features belongs to no feature, so it is held to the shared folders' rule, also
  // when an import leaves out its extension.
  if (top === 'features' && second !== undefined && (rest.length > 0 || (path.extname(second) === '' && !isModuleFile(file)))) {
    return { kind: 'feature', name: second }
  }
  if (top === 'app' || (second === undefined && ROOT_FILES.has(top))) return { kind: 'root' }
  return { kind: 'shared' }
}

/** The text an import names: a string, or a template without placeholders (`import(\`…\`)`); null for anything else. */
function specifierOf(source) {
  if (source?.type === 'Literal' && typeof source.value === 'string') return source.value
  if (source?.type === 'TemplateLiteral' && source.expressions.length === 0) return source.quasis[0]?.value.cooked ?? null
  return null
}

/** The file an import names, null for a package (`react`, `bibleplanner-shared`). */
function resolveImport(specifier, file, src) {
  if (specifier.startsWith(ALIAS)) return path.join(src, specifier.slice(ALIAS.length))
  if (specifier.startsWith('.')) return path.resolve(path.dirname(file), specifier)
  return null
}

/** The message's id for an import that breaks the layers, null for one that keeps them. */
function violation(from, to) {
  if (from === null || to === null || from.kind === 'root') return null
  if (from.kind === 'feature') {
    if (to.kind === 'feature' && to.name !== from.name) return 'sideways'
    return to.kind === 'root' ? 'featureToApp' : null
  }
  return to.kind === 'shared' ? null : 'sharedToFeature'
}

function isVitestModuleCall(node) {
  const { callee } = node
  return (
    callee.type === 'MemberExpression' &&
    callee.object.type === 'Identifier' &&
    callee.object.name === 'vi' &&
    callee.property.type === 'Identifier' &&
    VITEST_MODULE_CALLS.has(callee.property.name)
  )
}

export default {
  meta: {
    type: 'problem',
    docs: { description: 'Keep the layers of src: features never import each other, shared folders never import features.' },
    schema: [
      {
        type: 'object',
        properties: { src: { type: 'string', description: "The absolute path of the app's src folder." } },
        required: ['src'],
        additionalProperties: false,
      },
    ],
    messages: {
      sideways:
        "The feature '{{from}}' imports the feature '{{to}}'. A feature never imports another feature: move what they share down to src/components or src/lib, or let src/app put the two together.",
      featureToApp:
        "The feature '{{from}}' imports the app. A feature never imports src/app: it is the composition root, and hands a feature what it needs.",
      sharedToFeature:
        'A shared folder never imports a feature or the app: move what it needs from one down to it.',
    },
  },
  create(context) {
    // Why: a path reached through a link would stand outside src, and the rule would pass every import of the file.
    const src = realPath(context.options[0].src)
    const filename = realPath(context.filename)
    const from = layerOf(filename, src)

    function check(source) {
      const specifier = specifierOf(source)
      if (specifier === null) return
      const target = resolveImport(specifier, filename, src)
      if (target === null) return
      const to = layerOf(target, src)
      const messageId = violation(from, to)
      if (messageId === null) return
      context.report({ node: source, messageId, data: { from: from.name ?? '', to: to.name ?? '' } })
    }

    return {
      ImportDeclaration: (node) => check(node.source),
      ExportNamedDeclaration: (node) => check(node.source),
      ExportAllDeclaration: (node) => check(node.source),
      ImportExpression: (node) => check(node.source),
      // Why: `type State = import('…').State`, which the parser gives a node of its own.
      TSImportType: (node) => check(node.source ?? node.argument?.literal),
      // Why: `import read = require('…')`.
      TSExternalModuleReference: (node) => check(node.expression),
      CallExpression: (node) => {
        if (isVitestModuleCall(node)) check(node.arguments[0])
      },
    }
  },
}
