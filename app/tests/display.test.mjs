import assert from 'node:assert/strict'
import test from 'node:test'
import { dateTime, etaLabel } from '../src/utils/display.ts'

test('dateTime displays zero-padded local date and 24-hour time', () => {
  assert.equal(dateTime(new Date(2026, 0, 2, 3, 4, 5).toISOString()), '2026-01-02 03:04:05')
  assert.equal(dateTime(new Date(2026, 10, 30, 16, 20, 5).toISOString()), '2026-11-30 16:20:05')
  assert.equal(dateTime(new Date(2026, 0, 2, 0, 0, 0).toISOString()), '2026-01-02 00:00:00')
})

test('etaLabel uses the same full date and time for each endpoint', () => {
  const start = new Date(2026, 0, 2, 23, 55, 0).toISOString()
  const end = new Date(2026, 0, 3, 0, 10, 0).toISOString()
  assert.equal(etaLabel(start, end), '2026-01-02 23:55:00 — 2026-01-03 00:10:00')
})

test('missing or invalid dates never display broken time components', () => {
  for (const value of [undefined, null, '', 'invalid']) assert.equal(dateTime(value), '待确认')
  assert.equal(etaLabel(null, null), '送达时间以结算为准')
})
