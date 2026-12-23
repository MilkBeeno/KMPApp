import { defineDict, defineEnum } from '@prism/core'
import { z } from 'zod'

const codeChannel = defineEnum({
  title: 'Code channel',
  items: {
    text: { value: 'text', title: 'Text message or email' },
    voice: { value: 'voice', title: 'Voice call' },
  },
})

// PRD 的 VerifyPurpose：Register / ResetPassword / VerifyIdentity / BindContact / ChangeContact
const codeAction = defineEnum({
  title: 'Code action',
  items: {
    register: { value: 'register', title: 'Register' },
    resetPassword: { value: 'reset', title: 'Reset password' },
    verifyIdentity: { value: 'verify', title: 'Verify identity' },
    bindContact: { value: 'tobind', title: 'Bind contact' },
    changeContact: { value: 'update', title: 'Change contact' },
  },
})

const codeSource = defineEnum({
  title: 'Code request source',
  items: {
    android: { value: 'androidapp', title: 'Android app' },
    ios: { value: 'iosapp', title: 'iOS app' },
    web: { value: 'main', title: 'Main site' },
  },
})

const thirdPlatform = defineEnum({
  title: 'Third-party platform',
  items: { google: { value: 'google', title: 'Google' } },
})

const passwordAccountType = defineEnum({
  title: 'Password account type',
  items: {
    email: { value: 'email', title: 'Email' },
    mobile: { value: 'mobile', title: 'Mobile' },
  },
})

