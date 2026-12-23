import { defineDict, defineEnum } from '@prism/core'
import { z } from 'zod'

const contactType = defineEnum({
  title: 'Contact type',
  items: {
    email: { value: 'Email', title: 'Email' },
    phone: { value: 'Mobile', title: 'Phone' },
  },
})

export const account = defineDict({
  name: 'account',
  title: 'Account',
  fields: {
    // 按无数据登记，客户端不读取；实际返回联调时核对
    failureData: z.null().meta({ title: 'Failure data' }),
    userId: z.int().meta({ title: 'User ID' }),
    // false 视为会话无效
    isLogin: z.boolean().meta({ title: 'Is signed in' }),
    // 会话 token；是否与 Set-Cookie 里的 USER_TOKEN 总是相同，联调时核对
    token: z.string().meta({ title: 'Token' }),
    nickname: z.string().meta({ title: 'Nickname' }),
    avatar: z.string().meta({ title: 'Avatar URL' }),
    coverUrl: z.string().meta({ title: 'Cover URL' }),
    introduction: z.string().meta({ title: 'Introduction' }),
    // 不带区号；空字符串表示未绑定
    mobile: z.string().meta({ title: 'Mobile' }),
    // 手机号的区号
    nation: z.string().meta({ title: 'Dial code' }),
    // 空字符串表示未绑定
    email: z.string().meta({ title: 'Email' }),
    canUpdateNickName: z.boolean().meta({ title: 'Can update nickname' }),
    // 后续请求 serviceArea 请求头的值
    serviceArea: z.string().meta({ title: 'Service area' }),
    generatedNickname: z.string().meta({ title: 'Generated nickname' }),
    // 文件名 avatarImg-<毫秒时间戳>.<扩展名>
    avatarFile: z.file().meta({ title: 'Avatar file' }),
    uploadedUrl: z.string().meta({ title: 'Uploaded URL' }),
    // followme 在此字段发送加密后的旧密码，与字段名相反，待后端确认（Q-OLD-PASSWORD-FIELD）
    newPassword: z.string().meta({ title: 'NewPassword' }),
    // followme 在此字段发送加密后的新密码，与字段名相反，待后端确认（Q-OLD-PASSWORD-FIELD）
    oldPassword: z.string().meta({ title: 'OldPassword' }),
    // 新邮箱，或不带区号的新手机号
    contact: z.string().meta({ title: 'Contact' }),
    contactType: contactType.meta({ title: 'Contact type' }),
    // 邮箱传 "0"
    contactNation: z.string().meta({ title: 'Contact dial code' }),
    // 校验新联系方式的验证码后得到
    ticket: z.string().meta({ title: 'Verification ticket' }),
    // true 表示成功
    flag: z.boolean().meta({ title: 'Flag' }),
  },
  entities: ({ fields }) => ({
    // 只列客户端用到的字段
    SignInState: z
      .object({
        id: fields.userId,
        isLogin: fields.isLogin,
        token: fields.token.nullish(),
        nickname: fields.nickname.nullish(),
        avatar: fields.avatar.nullish(),
        coverUrl: fields.coverUrl.nullish(),
        introduction: fields.introduction.nullish(),
        mobile: fields.mobile.nullish(),
        nation: fields.nation.nullish(),
        email: fields.email.nullish(),
        canUpdateNickName: fields.canUpdateNickName.optional(),
        userServiceArea: fields.serviceArea.nullish(),
      })
      .meta({ title: 'Sign-in state' }),
    // 不改头像时 avatarUrl 传当前地址，不能传空；introduction 与 coverUrl 传空字符串
    UpdateProfileInput: z
      .object({
        avatarUrl: fields.avatar,
        nickName: fields.nickname,
        introduction: fields.introduction,
        coverUrl: fields.coverUrl,
      })
      .meta({ title: 'Update profile input' }),
    UploadAvatarInput: z.object({ file: fields.avatarFile }).meta({ title: 'Upload avatar input' }),
    UploadAvatarResult: z
      .object({ url: fields.uploadedUrl })
      .meta({ title: 'Upload avatar result' }),
    // 字段名首字母大写
    ChangePasswordInput: z
      .object({ NewPassword: fields.newPassword, OldPassword: fields.oldPassword })
      .meta({ title: 'Change password input' }),
    BindContactInput: z
      .object({
        account: fields.contact,
        type: fields.contactType,
        nation: fields.contactNation,
        ticket: fields.ticket,
      })
      .meta({ title: 'Bind contact input' }),
    FlagResult: z.object({ flag: fields.flag }).meta({ title: 'Flag result' }),
  }),
  codes: ({ fields }) => ({
    PHONE_EXISTS: {
      value: 2_010_031,
      message: 'Phone number already exists.',
      data: fields.failureData,
    },
  }),
})
