package com.hlc.kmpapp.contract

import io.ktor.http.HttpMethod
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull

/** 同一份定义供客户端请求、契约测试和文档生成使用。 */
internal class ContractEndpoint<B, R>(
    val name: String,
    val summary: String,
    val method: HttpMethod,
    val path: String,
    val body: KSerializer<B>?,
    val data: KSerializer<R>,
    val codes: List<BusinessCode>,
    val requirements: List<String>,
    val query: KSerializer<CodeQuery>? = null,
    val multipart: MultipartContract? = null,
    val requiresAuth: Boolean? = null,
    val toolTitle: String? = null,
    val readOnly: Boolean = method == HttpMethod.Get,
)

/** 二进制 multipart，不把文件伪装为 JSON 或 Kotlin 字节数组字段。 */
internal class MultipartContract(val field: String, val fileName: String, val description: String)

/** 统一响应外壳；错误 data 可以为 null 或任意服务端 JSON，失败声明按原契约记录为 null。 */
@Serializable
internal class WireEnvelope(val code: Int, val message: String? = null, val data: JsonElement? = null)

internal object AuthEndpoints {
    val loginByPassword: ContractEndpoint<PasswordLoginInput, LoginResult> = ContractEndpoint(
        name = "auth.loginByPassword", summary = "Sign in with password",
        method = HttpMethod.Post, path = "/api/next/c/user/auth/loginByPassword",
        body = PasswordLoginInput.serializer(), data = LoginResult.serializer(),
        codes = listOf(BusinessCode.CREDENTIALS_INCORRECT, BusinessCode.ACCOUNT_DISABLED, BusinessCode.NEED_CAPTCHA_TICKET),
        requirements = listOf("REQ-APP-AUTH-LOGIN-EMAIL", "REQ-APP-AUTH-LOGIN-PHONE"),
    )

    val loginByGoogle: ContractEndpoint<GoogleLoginInput, GoogleLoginResult> = ContractEndpoint(
        name = "auth.loginByGoogle", summary = "Sign in with Google",
        method = HttpMethod.Post, path = "/api/next/c/user/third/appThirdLogin",
        body = GoogleLoginInput.serializer(), data = GoogleLoginResult.serializer(),
        codes = listOf(BusinessCode.ACCOUNT_DISABLED, BusinessCode.NEED_CAPTCHA_TICKET),
        requirements = listOf("REQ-APP-AUTH-LOGIN-GOOGLE"),
    )

    val exists: ContractEndpoint<ExistInput, FlagResult> = ContractEndpoint(
        name = "auth.exists", summary = "Check whether a contact or nickname exists",
        method = HttpMethod.Post, path = "/api/next/c/user/v2/user/exist",
        body = ExistInput.serializer(), data = FlagResult.serializer(),
        codes = listOf(BusinessCode.NEED_CAPTCHA_TICKET),
        requirements = listOf("REQ-APP-AUTH-REGISTER-EMAIL", "REQ-APP-ACCOUNT-BIND-CONTACT"),
    )

    val sendCode: ContractEndpoint<SendCodeInput, SendCodeResult> = ContractEndpoint(
        name = "auth.sendCode", summary = "Send verification code",
        method = HttpMethod.Post, path = "/api/next/c/auth/action/code",
        body = SendCodeInput.serializer(), data = SendCodeResult.serializer(),
        codes = listOf(BusinessCode.TOO_FREQUENT, BusinessCode.CODE_DAILY_LIMIT, BusinessCode.CODE_IP_LIMIT, BusinessCode.NEED_CAPTCHA_TICKET),
        requirements = listOf("REQ-APP-AUTH-VERIFY-CODE"),
        query = CodeQuery.serializer(),
    )

    val verifyCode: ContractEndpoint<VerifyCodeInput, VerifyCodeResult> = ContractEndpoint(
        name = "auth.verifyCode", summary = "Verify code",
        method = HttpMethod.Post, path = "/api/next/c/auth/action/code/verify",
        body = VerifyCodeInput.serializer(), data = VerifyCodeResult.serializer(),
        codes = listOf(BusinessCode.SMS_CODE_INCORRECT, BusinessCode.SMS_CODE_EXPIRED, BusinessCode.EMAIL_CODE_INCORRECT, BusinessCode.EMAIL_CODE_EXPIRED, BusinessCode.NEED_CAPTCHA_TICKET),
        requirements = listOf("REQ-APP-AUTH-VERIFY-CODE"),
        query = CodeQuery.serializer(),
    )

    val registerByEmail: ContractEndpoint<EmailRegisterInput, JsonNull> = ContractEndpoint(
        name = "auth.registerByEmail", summary = "Register with email",
        method = HttpMethod.Post, path = "/api/next/c/user/v2/auth/register/email",
        body = EmailRegisterInput.serializer(), data = JsonNull.serializer(),
        codes = listOf(BusinessCode.EMAIL_EXISTS, BusinessCode.NEED_CAPTCHA_TICKET),
        requirements = listOf("REQ-APP-AUTH-SET-PASSWORD"),
    )

