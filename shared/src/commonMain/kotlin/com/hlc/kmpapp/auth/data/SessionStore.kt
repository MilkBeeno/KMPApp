package com.hlc.kmpapp.auth.data

import com.hlc.kmpapp.core.network.ApiJson
import com.hlc.kmpapp.core.storage.KeyValueStore
import kotlinx.serialization.SerializationException

/** 会话的本地保存。token 与资料存成一条，不会出现只写了一半的情况。 */
internal class SessionStore(private val store: KeyValueStore) {
    fun load(): Session? {
        val text = store.get(KEY) ?: return null
        return try {
            ApiJson.decodeFromString(Session.serializer(), text)
        } catch (_: SerializationException) {
            discardUnreadable()
        } catch (_: IllegalArgumentException) {
            discardUnreadable()
        }
    }

    fun save(session: Session) = store.set(KEY, ApiJson.encodeToString(Session.serializer(), session))

    fun clear() = store.remove(KEY)

    /** 存的内容读不懂（如旧版本格式）时当作未登录。 */
    private fun discardUnreadable(): Session? {
        clear()
        return null
    }

    private companion object {
        const val KEY = "session"
    }
}
