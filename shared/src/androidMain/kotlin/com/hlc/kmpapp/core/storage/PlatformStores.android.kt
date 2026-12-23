package com.hlc.kmpapp.core.storage

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

internal fun platformStores(context: Context): PlatformStores = PlatformStores(
    preferences = SharedPreferencesStore(context, "kmpapp_preferences"),
    secure = SharedPreferencesStore(context, SESSION_FILE),
)

/** androidApp 的备份规则按这个文件名排除，改名时要一起改 `res/xml/` 下的两个文件。 */
internal const val SESSION_FILE: String = "kmpapp_session"

private class SharedPreferencesStore(context: Context, name: String) : KeyValueStore {
    private val preferences: SharedPreferences =
        context.applicationContext.getSharedPreferences(name, Context.MODE_PRIVATE)

    override fun get(key: String): String? = preferences.getString(key, null)
    override fun set(key: String, value: String) = preferences.edit { putString(key, value) }
    override fun remove(key: String) = preferences.edit { remove(key) }
}