export const auth = defineDict({
  name: 'auth',
  title: 'Auth',
  fields: {
    // 按无数据登记，客户端不读取；实际返回联调时核对
    failureData: z.null().meta({ title: 'Failure data' }),
    // 邮箱，或不带区号的手机号
    account: z.string().meta({ title: 'Account' }),
    // 不适用时传空字符串
    email: z.string().meta({ title: 'Email' }),
    // 不带区号；不适用时传空字符串
    mobile: z.string().meta({ title: 'Mobile' }),
    // 数字区号，如 65；邮箱场景传 0
    nation: z.int().meta({ title: 'Dial code' }),
    // 字符串区号，如 "65"
    nationText: z.string().meta({ title: 'Dial code text' }),
    // DES/CBC/PKCS5Padding 加密后做 Base64；密钥构建时注入，不写进仓库
    encryptedPassword: z.string().meta({ title: 'Encrypted password' }),
    // 固定 true
    remember: z.boolean().meta({ title: 'Remember' }),
    // Android 为 android；iOS 与 Web 的值待后端确认（Q-CLIENT-ID-VALUES）
    clientPlatform: z.string().meta({ title: 'Client platform' }),
    // Android 为 3；iOS 与 Web 的值待后端确认（Q-CLIENT-ID-VALUES）
    registerSource: z.string().meta({ title: 'Register source' }),
    // Google 授权返回的 ID token
    googleToken: z.string().meta({ title: 'Google token' }),
    thirdPlatform: thirdPlatform.meta({ title: 'Third-party platform' }),
    nickName: z.string().meta({ title: 'Nickname' }),
    // 校验验证码成功后得到的一次性凭证
    ticket: z.string().meta({ title: 'Verification ticket' }),
    flag: z.boolean().meta({ title: 'Flag' }),
    token: z.string().meta({ title: 'Token' }),
    userId: z.int().meta({ title: 'User ID' }),
    // 客户端目前不使用
    isNext: z.boolean().meta({ title: 'Has next step' }),
    // 客户端目前不使用
    signature: z.string().meta({ title: 'Signature' }),
    // 收码的邮箱或手机号（不带区号）
    target: z.string().meta({ title: 'Code target' }),
    // 「收码目标::fmfecode::x-app-info 请求头的值::fmfecode::u 的值」加密后做 Base64，与 v 配合解密
    cipher: z.string().meta({ title: 'Request cipher' }),
    // 与 x-app-info 第三段一致
    deviceId: z.string().meta({ title: 'Device ID' }),
    // 13 位毫秒时间戳
    timestamp: z
      .string()
      .regex(/^\d{13}$/)
      .meta({ title: 'Timestamp' }),
    // 本应用固定 text
    codeChannel: codeChannel.meta({ title: 'Code channel' }),
    codeAction: codeAction.meta({ title: 'Code action' }),
    codeSource: codeSource.meta({ title: 'Code request source' }),
    // 每次随机生成，加密使用前 8 个字符
    iv: z.string().min(8).meta({ title: 'Cipher IV' }),
    // false 视为发送失败
    codeSent: z.boolean().meta({ title: 'Code sent' }),
    // 客户端目前不使用
    targetExists: z.boolean().meta({ title: 'Target exists' }),
    // 客户端目前不使用
    voiceAvailable: z.boolean().meta({ title: 'Voice available' }),
    code: z
      .string()
      .regex(/^\d{4}$/)
      .meta({ title: 'Verification code' }),
    passwordAccountType: passwordAccountType.meta({ title: 'Password account type' }),
    country: z.string().meta({ title: 'Country' }),
    areaCode: z.string().meta({ title: 'Area code' }),
  },
  entities: ({ fields }) => {
    // 只列客户端用到的字段；完整资料以登录状态接口为准
    const LoginUser = z
      .object({ id: fields.userId, token: fields.token.optional() })
      .meta({ title: 'Login user' })
    return {
      PasswordLoginInput: z
        .object({
          account: fields.account,
          password: fields.encryptedPassword,
          remember: fields.remember,
          platform: fields.clientPlatform,
          nation: fields.nation,
        })
        .meta({ title: 'Password login input' }),
      LoginUser,
      LoginResult: z.object({ user: LoginUser }).meta({ title: 'Login result' }),
      GoogleLoginInput: z
        .object({
          token: fields.googleToken,
          nickName: fields.nickName,
          platform: fields.thirdPlatform,
        })
        .meta({ title: 'Google login input' }),
      GoogleLoginResult: z
        .object({
          user: LoginUser,
          isNext: fields.isNext.optional(),
          signature: fields.signature.optional(),
        })
        .meta({ title: 'Google login result' }),
      // 邮箱、手机（连同区号）、昵称三选一
      ExistInput: z
        .object({
          email: fields.email.optional(),
          mobile: fields.mobile.optional(),
          nation: fields.nationText.optional(),
          nickname: fields.nickName.optional(),
        })
        .meta({ title: 'Exist input' }),
      // 检查是否存在时 true 表示已存在；其余接口 true 表示成功
      FlagResult: z.object({ flag: fields.flag }).meta({ title: 'Flag result' }),
      CodeQuery: z.object({ m: fields.target }).meta({ title: 'Code query' }),
      SendCodeInput: z
        .object({
          z: fields.cipher,
          x: fields.nationText,
          w: fields.deviceId,
          u: fields.timestamp,
          t: fields.codeChannel,
          a: fields.codeAction,
          s: fields.codeSource,
          v: fields.iv,
        })
        .meta({ title: 'Send code input' }),
      SendCodeResult: z
        .object({
          isOk: fields.codeSent,
          isExist: fields.targetExists.optional(),
          isShowVoice: fields.voiceAvailable.optional(),
        })
        .meta({ title: 'Send code result' }),
      VerifyCodeInput: z
        .object({
          email: fields.email,
          mobile: fields.mobile,
          nation: fields.nation,
          code: fields.code,
        })
        .meta({ title: 'Verify code input' }),
      // flag 为 true 时才有 ticket
      VerifyCodeResult: z
        .object({ flag: fields.flag, ticket: fields.ticket.optional() })
        .meta({ title: 'Verify code result' }),
      EmailRegisterInput: z
        .object({
          email: fields.email,
          password: fields.encryptedPassword,
          // 传空字符串，用户名由服务端生成
          nickName: fields.nickName,
          ticket: fields.ticket,
          platform: fields.clientPlatform,
          source: fields.registerSource,
        })
        .meta({ title: 'Email register input' }),
      ResetPasswordInput: z
        .object({
          account: fields.account,
          password: fields.encryptedPassword,
          type: fields.passwordAccountType,
          ticket: fields.ticket,
          nation: fields.nation,
        })
        .meta({ title: 'Reset password input' }),
      RegionInfo: z
        .object({
          country: fields.country,
          nation: fields.nationText,
          areaCode: fields.areaCode.optional(),
        })
        .meta({ title: 'Region info' }),
    }
  },
  // 用户看到的原因以响应里的 message 为准；这里登记客户端需要识别或测试需要覆盖的码。
  codes: ({ fields }) => ({
    NEED_CAPTCHA_TICKET: {
      value: 2_000_024,
      message: 'Captcha ticket required.',
      data: fields.failureData,
    },
    SMS_CODE_INCORRECT: {
      value: 2_010_009,
      message: 'Incorrect text message code.',
      data: fields.failureData,
    },
    SMS_CODE_EXPIRED: {
      value: 2_010_010,
      message: 'Text message code expired.',
      data: fields.failureData,
    },
    TOO_FREQUENT: {
      value: 2_010_011,
      message: 'Too frequent, try again in one minute.',
      data: fields.failureData,
    },
    TOKEN_INVALID: { value: 2_010_013, message: 'Token is invalid.', data: fields.failureData },
    EMAIL_CODE_INCORRECT: {
      value: 2_010_021,
      message: 'Incorrect email code.',
      data: fields.failureData,
    },
    EMAIL_CODE_EXPIRED: {
      value: 2_010_022,
      message: 'Email code expired.',
      data: fields.failureData,
    },
    CODE_DAILY_LIMIT: {
      value: 2_010_025,
      message: 'Daily code limit reached.',
      data: fields.failureData,
    },
    CODE_IP_LIMIT: {
      value: 2_010_026,
      message: 'Code limit for this IP reached.',
      data: fields.failureData,
    },
    CREDENTIALS_INCORRECT: {
      value: 2_010_028,
      message: 'Incorrect account or password.',
      data: fields.failureData,
    },
    ACCOUNT_DISABLED: {
      value: 2_010_029,
      message: 'Account is disabled.',
      data: fields.failureData,
    },
    EMAIL_EXISTS: { value: 23_003, message: 'Email already exists.', data: fields.failureData },
  }),
})
