package com.hlc.kmpapp.core.storage

import com.hlc.kmpapp.testing.InMemoryKeyValueStore
import platform.Foundation.NSUserDefaults
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** 钥匙串在命令行单测进程里没有权限，靠手动验证；这里测它以外的部分。 */
class KeyValueStoreTest {
    @Test
    fun userDefaultsKeepValuesAcrossInstances() {
        val key = "test.userDefaults"
        UserDefaultsStore(NSUserDefaults.standardUserDefaults).set(key, "value")

        val reopened = UserDefaultsStore(NSUserDefaults.standardUserDefaults)
        assertEquals("value", reopened.get(key))

        reopened.remove(key)
        assertNull(reopened.get(key))
    }

    @Test
    fun leftoverSessionIsClearedOnlyOnFirstLaunchAfterInstall() {
        val preferences = InMemoryKeyValueStore()
        val secure = FakeKeychain().apply { set("session", "previous install") }

        assertNull(clearedAfterReinstall(secure, preferences).get("session"))

        secure.set("session", "current")
        assertEquals("current", clearedAfterReinstall(secure, preferences).get("session"))
    }

    @Test
    fun failedCleanupIsRetriedOnTheNextLaunch() {
        val preferences = InMemoryKeyValueStore()
        val secure = FakeKeychain().apply { set("session", "previous install"); clearSucceeds = false }
        clearedAfterReinstall(secure, preferences)

        secure.clearSucceeds = true

        assertNull(clearedAfterReinstall(secure, preferences).get("session"))
    }

    private class FakeKeychain(private val values: InMemoryKeyValueStore = InMemoryKeyValueStore()) :
        ClearableStore, KeyValueStore by values {
        var clearSucceeds = true
        override fun clear(): Boolean {
            if (clearSucceeds) remove("session")
            return clearSucceeds
        }
    }
}
