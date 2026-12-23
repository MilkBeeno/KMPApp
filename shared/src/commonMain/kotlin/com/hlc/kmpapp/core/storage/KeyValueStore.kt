package com.hlc.kmpapp.core.storage

/** 本地键值存储。写入失败时不抛异常：最坏的结果是下次启动读不到，等同于没存过。 */
internal interface KeyValueStore {
    fun get(key: String): String?
    fun set(key: String, value: String)
    fun remove(key: String)
}

/**
 * 一个平台上的两块存储，由各端入口创建后传给共享代码。
 *
 * [secure] 放会话和设备标识，不随备份到别的设备：iOS 是钥匙串，Android 是不进系统备份的私有文件，Web 是 localStorage（浏览器没有更安全的选择）。
 * 上次区号等不敏感的值放 [preferences]。
 */
internal class PlatformStores(val preferences: KeyValueStore, val secure: KeyValueStore)
