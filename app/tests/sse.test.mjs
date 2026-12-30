import assert from 'node:assert/strict'
import test from 'node:test'

test('SSE preserves split UTF-8 Chinese, frame boundaries, comments and multiline data', async () => {
  const { createSseParser } = await import('../src/utils/sse.ts')
  const events = [], decoder = new TextDecoder()
  const parser = createSseParser(event => events.push(event))
  const bytes = new TextEncoder().encode(': heartbeat\r\nevent: delta\r\ndata: 零食\r\n\r\nevent: status\ndata: 第一行\ndata: 第二行\n\n')
  for (let index = 0; index < bytes.length; index += 2) parser.push(decoder.decode(bytes.slice(index, index + 2), { stream: true }))
  parser.push(decoder.decode()); parser.flush()
  assert.deepEqual(events, [{ event: 'delta', data: '零食' }, { event: 'status', data: '第一行\n第二行' }])
})
