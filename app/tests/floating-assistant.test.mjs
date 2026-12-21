import assert from 'node:assert/strict'
import test from 'node:test'
import { assistantBounds, clampPoint, dockPoint, restorePreference, updateGesture } from '../src/utils/floating-assistant.ts'

test('the mascot remains inside the page column, safe areas, keyboard and footer at different sizes', () => {
  const phone = assistantBounds({ width: 390, height: 844, top: 47, bottom: 34, footer: 92, keyboard: 0 }, 64)
  assert.deepEqual(phone, { left: 12, right: 314, top: 59, bottom: 676 })
  assert.deepEqual(clampPoint({ x: -90, y: 900 }, phone), { x: 12, y: 676 })
  const desktop = assistantBounds({ width: 1200, height: 800, top: 0, bottom: 0, footer: 70, keyboard: 0 }, 64)
  assert.equal(desktop.left, 332)
  assert.equal(desktop.right, 804)
  const keyboard = assistantBounds({ width: 390, height: 844, top: 47, bottom: 34, footer: 92, keyboard: 300 }, 64)
  assert.equal(keyboard.bottom, 468)
  assert.equal(clampPoint({ x: 999, y: 999 }, keyboard).y, 468)
  const tiny = assistantBounds({ width: 320, height: 240, top: 30, bottom: 0, footer: 150, keyboard: 150 }, 64)
  assert.ok(tiny.bottom >= tiny.top)
})

test('release snaps to the nearest edge and remembers a relative vertical position', () => {
  const bounds = { left: 12, right: 314, top: 12, bottom: 612 }
  assert.deepEqual(dockPoint({ x: 30, y: 312 }, bounds), { edge: 'left', ratio: 0.5 })
  assert.deepEqual(dockPoint({ x: 300, y: 999 }, bounds), { edge: 'right', ratio: 1 })
  assert.deepEqual(restorePreference({ version: 1, edge: 'left', ratio: 0.5 }), { edge: 'left', ratio: 0.5 })
  assert.deepEqual(restorePreference({ version: 1, edge: 'left', ratio: 0.5, collapsed: true }), { edge: 'left', ratio: 0.5 })
  for (const value of [null, 'invalid', { version: 2 }, { version: 1, edge: 'left', ratio: NaN }, { version: 1, edge: 'right', ratio: Infinity }, { version: 1, edge: 'left', ratio: 1.1, collapsed: true }]) {
    assert.deepEqual(restorePreference(value), { edge: 'right', ratio: 0.85 })
  }
})

test('small touch jitter stays a click; a drag never becomes a click even after returning to the start', () => {
  const bounds = { left: 12, right: 314, top: 12, bottom: 612 }
  const start = { x: 300, y: 300 }
  assert.deepEqual(updateGesture(start, { x: 3, y: 4 }, false, bounds), { point: start, dragged: false })
  const moved = updateGesture(start, { x: -40, y: 20 }, false, bounds)
  assert.deepEqual(moved, { point: { x: 260, y: 320 }, dragged: true })
  assert.equal(updateGesture(start, { x: 0, y: 0 }, moved.dragged, bounds).dragged, true)
  assert.deepEqual(updateGesture(start, { x: 999, y: -999 }, false, bounds).point, { x: 314, y: 12 })
})
