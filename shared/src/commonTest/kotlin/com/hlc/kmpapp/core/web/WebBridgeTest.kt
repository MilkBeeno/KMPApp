package com.hlc.kmpapp.core.web

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WebBridgeTest {
    private fun message(code: Long, params: String) =
        """{"code":$code,"params":$params,"resolveName":"resolve_1","rejectName":"reject_1"}"""

    @Test
    fun captchaTicketIsReadFromAnObjectOrFromJsonText() {
        val expected = WebBridgeEvent.CaptchaTicket("t03abc")
        assertEquals(expected, WebBridge.parse(message(1_153_001_001, """{"ticket":"t03abc","randstr":"x"}""")))
        assertEquals(expected, WebBridge.parse(message(1_153_001_001, """"{\"ticket\":\"t03abc\"}"""")))
    }

    @Test
    fun deletionNoticeNeedsNoParams() {
        assertEquals(WebBridgeEvent.AccountDeletionSubmitted, WebBridge.parse(message(1_159_001_005, "{}")))
        assertEquals(WebBridgeEvent.AccountDeletionSubmitted, WebBridge.parse("""{"code":1159001005}"""))
        // followme 把写成文字的数字也当数字读，这里保持一致
        assertEquals(WebBridgeEvent.AccountDeletionSubmitted, WebBridge.parse("""{"code":"1159001005"}"""))
    }

    @Test
    fun anythingElseFromThePageIsIgnored() {
        val ignored = listOf(
            "", "not json", "[]", "null", "42", """{"code":"abc"}""", """{"code":1159001009,"params":{}}""",
            message(1_153_001_001, "{}"),
            message(1_153_001_001, """{"ticket":""}"""),
            message(1_153_001_001, """{"ticket":42}"""),
            message(1_153_001_001, """{"ticket":"a\nInjected: header"}"""),
            message(1_153_001_001, """{"ticket":"${"a".repeat(4_097)}"}"""),
            message(1_153_001_001, """"not json""""),
        )
        ignored.forEach { assertNull(WebBridge.parse(it), it.take(60)) }
    }

    private val identity = WebPageIdentity("token-1", appInfo = "1000;3;device", sdkInfo = "d;d;d", environment = "beta")

    @Test
    fun pageOpensWithTheSameHeadersFollowmeSends() {
        val expected = mapOf(
            "Authorization" to "Bearer token-1", "x-app-info" to "1000;3;device", "x-sdk-info" to "d;d;d",
            "lang" to "en-US", "env" to "beta",
        )
        assertEquals(expected, identity.headers)
        // 滑块页不带凭证；生产环境没有 env
        val anonymous = WebPageIdentity(null, "1000;3;device", "d;d;d", environment = "")
        assertEquals(expected - "Authorization" - "env", anonymous.headers)
    }

    @Test
    fun pageAskingForSignInInfoGetsItThroughItsOwnCallback() {
        val reply = WebBridge.reply(message(401_004, "{}").replace("resolve_1", "resolve_27"), identity)
        val info = """{"USER_TOKEN":"Bearer token-1","clientType":"fmApp","lang":"en-US",""" +
            """"xAppInfo":"1000;3;device","xSDKInfo":"d;d;d","systemLanguage":"en-US"}"""
        val callbacks = "window.__fm_native_callback__"
        assertEquals("$callbacks&&$callbacks.resolve_27&&$callbacks.resolve_27($info);", reply)

        val anonymous = WebPageIdentity(null, "1000;3;device", "d;d;d", environment = "beta")
        assertTrue(""""USER_TOKEN":""""" in WebBridge.reply(message(401_004, "{}"), anonymous).orEmpty())
    }

    @Test
    fun nothingIsSentBackUnlessThePageAndTheRequestAreBothRecognised() {
        val ask = message(401_004, "{}")
        assertNull(WebBridge.reply(ask, identity = null), "别的站点的网页什么都不给")
        assertNull(WebBridge.reply(message(1_153_001_001, """{"ticket":"t"}"""), identity))
        assertNull(WebBridge.reply("not json", identity))
        assertNull(WebBridge.reply("""{"code":401004}""", identity))
        // 回调名要拼进脚本里执行，不是 resolve_<数字> 的一律不回
        listOf("alert(1)", "resolve_1;alert(1)", "resolve_", "x.resolve_1", "resolve_1(", "").forEach { name ->
            assertNull(WebBridge.reply(ask.replace("resolve_1", name), identity), name)
        }
    }

    @Test
    fun tokenNeverAppearsInIdentityToString() {
        assertFalse("token-1" in identity.toString())
    }

    @Test
    fun namesThePageCallsAreTheOnesFollowmePagesUse() {
        // 这三个名字写错一个，真网页的通知就到不了应用，而别的测试都用假网页，发现不了
        assertEquals(
            listOf("__fm_native__", "syncAppState", "closeWebView", "__fm_native_callback__"),
            listOf(WebBridge.OBJECT_NAME, WebBridge.NOTIFY_METHOD, WebBridge.CLOSE_METHOD, WebBridge.CALLBACK_OBJECT_NAME),
        )
    }

    @Test
    fun ticketNeverAppearsInToString() {
        assertFalse("t03abc" in WebBridgeEvent.CaptchaTicket("t03abc").toString())
    }

    @Test
    fun sessionIsSharedOnlyWithHttpsPagesOfTheSameSite() {
        val api = "https://api.followme.test"
        listOf("https://api.followme.test/delete", "https://h5.followme.test/a?b=1", "https://H5.Followme.Test:8443/x").forEach {
            assertTrue(WebBridge.sharesSessionWith(it, api), it)
        }
        listOf(
            "http://h5.followme.test/delete", "https://followme.test.evil.com/", "https://evil.com/?u=h5.followme.test",
            "https://h5.followme.test@evil.com/", "https://evil.com@h5.followme.test/", "https://other.test/",
            "https://test/", "", "delete", "https://evil.test\\.followme.test/", "https://h5.followme.test./",
            "https://[::1]/", "https://h5.followme.test /",
        ).forEach { assertFalse(WebBridge.sharesSessionWith(it, api), it) }
        // 公共后缀下面的别家域名、数字地址都不算同一个站点
        assertFalse(WebBridge.sharesSessionWith("https://evil.co.uk/", "https://api.followme.co.uk"))
        assertTrue(WebBridge.sharesSessionWith("https://h5.followme.co.uk/", "https://api.followme.co.uk"))
        assertFalse(WebBridge.sharesSessionWith("https://10.9.0.1/", "https://192.168.0.1"))
        assertFalse(WebBridge.sharesSessionWith("https://192.168.0.1/", "https://192.168.0.1"))
        assertFalse(WebBridge.sharesSessionWith("https://followme.test/", api), "接口主机名的上一级本身不算")
        assertFalse(WebBridge.sharesSessionWith("https://h5.followme.test/", apiBaseUrl = ""))
        assertFalse(WebBridge.sharesSessionWith("https://a.test/", "https://b.test"), "只有两段的主机名要完全相同")
        assertTrue(WebBridge.sharesSessionWith("http://localhost:8799/delete", "http://localhost:8799"), "本机调试")
        assertFalse(WebBridge.sharesSessionWith("http://localhost:8799/delete", api))
    }
}