    val resetPassword: ContractEndpoint<ResetPasswordInput, FlagResult> = ContractEndpoint(
        name = "auth.resetPassword", summary = "Reset password",
        method = HttpMethod.Post, path = "/api/next/c/user/user/passwordNew",
        body = ResetPasswordInput.serializer(), data = FlagResult.serializer(),
        codes = listOf(BusinessCode.NEED_CAPTCHA_TICKET),
        requirements = listOf("REQ-APP-AUTH-SET-PASSWORD"),
    )

    val regionInfo: ContractEndpoint<Unit, RegionInfo> = ContractEndpoint(
        name = "auth.regionInfo", summary = "Get region by IP",
        requiresAuth = false, toolTitle = "Get default dial code",
        method = HttpMethod.Get, path = "/api/next/c/aggregate/region/getRegionInfo",
        body = null, data = RegionInfo.serializer(),
        codes = listOf(),
        requirements = listOf("REQ-APP-AUTH-LOGIN-PHONE"),
    )

}

internal object AccountEndpoints {
    val signInState: ContractEndpoint<Unit, SignInState> = ContractEndpoint(
        name = "account.signInState", summary = "Get sign-in state",
        method = HttpMethod.Get, path = "/api/next/c/user/auth/signinStatusV1",
        body = null, data = SignInState.serializer(),
        codes = listOf(BusinessCode.TOKEN_INVALID),
        requirements = listOf("REQ-APP-AUTH-SESSION"),
    )

    val generateNickname: ContractEndpoint<Unit, String> = ContractEndpoint(
        name = "account.generateNickname", summary = "Generate nickname",
        method = HttpMethod.Get, path = "/api/next/c/user/v2/user/create/nickname",
        body = null, data = String.serializer(),
        codes = listOf(BusinessCode.TOKEN_INVALID),
        requirements = listOf("REQ-APP-AUTH-PROFILE-SETUP"),
    )

    val updateProfile: ContractEndpoint<UpdateProfileInput, JsonNull> = ContractEndpoint(
        name = "account.updateProfile", summary = "Update profile after registration",
        method = HttpMethod.Post, path = "/api/next/c/user/user/updateUserAfterRegister",
        body = UpdateProfileInput.serializer(), data = JsonNull.serializer(),
        codes = listOf(BusinessCode.TOKEN_INVALID),
        requirements = listOf("REQ-APP-AUTH-PROFILE-SETUP"),
    )

    val uploadAvatar: ContractEndpoint<Unit, UploadAvatarResult> = ContractEndpoint(
        name = "account.uploadAvatar", summary = "Upload avatar",
        method = HttpMethod.Post, path = "/api/next/c/filegateway/uploadAvatar",
        body = null, data = UploadAvatarResult.serializer(),
        codes = listOf(BusinessCode.TOKEN_INVALID),
        requirements = listOf("REQ-APP-AUTH-PROFILE-SETUP"),
        multipart = MultipartContract("file", "avatarImg-<毫秒时间戳>.<扩展名>", "头像文件，客户端上传 JPEG"),
    )

    val changePassword: ContractEndpoint<ChangePasswordInput, FlagResult> = ContractEndpoint(
        name = "account.changePassword", summary = "Change password",
        method = HttpMethod.Post, path = "/api/next/c/user/user/passwordUpdateByOld",
        body = ChangePasswordInput.serializer(), data = FlagResult.serializer(),
        codes = listOf(BusinessCode.TOKEN_INVALID, BusinessCode.NEED_CAPTCHA_TICKET),
        requirements = listOf("REQ-APP-ACCOUNT-CHANGE-PASSWORD"),
    )

    val bindContact: ContractEndpoint<BindContactInput, FlagResult> = ContractEndpoint(
        name = "account.bindContact", summary = "Bind or change contact",
        method = HttpMethod.Post, path = "/api/next/c/user/v2/auth/concat/bind",
        body = BindContactInput.serializer(), data = FlagResult.serializer(),
        codes = listOf(BusinessCode.PHONE_EXISTS, BusinessCode.EMAIL_EXISTS, BusinessCode.TOKEN_INVALID, BusinessCode.NEED_CAPTCHA_TICKET),
        requirements = listOf("REQ-APP-ACCOUNT-BIND-CONTACT"),
    )

    val logout: ContractEndpoint<Unit, JsonNull> = ContractEndpoint(
        name = "account.logout", summary = "Sign out",
        method = HttpMethod.Post, path = "/api/next/c/user/auth/logout",
        body = null, data = JsonNull.serializer(),
        codes = listOf(BusinessCode.TOKEN_INVALID),
        requirements = listOf("REQ-APP-ACCOUNT-LOGOUT"),
    )

}

internal object ContractEndpoints {
    val all: List<ContractEndpoint<*, *>> = listOf(
        AuthEndpoints.loginByPassword,
        AuthEndpoints.loginByGoogle,
        AuthEndpoints.exists,
        AuthEndpoints.sendCode,
        AuthEndpoints.verifyCode,
        AuthEndpoints.registerByEmail,
        AuthEndpoints.resetPassword,
        AuthEndpoints.regionInfo,
        AccountEndpoints.signInState,
        AccountEndpoints.generateNickname,
        AccountEndpoints.updateProfile,
        AccountEndpoints.uploadAvatar,
        AccountEndpoints.changePassword,
        AccountEndpoints.bindContact,
        AccountEndpoints.logout,
    )
}
