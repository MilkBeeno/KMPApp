@file:OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)

package com.hlc.kmpapp.contract

import com.hlc.kmpapp.core.network.ApiJson
import com.hlc.kmpapp.core.network.ApiResult
import com.hlc.kmpapp.core.network.request
import com.hlc.kmpapp.testing.FakeBackend
import com.hlc.kmpapp.testing.Verifies
import com.hlc.kmpapp.testing.reply
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.KSerializer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ContractTest {
    @Test
    @Verifies("REQ-APP-CONTRACT-KOTLIN/AC1")
    fun endpointRegistryPreservesAllFifteenWireRoutes() {
        val expected = listOf(
            "POST /api/next/c/user/auth/loginByPassword", "POST /api/next/c/user/third/appThirdLogin",
            "POST /api/next/c/user/v2/user/exist", "POST /api/next/c/auth/action/code",
            "POST /api/next/c/auth/action/code/verify", "POST /api/next/c/user/v2/auth/register/email",
            "POST /api/next/c/user/user/passwordNew", "GET /api/next/c/aggregate/region/getRegionInfo",
            "GET /api/next/c/user/auth/signinStatusV1", "GET /api/next/c/user/v2/user/create/nickname",
            "POST /api/next/c/user/user/updateUserAfterRegister", "POST /api/next/c/filegateway/uploadAvatar",
            "POST /api/next/c/user/user/passwordUpdateByOld", "POST /api/next/c/user/v2/auth/concat/bind",
            "POST /api/next/c/user/auth/logout",
        )
        assertEquals(expected, ContractEndpoints.all.map { "${it.method.value} ${it.path}" })
        assertEquals(15, ContractEndpoints.all.map { it.name }.distinct().size)
        assertTrue(ContractEndpoints.all.all { it.requirements.isNotEmpty() && it.summary.isNotBlank() })
        assertEquals(false, AuthEndpoints.regionInfo.requiresAuth)
        assertTrue(AuthEndpoints.regionInfo.readOnly)
        assertEquals("file", AccountEndpoints.uploadAvatar.multipart?.field)
    }

    @Test
    @Verifies("REQ-APP-CONTRACT-KOTLIN/AC2")
    fun strictConstraintsRejectWrongLengthNonAsciiDigitsAndNullOptionals() {
        val input = """{"email":"a@example.com","mobile":"","nation":0,"code":"1234"}"""
        assertTrue(valid(VerifyCodeInput.serializer(), input))
        for (code in listOf("123", "12345", "１２３４", "a234")) {
            assertFalse(valid(VerifyCodeInput.serializer(), input.replace("1234", code)))
        }
        val send = """{"z":"cipher","x":"","w":"device","u":"1700000000000","t":"text","a":"register","s":"androidapp","v":"12345678"}"""
        assertTrue(valid(SendCodeInput.serializer(), send))
        assertFalse(valid(SendCodeInput.serializer(), send.replace("1700000000000", "123")))
        assertFalse(valid(SendCodeInput.serializer(), send.replace("12345678", "1234567")))
        assertFalse(valid(SendCodeInput.serializer(), send.replace("androidapp", "desktop")))
        assertFalse(valid(SendCodeInput.serializer(), send.replace("register", "unknown")))
        assertFalse(valid(SendCodeInput.serializer(), send.replace("text", "email")))
        assertTrue(valid(ExistInput.serializer(), """{"nickname":"new"}"""))
        assertFalse(valid(ExistInput.serializer(), """{"email":null}"""))
        assertTrue(valid(SignInState.serializer(), """{"id":1,"isLogin":true,"mobile":"","email":null}"""))
        assertFalse(valid(SignInState.serializer(), """{"isLogin":true}"""))
        assertTrue(valid(LoginUser.serializer(), """{"id":1.0}"""))
        assertTrue(valid(LoginUser.serializer(), """{"id":1e3}"""))
        assertFalse(valid(LoginUser.serializer(), """{"id":1.5}"""))
        assertFalse(valid(LoginUser.serializer(), """{"id":9007199254740992}"""))
        assertTrue(valid(LoginUser.serializer(), """{"id":9007199254740991}"""))
        assertFalse(valid(LoginUser.serializer(), """{"id":1,"token":null}"""))
        assertFalse(valid(SendCodeResult.serializer(), """{"isOk":true,"isExist":null}"""))
        assertFalse(valid(VerifyCodeResult.serializer(), """{"flag":true,"ticket":null}"""))
        assertFalse(valid(SignInState.serializer(), """{"id":1,"isLogin":true,"canUpdateNickName":null}"""))
        assertFalse(valid(RegionInfo.serializer(), """{"nation":"65"}"""))
    }

    @Test
    @Verifies("REQ-APP-CONTRACT-KOTLIN/AC2")
    fun allSixEnumDomainsUseTheOriginalCaseSensitiveWireValues() {
        assertEquals(listOf("text", "voice"), enumValues(CodeChannel.serializer()))
        assertEquals(listOf("register", "reset", "verify", "tobind", "update"), enumValues(VerifyPurpose.serializer()))
        assertEquals(listOf("androidapp", "iosapp", "main"), enumValues(CodeSource.serializer()))
        assertEquals(listOf("google"), enumValues(ThirdPlatform.serializer()))
        assertEquals(listOf("email", "mobile"), enumValues(PasswordAccountType.serializer()))
        assertEquals(listOf("Email", "Mobile"), enumValues(ContactType.serializer()))
    }

    @Test
    @Verifies("REQ-APP-CONTRACT-KOTLIN/AC3")
    fun businessCodesAndEndpointAssociationsRemainComplete() {
        assertEquals(listOf(2000024, 2010009, 2010010, 2010011, 2010013, 2010021, 2010022,
            2010025, 2010026, 2010028, 2010029, 23003, 2010031), BusinessCode.entries.map { it.value })
        for (code in BusinessCode.entries) {
            assertTrue(valid(code.failureData, "null"))
            assertFalse(valid(code.failureData, "{}"))
        }
        assertEquals("Phone number already exists.", BusinessCode.PHONE_EXISTS.message)
        assertEquals("Too frequent, try again in one minute.", BusinessCode.TOO_FREQUENT.message)
        assertEquals(listOf(BusinessCode.PHONE_EXISTS, BusinessCode.EMAIL_EXISTS, BusinessCode.TOKEN_INVALID,
            BusinessCode.NEED_CAPTCHA_TICKET), AccountEndpoints.bindContact.codes)
        assertEquals(listOf(BusinessCode.SMS_CODE_INCORRECT, BusinessCode.SMS_CODE_EXPIRED,
            BusinessCode.EMAIL_CODE_INCORRECT, BusinessCode.EMAIL_CODE_EXPIRED, BusinessCode.NEED_CAPTCHA_TICKET),
            AuthEndpoints.verifyCode.codes)
    }

    @Test
    @Verifies("REQ-APP-CONTRACT-KOTLIN/AC1", "REQ-APP-CONTRACT-KOTLIN/AC3")
    fun everyEndpointKeepsItsOriginalErrorRequirementAndTitleAssociations() {
        val expectedCodes = mapOf(
            "auth.loginByPassword" to listOf(BusinessCode.CREDENTIALS_INCORRECT, BusinessCode.ACCOUNT_DISABLED, BusinessCode.NEED_CAPTCHA_TICKET),
            "auth.loginByGoogle" to listOf(BusinessCode.ACCOUNT_DISABLED, BusinessCode.NEED_CAPTCHA_TICKET),
            "auth.exists" to listOf(BusinessCode.NEED_CAPTCHA_TICKET),
            "auth.sendCode" to listOf(BusinessCode.TOO_FREQUENT, BusinessCode.CODE_DAILY_LIMIT, BusinessCode.CODE_IP_LIMIT, BusinessCode.NEED_CAPTCHA_TICKET),
            "auth.verifyCode" to listOf(BusinessCode.SMS_CODE_INCORRECT, BusinessCode.SMS_CODE_EXPIRED, BusinessCode.EMAIL_CODE_INCORRECT, BusinessCode.EMAIL_CODE_EXPIRED, BusinessCode.NEED_CAPTCHA_TICKET),
            "auth.registerByEmail" to listOf(BusinessCode.EMAIL_EXISTS, BusinessCode.NEED_CAPTCHA_TICKET),
            "auth.resetPassword" to listOf(BusinessCode.NEED_CAPTCHA_TICKET),
            "auth.regionInfo" to listOf(),
            "account.signInState" to listOf(BusinessCode.TOKEN_INVALID),
            "account.generateNickname" to listOf(BusinessCode.TOKEN_INVALID),
            "account.updateProfile" to listOf(BusinessCode.TOKEN_INVALID),
            "account.uploadAvatar" to listOf(BusinessCode.TOKEN_INVALID),
            "account.changePassword" to listOf(BusinessCode.TOKEN_INVALID, BusinessCode.NEED_CAPTCHA_TICKET),
            "account.bindContact" to listOf(BusinessCode.PHONE_EXISTS, BusinessCode.EMAIL_EXISTS, BusinessCode.TOKEN_INVALID, BusinessCode.NEED_CAPTCHA_TICKET),
            "account.logout" to listOf(BusinessCode.TOKEN_INVALID),
        )
        val expectedRequirements = mapOf(
            "auth.loginByPassword" to listOf("REQ-APP-AUTH-LOGIN-EMAIL", "REQ-APP-AUTH-LOGIN-PHONE"),
            "auth.loginByGoogle" to listOf("REQ-APP-AUTH-LOGIN-GOOGLE"),
            "auth.exists" to listOf("REQ-APP-AUTH-REGISTER-EMAIL", "REQ-APP-ACCOUNT-BIND-CONTACT"),
            "auth.sendCode" to listOf("REQ-APP-AUTH-VERIFY-CODE"),
            "auth.verifyCode" to listOf("REQ-APP-AUTH-VERIFY-CODE"),
            "auth.registerByEmail" to listOf("REQ-APP-AUTH-SET-PASSWORD"),
            "auth.resetPassword" to listOf("REQ-APP-AUTH-SET-PASSWORD"),
            "auth.regionInfo" to listOf("REQ-APP-AUTH-LOGIN-PHONE"),
            "account.signInState" to listOf("REQ-APP-AUTH-SESSION"),
            "account.generateNickname" to listOf("REQ-APP-AUTH-PROFILE-SETUP"),
            "account.updateProfile" to listOf("REQ-APP-AUTH-PROFILE-SETUP"),
            "account.uploadAvatar" to listOf("REQ-APP-AUTH-PROFILE-SETUP"),
            "account.changePassword" to listOf("REQ-APP-ACCOUNT-CHANGE-PASSWORD"),
            "account.bindContact" to listOf("REQ-APP-ACCOUNT-BIND-CONTACT"),
            "account.logout" to listOf("REQ-APP-ACCOUNT-LOGOUT"),
        )
        val expectedTitles = mapOf(
            "auth.loginByPassword" to "Sign in with password",
            "auth.loginByGoogle" to "Sign in with Google",
            "auth.exists" to "Check whether a contact or nickname exists",
            "auth.sendCode" to "Send verification code",
            "auth.verifyCode" to "Verify code",
            "auth.registerByEmail" to "Register with email",
            "auth.resetPassword" to "Reset password",
            "auth.regionInfo" to "Get region by IP",
            "account.signInState" to "Get sign-in state",
            "account.generateNickname" to "Generate nickname",
            "account.updateProfile" to "Update profile after registration",
            "account.uploadAvatar" to "Upload avatar",
            "account.changePassword" to "Change password",
            "account.bindContact" to "Bind or change contact",
            "account.logout" to "Sign out",
        )
        for (endpoint in ContractEndpoints.all) {
            assertEquals(expectedCodes.getValue(endpoint.name), endpoint.codes, endpoint.name)
            assertEquals(expectedRequirements.getValue(endpoint.name), endpoint.requirements, endpoint.name)
            assertEquals(expectedTitles.getValue(endpoint.name), endpoint.summary, endpoint.name)
        }
        val expectedMessages = mapOf(
            2000024 to "Captcha ticket required.",
            2010009 to "Incorrect text message code.",
            2010010 to "Text message code expired.",
            2010011 to "Too frequent, try again in one minute.",
            2010013 to "Token is invalid.",
            2010021 to "Incorrect email code.",
            2010022 to "Email code expired.",
            2010025 to "Daily code limit reached.",
            2010026 to "Code limit for this IP reached.",
            2010028 to "Incorrect account or password.",
            2010029 to "Account is disabled.",
            23003 to "Email already exists.",
            2010031 to "Phone number already exists.",
        )
        assertEquals(expectedMessages, BusinessCode.entries.associate { it.value to it.message })
    }

    @Test
    @Verifies("REQ-APP-CONTRACT-REUSE/AC1")
    fun requestBuilderUsesSharedSerializerQueryAndExecutableConstraints() {
        val request = AuthEndpoints.verifyCode.request(VerifyCodeInput("a@b.com", "", 0, "1234"), CodeQuery("a@b.com"))
        assertEquals(AuthEndpoints.verifyCode.path, request.path)
        assertEquals(AuthEndpoints.verifyCode.method, request.method)
        assertEquals(mapOf("m" to "a@b.com"), request.query)
        assertEquals(ApiJson.parseToJsonElement("""{"email":"a@b.com","mobile":"","nation":0,"code":"1234"}"""),
            ApiJson.parseToJsonElement(requireNotNull(request.body)))
        assertFailsWith<IllegalArgumentException> {
            AuthEndpoints.verifyCode.request(VerifyCodeInput("a@b.com", "", 0, "123"), CodeQuery("a@b.com"))
        }
        assertEquals("{\"nickname\":\"Nick\"}", AuthEndpoints.exists.request(ExistInput(nickname = "Nick")).body)
    }

    @Test
    @Verifies("REQ-APP-CONTRACT-REUSE/AC2")
    fun regionEndpointUnwrapsTheBackendEnvelopeUsingSharedResponse() = runTest {
        val backend = FakeBackend { reply("""{"country":"Singapore","nation":"65","areaCode":"SG"}""") }
        val response = backend.api.request(AuthEndpoints.regionInfo.request(), AuthEndpoints.regionInfo.data)
        assertTrue(response is ApiResult.Success)
        assertEquals("Singapore", response.data.country)
        assertEquals("65", response.data.nation)
        assertEquals("SG", response.data.areaCode)
    }

    @Test
    @Verifies("REQ-APP-CONTRACT-KOTLIN/AC4")
    fun previouslyUnusedFieldsAndBackendNotesArePreservedInReference() {
        val google = ApiJson.decodeFromString(GoogleLoginResult.serializer(), """{"user":{"id":7},"isNext":true,"signature":"s"}""")
        assertEquals(true, google.isNext)
        assertEquals("s", google.signature)
        val send = ApiJson.decodeFromString(SendCodeResult.serializer(), """{"isOk":true,"isExist":false,"isShowVoice":true}""")
        assertEquals(false, send.isExist)
        assertEquals(true, send.isShowVoice)
        val state = ApiJson.decodeFromString(SignInState.serializer(), """{"id":7,"isLogin":true,"coverUrl":"c","introduction":"i","canUpdateNickName":true}""")
        assertEquals("c", state.coverUrl)
        assertEquals("i", state.introduction)
        assertEquals(true, state.canUpdateNickName)
        val reference = ContractReference.render()
        for (term in listOf("Q-CLIENT-ID-VALUES", "当前密码", "NewPassword", "avatarImg-", "[0-9]{4}", "minLength: 8", "canUpdateNickName")) {
            assertTrue(term in reference, term)
        }
        assertTrue(ContractEndpoints.all.all { it.name in reference && it.path in reference })
    }

    @Test
    @Verifies("REQ-APP-AUTH-PROFILE-SETUP/AC6")
    fun uploadedAvatarUrlIsDeclaredCapitalizedAndReadInEitherCase() {
        val serializer = UploadAvatarResult.serializer()
        for (json in listOf("""{"Url":"https://img.test/a.jpg"}""", """{"url":"https://img.test/a.jpg"}""")) {
            assertEquals("https://img.test/a.jpg", ApiJson.decodeFromString(serializer, json).url, json)
        }
        assertTrue(valid(serializer, """{"Url":"https://img.test/a.jpg"}"""))
        assertFalse(valid(serializer, """{"url":"https://img.test/a.jpg"}"""))
    }

    @Test
    fun envelopeSupportsObjectArrayScalarAndNullDataWithoutRelaxingCodeType() {
        for (data in listOf("{}", "[]", "1", "true", "\"value\"", "null")) {
            assertTrue(valid(WireEnvelope.serializer(), "{\"code\":0,\"data\":$data}"), data)
        }
        assertFalse(valid(WireEnvelope.serializer(), """{"code":"0","data":{}}"""))
        assertTrue(valid(AccountEndpoints.logout.data, "null"))
        assertFalse(valid(AccountEndpoints.logout.data, "{}"))
    }

    @Test
    @Verifies("REQ-APP-CONTRACT-KOTLIN/AC4")
    fun originalEnumDisplayDescriptionsAreIncludedInGeneratedReference() {
        val expected = mapOf(
            CodeChannel.serializer() to listOf("Text message or email", "Voice call"),
            VerifyPurpose.serializer() to listOf("Register", "Reset password", "Verify identity", "Bind contact", "Change contact"),
            CodeSource.serializer() to listOf("Android app", "iOS app", "Main site"),
            ThirdPlatform.serializer() to listOf("Google"),
            PasswordAccountType.serializer() to listOf("Email", "Mobile"),
            ContactType.serializer() to listOf("Email", "Phone"),
        )
        val reference = ContractReference.render()
        for ((serializer, descriptions) in expected) {
            val descriptor = serializer.descriptor
            assertEquals(descriptions, (0 until descriptor.elementsCount).map { index ->
                descriptor.getElementAnnotations(index).filterIsInstance<WireType>().single().description
            })
            for (description in descriptions) assertTrue(description in reference, description)
        }
    }

    private fun <T> valid(serializer: KSerializer<T>, json: String): Boolean =
        serializer.descriptor.validateWire(ApiJson.parseToJsonElement(json)).isEmpty()

    private fun enumValues(serializer: KSerializer<*>): List<String> =
        (0 until serializer.descriptor.elementsCount).map(serializer.descriptor::getElementName)
}
