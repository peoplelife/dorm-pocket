import test from 'node:test'
import assert from 'node:assert/strict'
import { invitationCodeFromText } from '../src/utils/invitation.ts'

test('accepts a real invitation URL or raw code and rejects other scan content', () => {
  const code = '0123456789abcdef0123456789abcdef'
  assert.equal(invitationCodeFromText(code), code)
  assert.equal(invitationCodeFromText('https://shop.example/#/pages/group/index?invitationCode=' + code), code)
  assert.equal(invitationCodeFromText('https://shop.example/?invitationCode=%broken'), null)
  assert.equal(invitationCodeFromText('https://other.example'), null)
  assert.equal(invitationCodeFromText('QKD-302-88'), null)
})
