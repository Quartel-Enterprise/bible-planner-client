import fs from 'node:fs'
import os from 'node:os'
import path from 'node:path'

import { RuleTester } from 'eslint'
import tseslint from 'typescript-eslint'
import { afterAll, describe, expect, it } from 'vitest'

import layers, { layerOf } from './layers.js'

RuleTester.afterAll = afterAll
RuleTester.describe = describe
RuleTester.it = it

const src = '/repo/web/src'
const options = [{ src }]
const inDay = `${src}/features/day/DayScreen.tsx`
const inDayFolder = `${src}/features/day/hero/DayHero.tsx`
const inComponents = `${src}/components/search/ListMenus.tsx`

const sideways = (from, to) => ({ messageId: 'sideways', data: { from, to } })

describe('layerOf', () => {
  it('tells a feature, the composition root and a shared folder apart', () => {
    expect(layerOf(`${src}/features/day/DayScreen.tsx`, src)).toEqual({ kind: 'feature', name: 'day' })
    expect(layerOf(`${src}/features/day`, src)).toEqual({ kind: 'feature', name: 'day' })
    expect(layerOf(`${src}/app/App.tsx`, src)).toEqual({ kind: 'root' })
    expect(layerOf(`${src}/main.tsx`, src)).toEqual({ kind: 'root' })
    expect(layerOf(`${src}/lib/format.ts`, src)).toEqual({ kind: 'shared' })
    expect(layerOf(`${src}/test/setup.ts`, src)).toEqual({ kind: 'shared' })
  })

  it('holds a file standing loose in src/features to the shared rule', () => {
    expect(layerOf(`${src}/features/loose.ts`, src)).toEqual({ kind: 'shared' })
  })

  it('leaves a path outside src alone', () => {
    expect(layerOf('/repo/feature/verse/share/logo.png', src)).toBeNull()
  })

  it('holds a loose file to the shared rule also when an import leaves out its extension', () => {
    const tempSrc = fs.mkdtempSync(path.join(os.tmpdir(), 'layers-'))
    try {
      fs.mkdirSync(path.join(tempSrc, 'features'))
      fs.writeFileSync(path.join(tempSrc, 'features', 'loose.ts'), '')
      expect(layerOf(path.join(tempSrc, 'features', 'loose'), tempSrc)).toEqual({ kind: 'shared' })
      expect(layerOf(path.join(tempSrc, 'features', 'day'), tempSrc)).toEqual({ kind: 'feature', name: 'day' })
    } finally {
      fs.rmSync(tempSrc, { recursive: true, force: true })
    }
  })
})

