import assert from 'node:assert/strict'
import { test } from 'node:test'
import { drawingsOf, greyOf } from './covers.mjs'

test('a fill and a line turn into their luminance and keep their opacity', () => {
  const grey = greyOf({ shapes: [{ ty: 'fl', c: { a: 0, k: [1, 0, 0, 0.5] } }, { ty: 'st', c: { k: [0, 1, 0] } }] })

  assert.deepEqual(grey.shapes[0].c.k, [0.2126, 0.2126, 0.2126, 0.5])
  assert.deepEqual(grey.shapes[1].c.k, [0.7152, 0.7152, 0.7152])
})

test('each keyframe of an animated color turns grey', () => {
  const grey = greyOf({ ty: 'fl', c: { a: 1, k: [{ t: 0, s: [0, 0, 1], e: [1, 1, 1] }, { t: 9 }] } })

  assert.deepEqual(grey.c.k, [{ t: 0, s: [0.0722, 0.0722, 0.0722], e: [1, 1, 1] }, { t: 9 }])
})

test('what is no color stays as it is', () => {
  const shape = { ty: 'sh', c: { k: [1, 0, 0] }, ks: { k: { v: [[0, 1]] } } }

  assert.deepEqual(greyOf(shape), shape)
})

test('a color of fewer than three channels stays as it is, as in CoverGreyMaker', () => {
  const shape = { ty: 'fl', c: { k: [] }, shapes: [{ ty: 'st', c: { k: [0.5, 0.5] } }] }

  assert.deepEqual(greyOf(shape), shape)
})

test('the drawings take the names the seed asks for', () => {
  const drawings = drawingsOf(['covers/1-kings.svg', 'thumbnails/genesis/03.svg', 'thumbnails/exodus/09.svg', 'thumbnails/exodus/10.svg', 'covers/a.json'])

  assert.deepEqual(drawings, [
    { from: 'covers/1-kings.svg', to: '1-kings.webp' },
    { from: 'thumbnails/genesis/03.svg', to: 'episode_3.webp' },
    { from: 'thumbnails/exodus/09.svg', to: 'exodus_9.webp' },
  ])
})
