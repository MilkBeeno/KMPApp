package com.hlc.kmpapp.auth.data

import com.hlc.kmpapp.core.storage.KeyValueStore

/** 上次用手机号登录成功时的区号。与账号无关，退出登录后保留。 */
internal class DialCodeStore(private val preferences: KeyValueStore) {
    var lastUsed: String?
        get() = preferences.get(KEY)?.takeIf { it.isNotBlank() }
        set(value) {
            if (value.isNullOrBlank()) preferences.remove(KEY) else preferences.set(KEY, value)
        }

    private companion object {
        const val KEY = "lastLoginDialCode"
    }
}
