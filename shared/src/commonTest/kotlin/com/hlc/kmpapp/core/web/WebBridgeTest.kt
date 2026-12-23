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

    @Test
    fun namesThePageCallsAreTheOnesFollowmePagesUse() {
        // 这三个名字写错一个，真网页的通知就到不了应用，而别的测试都用假网页，发现不了
        assertEquals(
            listOf("__fm_native__", "syncAppState", "closeWebView"),
            listOf(WebBridge.OBJECT_NAME, WebBridge.NOTIFY_METHOD, WebBridge.CLOSE_METHOD),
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
