package com.hlc.kmpapp.devtools

import com.hlc.kmpapp.core.config.ApiEndpoint
import com.hlc.kmpapp.designsystem.theme.KmpThemeMode
import com.hlc.kmpapp.testing.FakeBackend
import com.hlc.kmpapp.testing.InMemoryKeyValueStore
import com.hlc.kmpapp.navigation.AppRoute
import com.hlc.kmpapp.testing.Verifies
import com.hlc.kmpapp.testing.replySignedIn
import com.hlc.kmpapp.testing.testSession
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal const val TEST_HOSTS = "Default=https://api.test|beta;Other=https://other.test/ | uat ;Plain=https://plain.test"

class DevToolsTest {
    private val buildDefault = ApiEndpoint("https://api.test", "beta")

    private fun backend(preferences: InMemoryKeyValueStore = InMemoryKeyValueStore(), signedIn: Boolean = false) =
        FakeBackend(
            savedSession = if (signedIn) testSession() else null,
            devTools = true,
            apiHosts = TEST_HOSTS,
            preferences = preferences,
        )

    private val FakeBackend.tools: DevTools get() = assertNotNull(container.devTools)

    @Test
    @Verifies("REQ-APP-DEVTOOLS-HOST/AC1")
    fun parsesNamesAddressesAndEnvironmentMarksInOrder() {
        assertEquals(
            listOf(
                ApiHostOption("Default", buildDefault),
                ApiHostOption("Other", ApiEndpoint("https://other.test", "uat")),
                ApiHostOption("Plain", ApiEndpoint("https://plain.test", "")),
            ),
            DevTools.parseHosts(TEST_HOSTS),
        )
        assertEquals(emptyList(), DevTools.parseHosts(""))
        // 没有名称、没有等号、地址不合规的项丢弃，其余照常
        assertEquals(
            listOf(ApiHostOption("Ok", ApiEndpoint("https://ok.test"))),
            DevTools.parseHosts("=https://a.test;https://b.test;Bad=http://c.test;Ok=https://ok.test;"),
        )
    }

    @Test
    @Verifies("REQ-APP-DEVTOOLS-HOST/AC1")
    fun acceptsOnlyHttpsOrLocalhostAddresses() {
        assertEquals("https://a.test", DevTools.normalizeAddress("  https://a.test/  "))
        assertEquals("https://a.test:8443/api", DevTools.normalizeAddress("https://a.test:8443/api"))
        assertEquals("http://localhost:8799", DevTools.normalizeAddress("http://localhost:8799"))
        assertEquals("http://localhost", DevTools.normalizeAddress("http://localhost/"))
        listOf(
            "", " ", "a.test", "http://a.test", "https://", "https:///path", "ftp://a.test",
            "https://a b.test", "http://localhost.evil.test", "http://localhostx", "HTTP://a.test",
            "http://localhost:80@evil.test", "http://localhost@evil.test", "https://user:pw@a.test",
            "https://a.test?x=1", "https://a.test/api#f", "https://?", "https://a.test\\b",
        ).forEach { assertNull(DevTools.normalizeAddress(it), "应拒绝「$it」") }
    }

    @Test
    @Verifies("REQ-APP-DEVTOOLS-HOST/AC2", "REQ-APP-DEVTOOLS-HOST/AC3")
    fun selectingAnotherHostEndsTheSessionAndSurvivesARestart() = runTest {
        val preferences = InMemoryKeyValueStore()
        val first = backend(preferences, signedIn = true)
        assertNotNull(first.sessions.session.value)

        assertTrue(first.tools.select(first.tools.hostOptions[1]))

        first.tools.endpoint.first { it == ApiEndpoint("https://other.test", "uat") }
        assertNull(first.sessions.session.value, "换地址之前会话就该结束了")
        assertNull(first.sessionStore.load())

        val restarted = backend(preferences)
        assertEquals(ApiEndpoint("https://other.test", "uat"), restarted.tools.endpoint.value)
    }

    @Test
    @Verifies("REQ-APP-DEVTOOLS-HOST/AC4")
    fun buildDefaultRestoresTheConfiguredHostAndForgetsTheChoice() = runTest {
        val preferences = InMemoryKeyValueStore()
        val backend = backend(preferences)
        backend.tools.select(backend.tools.hostOptions[2])
        backend.tools.endpoint.first { it.baseUrl == "https://plain.test" }
        assertEquals("https://plain.test", preferences.get("devTools.apiBaseUrl"))

        assertTrue(backend.tools.useBuildDefault())

        backend.tools.endpoint.first { it == buildDefault }
        assertEquals(buildDefault, backend.tools.defaultEndpoint)
        assertEquals(buildDefault, backend(preferences).tools.endpoint.value)
        assertNull(preferences.get("devTools.apiBaseUrl"))
        assertNull(preferences.get("devTools.apiEnvironment"))
    }

