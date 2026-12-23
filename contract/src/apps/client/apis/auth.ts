import { defineApi } from '@prism/core'
import { z } from 'zod'
import { dicts } from '#client/dicts'

const { codes, entities } = dicts.auth

export const auth = defineApi({
  name: 'auth',
  title: 'Auth API',
  // REQ-APP-AUTH-LOGIN-EMAIL、REQ-APP-AUTH-LOGIN-PHONE
  loginByPassword: {
    method: 'POST',
    path: '/api/next/c/user/auth/loginByPassword',
    title: 'Sign in with password',
    codes: [codes.CREDENTIALS_INCORRECT, codes.ACCOUNT_DISABLED, codes.NEED_CAPTCHA_TICKET],
    body: entities.PasswordLoginInput,
    data: entities.LoginResult,
  },
  // REQ-APP-AUTH-LOGIN-GOOGLE
  loginByGoogle: {
    method: 'POST',
    path: '/api/next/c/user/third/appThirdLogin',
    title: 'Sign in with Google',
    codes: [codes.ACCOUNT_DISABLED, codes.NEED_CAPTCHA_TICKET],
    body: entities.GoogleLoginInput,
    data: entities.GoogleLoginResult,
  },
  // REQ-APP-AUTH-REGISTER-EMAIL、REQ-APP-ACCOUNT-BIND-CONTACT
  exists: {
    method: 'POST',
    path: '/api/next/c/user/v2/user/exist',
    title: 'Check whether a contact or nickname exists',
    codes: [codes.NEED_CAPTCHA_TICKET],
    body: entities.ExistInput,
    data: entities.FlagResult,
  },
  // REQ-APP-AUTH-VERIFY-CODE
  sendCode: {
    method: 'POST',
    path: '/api/next/c/auth/action/code',
    title: 'Send verification code',
    codes: [
      codes.TOO_FREQUENT,
      codes.CODE_DAILY_LIMIT,
      codes.CODE_IP_LIMIT,
      codes.NEED_CAPTCHA_TICKET,
    ],
    query: entities.CodeQuery,
    body: entities.SendCodeInput,
    data: entities.SendCodeResult,
  },
  // REQ-APP-AUTH-VERIFY-CODE
  verifyCode: {
    method: 'POST',
    path: '/api/next/c/auth/action/code/verify',
    title: 'Verify code',
    codes: [
      codes.SMS_CODE_INCORRECT,
      codes.SMS_CODE_EXPIRED,
      codes.EMAIL_CODE_INCORRECT,
      codes.EMAIL_CODE_EXPIRED,
      codes.NEED_CAPTCHA_TICKET,
    ],
    query: entities.CodeQuery,
    body: entities.VerifyCodeInput,
    data: entities.VerifyCodeResult,
  },
  // REQ-APP-AUTH-SET-PASSWORD（注册）
  registerByEmail: {
    method: 'POST',
    path: '/api/next/c/user/v2/auth/register/email',
    title: 'Register with email',
    codes: [codes.EMAIL_EXISTS, codes.NEED_CAPTCHA_TICKET],
    body: entities.EmailRegisterInput,
    // 客户端不读取，注册后以登录状态接口为准
    data: z.null().meta({ title: 'Register result' }),
  },
  // REQ-APP-AUTH-SET-PASSWORD（找回密码）
  resetPassword: {
    method: 'POST',
    path: '/api/next/c/user/user/passwordNew',
    title: 'Reset password',
    codes: [codes.NEED_CAPTCHA_TICKET],
    body: entities.ResetPasswordInput,
    data: entities.FlagResult,
  },
  // REQ-APP-AUTH-LOGIN-PHONE
  regionInfo: {
    method: 'GET',
    path: '/api/next/c/aggregate/region/getRegionInfo',
    title: 'Get region by IP',
    codes: [],
    data: entities.RegionInfo,
  },
})
