@file:OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)

package com.hlc.kmpapp.contract

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

/** 密码已经由现有客户端加密；此协议层不实现或改变加密过程。platform 的 iOS/Web 值见 Q-CLIENT-ID-VALUES。 */
@Serializable
@WireType("密码已经由现有客户端加密；此协议层不实现或改变加密过程。platform 的 iOS/Web 值见 Q-CLIENT-ID-VALUES。")
internal class PasswordLoginInput(
    @WireField(displayName = "Account", description = "邮箱，或不带区号的手机号") val account: String,
    @WireField(displayName = "Encrypted password", description = "DES/CBC/PKCS5Padding 加密后做 Base64；密钥和 IV 构建时注入，不写进仓库") val password: String,
    @WireField(displayName = "Client platform", description = "Android 为 android；iOS 与 Web 的值待后端确认（Q-CLIENT-ID-VALUES）") val platform: String,
    @WireField(displayName = "Dial code", description = "数字区号，如 65；邮箱场景传 0") val nation: Long,
    @WireField(displayName = "Remember", description = "客户端固定 true", required = true) val remember: Boolean = true,
)

/** 验证码用途对应请求 a 字段，与原契约 wire value 相同。 */
@Serializable
internal enum class VerifyPurpose {
    @WireType("Register") @SerialName("register") Register,
    @WireType("Reset password") @SerialName("reset") ResetPassword,
    @WireType("Verify identity") @SerialName("verify") VerifyIdentity,
    @WireType("Bind contact") @SerialName("tobind") BindContact,
    @WireType("Change contact") @SerialName("update") ChangeContact,
}

@Serializable
internal enum class CodeChannel { @WireType("Text message or email") @SerialName("text") Text, @WireType("Voice call") @SerialName("voice") Voice }

@Serializable
internal enum class CodeSource {
    @WireType("Android app") @SerialName("androidapp") Android,
    @WireType("iOS app") @SerialName("iosapp") Ios,
    @WireType("Main site") @SerialName("main") Web;

    companion object {
        fun fromWire(value: String): CodeSource = kotlinx.serialization.json.Json.decodeFromJsonElement(
            serializer(), kotlinx.serialization.json.JsonPrimitive(value),
        )
    }
}

@Serializable
internal enum class ThirdPlatform { @WireType("Google") @SerialName("google") Google }

@Serializable
internal enum class PasswordAccountType { @WireType("Email") @SerialName("email") Email, @WireType("Mobile") @SerialName("mobile") Mobile }

@Serializable
internal enum class ContactType { @WireType("Email") @SerialName("Email") Email, @WireType("Phone") @SerialName("Mobile") Phone }

@Serializable
internal class GoogleLoginInput(@WireField(displayName = "Google token", description = "Google 授权返回的 ID token") val token: String, @WireField(displayName = "Nickname") val nickName: String, @WireField(displayName = "Third-party platform", required = true) val platform: ThirdPlatform = ThirdPlatform.Google)

/** 邮箱、手机（连同区号）、昵称三选一。可选字段不发送 null；不额外添加原契约没有的跨字段校验。 */
@Serializable
@WireType("邮箱、手机（连同区号）、昵称三选一。可选字段不发送 null；不额外添加原契约没有的跨字段校验。")
internal class ExistInput(
    @WireField(displayName = "Email", description = "不适用时传空字符串", nulls = WireNulls.Forbidden) @EncodeDefault(EncodeDefault.Mode.NEVER) val email: String? = null,
    @WireField(displayName = "Mobile", description = "不带区号；不适用时传空字符串", nulls = WireNulls.Forbidden) @EncodeDefault(EncodeDefault.Mode.NEVER) val mobile: String? = null,
    @WireField(displayName = "Dial code text", description = "字符串区号，如 \"65\"", nulls = WireNulls.Forbidden) @EncodeDefault(EncodeDefault.Mode.NEVER) val nation: String? = null,
    @WireField(displayName = "Nickname", nulls = WireNulls.Forbidden) @EncodeDefault(EncodeDefault.Mode.NEVER) val nickname: String? = null,
)

/** 检查是否存在时 true 表示已存在，其余接口 true 表示成功。客户端兼容缺字段并视为 false。 */
@Serializable
@WireType("检查是否存在时 true 表示已存在，其余接口 true 表示成功。客户端兼容缺字段并视为 false。")
internal class FlagResult(@WireField(displayName = "Flag", description = "true 表示成功", required = true) val flag: Boolean = false)

@Serializable
internal class CodeQuery(@WireField(displayName = "Code target", description = "收码的邮箱或不带区号手机号；收码的邮箱或手机号（不带区号）") val m: String)