    @Test
    @Verifies("REQ-APP-DEVTOOLS-HOST/AC5")
    fun selectingTheCurrentHostChangesNothing() = runTest {
        val backend = backend(signedIn = true)

        assertFalse(backend.tools.select(backend.tools.hostOptions[0]))
        assertFalse(backend.tools.useBuildDefault())
        assertEquals(buildDefault, backend.tools.endpoint.value)

        assertNotNull(backend.sessions.session.value)
        assertNull(backend.container.messages.pending.value)
        assertNull(backend.preferences.get("devTools.apiBaseUrl"))
    }

    @Test
    @Verifies("REQ-APP-DEVTOOLS-THEME/AC2", "REQ-APP-DEVTOOLS-THEME/AC3")
    fun themeModeChangesAndSurvivesARestart() {
        val preferences = InMemoryKeyValueStore()
        val first = backend(preferences)
        assertEquals(KmpThemeMode.System, first.tools.themeMode.value)

        first.tools.setThemeMode(KmpThemeMode.Dark)

        assertEquals(KmpThemeMode.Dark, first.tools.themeMode.value)
        assertEquals(KmpThemeMode.Dark, backend(preferences).tools.themeMode.value)
    }

    @Test
    @Verifies("REQ-APP-DEVTOOLS-ENTRY/AC2")
    fun withoutTheSwitchSavedChoicesAreIgnored() = runTest {
        val preferences = InMemoryKeyValueStore()
        backend(preferences).tools.run {
            select(hostOptions[2])
            setThemeMode(KmpThemeMode.Dark)
            endpoint.first { it.baseUrl == "https://plain.test" }
        }
        assertEquals("https://plain.test", preferences.get("devTools.apiBaseUrl"))

        val release = FakeBackend(apiHosts = TEST_HOSTS, preferences = preferences)

        assertNull(release.container.devTools)
        release.repository.signIn("a@b.com", "abcd1234")
        assertEquals("api.test", release.requests.last().url.host)
        assertEquals("beta", release.requests.last().headers["env"])
    }

    @Test
    @Verifies("REQ-APP-DEVTOOLS-HOST/AC2")
    fun aReplyFromTheOldHostIsDroppedAfterSwitching() = runTest {
        lateinit var backend: FakeBackend
        backend = FakeBackend(devTools = true, apiHosts = TEST_HOSTS) { request ->
            // 登录请求还没回来的时候换了后端
            if (request.url.host == "api.test") {
                backend.tools.select(backend.tools.hostOptions[1])
                backend.tools.endpoint.first { it.baseUrl == "https://other.test" }
            }
            replySignedIn(request)
        }

        backend.repository.signIn("a@b.com", "abcd1234")

        assertNull(backend.sessions.session.value, "旧环境的登录结果不能在新环境里生效")
        assertTrue(backend.requests.none { it.url.host == "other.test" }, "旧环境的凭证不能发到新地址")
    }

    @Test
    @Verifies("REQ-APP-DEVTOOLS-ENTRY/AC2")
    fun withoutTheSwitchTheToolsPageIsNotRestored() {
        val release = FakeBackend()
        release.container.restoreNavigation(listOf("Welcome", "DevTools"))
        assertEquals(listOf(AppRoute.Welcome), release.container.navigator.routes)
        release.container.restoreNavigation(listOf("Welcome", "DesignSystem"))
        assertEquals(listOf(AppRoute.Welcome), release.container.navigator.routes)

        val debug = backend()
        debug.container.restoreNavigation(listOf("Welcome", "DevTools"))
        assertEquals(listOf(AppRoute.Welcome, AppRoute.DevTools), debug.container.navigator.routes)
    }

    @Test
    fun aSavedAddressThatNoLongerPassesTheRuleIsIgnored() {
        val preferences = InMemoryKeyValueStore().apply { set("devTools.apiBaseUrl", "http://old.test") }

        assertEquals(buildDefault, backend(preferences).tools.endpoint.value)
    }
}
