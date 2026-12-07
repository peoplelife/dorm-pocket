import assert from 'node:assert/strict'
import test from 'node:test'
import * as time from '../src/utils/time.ts'

test('admin timestamps use zero-padded local date and 24-hour time', () => {
  for (const [input, expected] of [
    [new Date(2026, 0, 2, 3, 4, 5).toISOString(), '2026-01-02 03:04:05'],
    [new Date(2026, 10, 30, 16, 20, 5).toISOString(), '2026-11-30 16:20:05'],
    [new Date(2026, 0, 2, 0, 0, 0).toISOString(), '2026-01-02 00:00:00'],
  ]) assert.equal(time.formatDateTime(input), expected)
})

test('admin displays a placeholder for absent or invalid timestamps', () => {
  for (const value of [undefined, null, '', 'invalid']) assert.equal(time.formatDateTime(value), '—')
})