/** 单字母字段名来自现有服务端，不能改名；这些说明替代原 dict/auth.ts。 */
@Serializable
@WireType("单字母字段名来自现有服务端，不能改名；这些说明替代原 dict/auth.ts。")
internal class SendCodeInput(
    @WireField(displayName = "Request cipher", description = "「收码目标::fmfecode::x-app-info 请求头的值::fmfecode::u 的值」加密后做 Base64，与 v 配合解密") val z: String,
    @WireField(displayName = "Dial code text", description = "字符串区号，例如 65；邮箱传空字符串；字符串区号，如 \"65\"") val x: String,
    @WireField(displayName = "Device ID", description = "设备标识，与 x-app-info 第三段一致") val w: String,
    @WireField(displayName = "Timestamp", description = "13 位毫秒时间戳", pattern = "[0-9]{13}") val u: String,
    @WireField(displayName = "Code action") val a: VerifyPurpose,
    @WireField(displayName = "Code request source") val s: CodeSource,
    @WireField(displayName = "Cipher IV", description = "每次请求随机生成，加密使用前 8 个字符", minLength = 8) val v: String,
    @WireField(displayName = "Code channel", description = "本应用发送 text，协议也保留 voice；本应用固定 text", required = true) val t: CodeChannel = CodeChannel.Text,
)

@Serializable
internal class SendCodeResult(
    @WireField(displayName = "Code sent", description = "false 视为发送失败", required = true) val isOk: Boolean = false,
    @WireField(displayName = "Target exists", description = "客户端目前不使用", nulls = WireNulls.Forbidden) val isExist: Boolean? = null,
    @WireField(displayName = "Voice available", description = "客户端目前不使用", nulls = WireNulls.Forbidden) val isShowVoice: Boolean? = null,
)

@Serializable
internal class VerifyCodeInput(
    @WireField(displayName = "Email", description = "不适用时传空字符串") val email: String,
    @WireField(displayName = "Mobile", description = "不带区号，不适用时传空字符串；不带区号；不适用时传空字符串") val mobile: String,
    @WireField(displayName = "Dial code", description = "数字区号；邮箱传 0；数字区号，如 65；邮箱场景传 0") val nation: Long,
    @WireField(displayName = "Verification code", pattern = "[0-9]{4}") val code: String,
)

@Serializable
internal class ResetPasswordInput(
    @WireField(displayName = "Account", description = "邮箱，或不带区号的手机号") val account: String,
    @WireField(displayName = "Encrypted password", description = "加密后 Base64 的新密码；DES/CBC/PKCS5Padding 加密后做 Base64；密钥构建时注入，不写进仓库") val password: String,
    @WireField(displayName = "Password account type") val type: PasswordAccountType,
    @WireField(displayName = "Verification ticket", description = "校验验证码成功后得到的一次性凭证") val ticket: String,
    @WireField(displayName = "Dial code", description = "数字区号，如 65；邮箱场景传 0") val nation: Long,
)

/** country/nation 在协议中必需；客户端兼容旧服务端的缺字段，不凭空清除现有状态。 */
@Serializable
@WireType("country/nation 在协议中必需；客户端兼容旧服务端的缺字段，不凭空清除现有状态。")
internal class RegionInfo(
    @WireField(displayName = "Country", required = true, nulls = WireNulls.Forbidden) val country: String? = null,
    @WireField(displayName = "Dial code text", description = "字符串区号，如 \"65\"", required = true, nulls = WireNulls.Forbidden) val nation: String? = null,
    @WireField(displayName = "Area code", nulls = WireNulls.Forbidden) val areaCode: String? = null,
)

/** flag 为 true 时才有 ticket。客户端兼容旧接口 null；严格协议不接受显式 null。 */
@Serializable
@WireType("flag 为 true 时才有 ticket。客户端兼容旧接口 null；严格协议不接受显式 null。")
internal class VerifyCodeResult(
    @WireField(displayName = "Flag", required = true) val flag: Boolean = false,
    @WireField(displayName = "Verification ticket", description = "校验验证码成功后得到的一次性凭证", nulls = WireNulls.Forbidden) val ticket: String? = null,
)

@Serializable
internal class EmailRegisterInput(
    @WireField(displayName = "Email", description = "不适用时传空字符串") val email: String,
    @WireField(displayName = "Encrypted password", description = "加密后 Base64 的密码；DES/CBC/PKCS5Padding 加密后做 Base64；密钥构建时注入，不写进仓库") val password: String,
    @WireField(displayName = "Verification ticket", description = "校验验证码成功后得到的一次性凭证") val ticket: String,
    @WireField(displayName = "Client platform", description = "iOS 与 Web 值待后端确认 Q-CLIENT-ID-VALUES；Android 为 android；iOS 与 Web 的值待后端确认（Q-CLIENT-ID-VALUES）") val platform: String,
    @WireField(displayName = "Register source", description = "Android 为 3，iOS/Web 待后端确认 Q-CLIENT-ID-VALUES；Android 为 3；iOS 与 Web 的值待后端确认（Q-CLIENT-ID-VALUES）") val source: String,
    @WireField(displayName = "Nickname", description = "传空字符串，用户名由服务端生成", required = true) val nickName: String = "",
)