new RuleTester({ languageOptions: { parser: tseslint.parser } }).run('layers', layers, {
  valid: [
    { name: 'a feature imports itself by the alias', filename: inDay, options, code: "import { a } from '@/features/day/model'" },
    { name: 'a feature imports its own folder', filename: inDay, options, code: "import { a } from './hero/DayHero'" },
    { name: "a file in a feature's folder climbs back to the feature", filename: inDayFolder, options, code: "import { a } from '../model'" },
    {
      name: "a feature's own folder may be named as another feature is",
      filename: inDayFolder,
      options,
      code: "import { a } from '../read/helper'",
    },
    { name: 'a feature imports the shared folders', filename: inDay, options, code: "import { a } from '@/components/study/StudyBadge'; import { b } from '@/lib/format'" },
    { name: 'a feature imports a package', filename: inDay, options, code: "import { a } from 'bibleplanner-shared'" },
    {
      name: 'a feature imports a file of another tree',
      filename: `${src}/features/share-verse/shareCard.ts`,
      options,
      code: "import logo from '../../../../feature/verse/share/src/commonMain/bundledFiles/logo.png'",
    },
    { name: 'the app imports features', filename: `${src}/app/App.tsx`, options, code: "import { a } from '@/features/day/DayScreen'; import { b } from '@/features/read/ReadScreen'" },
    { name: 'main.tsx imports a feature', filename: `${src}/main.tsx`, options, code: "import { a } from '@/features/episode-link/link'" },
    { name: 'a shared folder imports another one', filename: inComponents, options, code: "import { a } from '@/lib/format'; import { b } from '../SearchField'" },
    { name: 'day and day-study are two features, and each imports itself', filename: `${src}/features/day-study/DayStudyScreen.tsx`, options, code: "import { a } from '@/features/day-study/model'" },
  ],
  invalid: [
    { name: 'by the alias', filename: inDay, options, code: "import { a } from '@/features/read/model'", errors: [sideways('day', 'read')] },
    { name: 'a type', filename: inDay, options, code: "import type { A } from '@/features/read/model'", errors: [sideways('day', 'read')] },
    { name: 'a feature whose name starts as this one does', filename: inDay, options, code: "import { a } from '@/features/day-study/model'", errors: [sideways('day', 'day-study')] },
    { name: 'the folder of another feature', filename: inDay, options, code: "import { a } from '@/features/read'", errors: [sideways('day', 'read')] },
    { name: 'by a relative path', filename: inDay, options, code: "import { a } from '../read/model'", errors: [sideways('day', 'read')] },
    { name: "from a folder of the feature", filename: inDayFolder, options, code: "import { a } from '../../read/model'", errors: [sideways('day', 'read')] },
    { name: 'by a path that climbs to src and comes back', filename: inDay, options, code: "import { a } from '../../features/read/model'", errors: [sideways('day', 'read')] },
    { name: 'by a path that goes through its own folder', filename: inDay, options, code: "import { a } from './../day/../read/model'", errors: [sideways('day', 'read')] },
    { name: 'exported again', filename: inDay, options, code: "export { a } from '@/features/read/model'; export * from '../profile/model'", errors: [sideways('day', 'read'), sideways('day', 'profile')] },
    { name: 'loaded lazily', filename: inDay, options, code: "const load = () => import('@/features/read/ReadScreen')", errors: [sideways('day', 'read')] },
    { name: "as a type's import()", filename: inDay, options, code: "type State = import('@/features/read/model').ReadState; type Format = typeof import('../read/format')", errors: [sideways('day', 'read'), sideways('day', 'read')] },
    {
      name: "in a test's module calls",
      filename: `${src}/features/day/DayContent.test.tsx`,
      options,
      code: "vi.mock('@/features/read/revealPhrase', () => ({})); const actual = await vi.importActual('../read/format')",
      errors: [sideways('day', 'read'), sideways('day', 'read')],
    },
    {
      name: 'by a template without placeholders',
      filename: `${src}/features/day/DayContent.test.tsx`,
      options,
      code: "const load = () => import(`@/features/read/ReadScreen`); vi.mock(`../read/format`)",
      errors: [sideways('day', 'read'), sideways('day', 'read')],
    },
    { name: 'by import = require()', filename: inDay, options, code: "import read = require('../read/model')", errors: [sideways('day', 'read')] },
    { name: 'a feature imports the app', filename: inDay, options, code: "import { App } from '@/app/App'", errors: [{ messageId: 'featureToApp', data: { from: 'day' } }] },
    { name: 'a shared folder imports a feature', filename: inComponents, options, code: "import { a } from '@/features/read/model'", errors: [{ messageId: 'sharedToFeature' }] },
    { name: 'a shared folder imports the app', filename: `${src}/lib/format.ts`, options, code: "import { App } from '../app/App'", errors: [{ messageId: 'sharedToFeature' }] },
    { name: "the tests' setup imports a feature", filename: `${src}/test/setup.ts`, options, code: "import '@/features/read/testData'", errors: [{ messageId: 'sharedToFeature' }] },
    { name: 'a file loose in src/features imports a feature', filename: `${src}/features/loose.ts`, options, code: "import { a } from './read/model'", errors: [{ messageId: 'sharedToFeature' }] },
  ],
})
