@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package com.hlc.kmpapp.core.storage

internal fun platformStores(): PlatformStores = PlatformStores(
    preferences = LocalStorageStore("kmpapp.preferences."),
    secure = LocalStorageStore("kmpapp.session."),
)

/** 浏览器禁用本地存储时访问会抛异常，按「没存过」处理，本次打开期间仍能使用。 */
private class LocalStorageStore(private val prefix: String) : KeyValueStore {
    override fun get(key: String): String? = readItem(prefix + key)
    override fun set(key: String, value: String) = writeItem(prefix + key, value)
    override fun remove(key: String) = deleteItem(prefix + key)
}

private fun readItem(key: String): String? =
    js("{ try { return window.localStorage.getItem(key); } catch (e) { return null; } }")

private fun writeItem(key: String, value: String): Unit =
    js("{ try { window.localStorage.setItem(key, value); } catch (e) {} }")

private fun deleteItem(key: String): Unit =
    js("{ try { window.localStorage.removeItem(key); } catch (e) {} }")
