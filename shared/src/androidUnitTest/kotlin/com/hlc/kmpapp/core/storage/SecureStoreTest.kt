package com.hlc.kmpapp.core.storage

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.hlc.kmpapp.testing.UiTestBase
import com.hlc.kmpapp.testing.Verifies
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SecureStoreTest : UiTestBase() {
    @Test
    @Verifies("REQ-APP-AUTH-SESSION/AC1")
    fun valueIsStillThereAfterReopening() {
        open().set("session", "值 \"quoted\"")

        assertEquals("值 \"quoted\"", open().get("session"))

        open().remove("session")
        assertNull(open().get("session"))
    }

    @Test
    fun sessionAndPreferencesAreSeparate() {
        open().set("deviceId", "secret")
        assertNull(stores().preferences.get("deviceId"))
        open().remove("deviceId")
    }

    private fun open(): KeyValueStore = stores().secure

    private fun stores() = platformStores(ApplicationProvider.getApplicationContext<Context>())
}
