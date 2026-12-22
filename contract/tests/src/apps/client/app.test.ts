import { expect, test } from 'bun:test'
import { createApiHttp } from '@prism/core/runtime'
import { dicts } from '#client/dicts'
import { prism } from '../../../../src/apps/client/app'

test('the region tool returns the dial code from the backend envelope', async () => {
  const http = createApiHttp(prism, {
    baseURL: 'http://localhost',
    fetch: async () =>
      Response.json({ code: 0, message: '', data: { country: 'Singapore', nation: '65' } }),
  })
  const runtime = prism.runtime({ http })
  expect(await runtime.tools.call({ name: 'auth.regionInfo', input: {} })).toMatchObject({
    ok: true,
    data: { country: 'Singapore', nation: '65' },
  })
})

test('a sign-in state without bound contacts is accepted', () => {
  const state = { id: 1, isLogin: true, token: 'test-token', mobile: '', email: null }
  expect(dicts.account.entities.SignInState.safeParse(state).success).toBe(true)
})

test('a verification code must be exactly four digits', () => {
  const input = { email: 'a@example.com', mobile: '', nation: 0 }
  const { VerifyCodeInput } = dicts.auth.entities
  expect(VerifyCodeInput.safeParse({ ...input, code: '1234' }).success).toBe(true)
  expect(VerifyCodeInput.safeParse({ ...input, code: '123' }).success).toBe(false)
})
