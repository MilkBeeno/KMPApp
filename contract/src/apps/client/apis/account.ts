import { defineApi } from '@prism/core'
import { z } from 'zod'
import { dicts } from '#client/dicts'

const { codes, entities, fields } = dicts.account
const authCodes = dicts.auth.codes

export const account = defineApi({
  name: 'account',
  title: 'Account API',
  // REQ-APP-AUTH-SESSION
  signInState: {
    method: 'GET',
    path: '/api/next/c/user/auth/signinStatusV1',
    title: 'Get sign-in state',
    codes: [authCodes.TOKEN_INVALID],
    data: entities.SignInState,
  },
  // REQ-APP-AUTH-PROFILE-SETUP
  generateNickname: {
    method: 'GET',
    path: '/api/next/c/user/v2/user/create/nickname',
    title: 'Generate nickname',
    codes: [authCodes.TOKEN_INVALID],
    data: fields.generatedNickname,
  },
  // REQ-APP-AUTH-PROFILE-SETUP
  updateProfile: {
    method: 'POST',
    path: '/api/next/c/user/user/updateUserAfterRegister',
    title: 'Update profile after registration',
    codes: [authCodes.TOKEN_INVALID],
    body: entities.UpdateProfileInput,
    // 客户端不读取
    data: z.null().meta({ title: 'Update result' }),
  },
  // REQ-APP-AUTH-PROFILE-SETUP
  uploadAvatar: {
    method: 'POST',
    path: '/api/next/c/filegateway/uploadAvatar',
    title: 'Upload avatar',
    codes: [authCodes.TOKEN_INVALID],
    body: entities.UploadAvatarInput,
    data: entities.UploadAvatarResult,
  },
  // REQ-APP-ACCOUNT-CHANGE-PASSWORD
  changePassword: {
    method: 'POST',
    path: '/api/next/c/user/user/passwordUpdateByOld',
    title: 'Change password',
    codes: [authCodes.TOKEN_INVALID, authCodes.NEED_CAPTCHA_TICKET],
    body: entities.ChangePasswordInput,
    data: entities.FlagResult,
  },
  // REQ-APP-ACCOUNT-BIND-CONTACT
  bindContact: {
    method: 'POST',
    path: '/api/next/c/user/v2/auth/concat/bind',
    title: 'Bind or change contact',
    codes: [
      codes.PHONE_EXISTS,
      authCodes.EMAIL_EXISTS,
      authCodes.TOKEN_INVALID,
      authCodes.NEED_CAPTCHA_TICKET,
    ],
    body: entities.BindContactInput,
    data: entities.FlagResult,
  },
  // REQ-APP-ACCOUNT-LOGOUT
  logout: {
    method: 'POST',
    path: '/api/next/c/user/auth/logout',
    title: 'Sign out',
    codes: [authCodes.TOKEN_INVALID],
    // 客户端不读取
    data: z.null().meta({ title: 'Sign-out result' }),
  },
})