@Serializable
internal class LoginResult(val user: LoginUser)

@Serializable
internal class GoogleLoginResult(
    val user: LoginUser,
    @WireField(displayName = "Has next step", description = "客户端目前不使用", nulls = WireNulls.Forbidden) val isNext: Boolean? = null,
    @WireField(displayName = "Signature", description = "客户端目前不使用", nulls = WireNulls.Forbidden) val signature: String? = null,
)

@Serializable
internal class LoginUser(@WireField(displayName = "User ID") val id: Long, @WireField(displayName = "Token", nulls = WireNulls.Forbidden) val token: String? = null)

/** 只列已登记字段，服务端额外字段仍可忽略。严格协议 id 必需；客户端兼容缺 id 后由会话层拒绝建立资料。 */
@Serializable
@WireType("只列已登记字段，服务端额外字段仍可忽略。严格协议 id 必需；客户端兼容缺 id 后由会话层拒绝建立资料。")
internal class SignInState(
    @WireField(displayName = "Is signed in", description = "false 视为会话无效") val isLogin: Boolean,
    @WireField(displayName = "User ID", required = true, nulls = WireNulls.Forbidden) val id: Long? = null,
    @WireField(displayName = "Token", description = "会话 token；是否与 Set-Cookie 里的 USER_TOKEN 总是相同，联调时核对") val token: String? = null,
    @WireField(displayName = "Nickname") val nickname: String? = null,
    @WireField(displayName = "Avatar URL") val avatar: String? = null,
    @WireField(displayName = "Cover URL") val coverUrl: String? = null,
    @WireField(displayName = "Introduction") val introduction: String? = null,
    @WireField(displayName = "Mobile", description = "不带区号；空字符串表示未绑定") val mobile: String? = null,
    @WireField(displayName = "Dial code", description = "手机号字符串区号；客户端兼容收到数字；手机号的区号") val nation: String? = null,
    @WireField(displayName = "Email", description = "空字符串表示未绑定") val email: String? = null,
    @WireField(displayName = "Can update nickname", nulls = WireNulls.Forbidden) val canUpdateNickName: Boolean? = null,
    @WireField(displayName = "Service area", description = "后续请求 serviceArea 请求头的值") val userServiceArea: String? = null,
)

/** 服务端字段首字母大写且含义反转，待后端确认 Q-OLD-PASSWORD-FIELD。 */
@Suppress("ConstructorParameterNaming")
@Serializable
@WireType("服务端字段首字母大写且含义反转，待后端确认 Q-OLD-PASSWORD-FIELD。")
internal class ChangePasswordInput(
    @WireField(displayName = "NewPassword", description = "followme 在此字段发送加密后的旧密码，与字段名相反，待后端确认（Q-OLD-PASSWORD-FIELD）") val NewPassword: String,
    @WireField(displayName = "OldPassword", description = "followme 在此字段发送加密后的新密码，与字段名相反，待后端确认（Q-OLD-PASSWORD-FIELD）") val OldPassword: String,
)

@Serializable
internal class BindContactInput(
    @WireField(displayName = "Contact", description = "新邮箱，或不带区号的新手机号") val account: String,
    @WireField(displayName = "Contact type") val type: ContactType,
    @WireField(displayName = "Contact dial code", description = "字符串区号，邮箱传 0；邮箱传 \"0\"") val nation: String,
    @WireField(displayName = "Verification ticket", description = "校验新联系方式的验证码后得到的一次性凭证") val ticket: String,
)

/** 后端返回的字段首字母大写；客户端与 followme 一样，也接受小写。 */
@Serializable
@WireType("后端返回的字段首字母大写；客户端与 followme 一样，也接受小写。")
internal class UploadAvatarResult(
    @WireField(displayName = "Uploaded URL", required = true) @SerialName("Url") @JsonNames("url") val url: String = "",
)

/** 不改头像时 avatarUrl 传当前地址，不能传空；introduction 与 coverUrl 传空字符串。 */
@Serializable
@WireType("不改头像时 avatarUrl 传当前地址，不能传空；introduction 与 coverUrl 传空字符串。")
internal class UpdateProfileInput(
    @WireField(displayName = "Avatar URL") val avatarUrl: String,
    @WireField(displayName = "Nickname") val nickName: String,
    @WireField(displayName = "Introduction", required = true) val introduction: String = "",
    @WireField(displayName = "Cover URL", required = true) val coverUrl: String = "",
)
