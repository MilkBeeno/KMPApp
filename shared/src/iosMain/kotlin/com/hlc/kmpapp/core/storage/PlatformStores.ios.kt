package com.hlc.kmpapp.core.storage

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.CoreFoundation.CFDictionaryAddValue
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFMutableDictionaryRef
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFStringRef
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFBooleanTrue
import platform.CoreFoundation.kCFTypeDictionaryKeyCallBacks
import platform.CoreFoundation.kCFTypeDictionaryValueCallBacks
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Foundation.NSLog
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.NSUserDefaults
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.errSecItemNotFound
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecReturnData
import platform.Security.kSecValueData

internal fun platformStores(): PlatformStores {
    val preferences = UserDefaultsStore(NSUserDefaults.standardUserDefaults)
    return PlatformStores(preferences, secure = clearedAfterReinstall(KeychainStore(), preferences))
}

/**
 * 卸载应用会清掉 NSUserDefaults，但不会清钥匙串。标记不在说明是全新安装，
 * 这时先清掉上次安装留下的会话，避免重装后自动登录旧账号。
 */
internal fun clearedAfterReinstall(secure: ClearableStore, preferences: KeyValueStore): KeyValueStore {
    if (preferences.get(INSTALLED_KEY) == null) {
        // 没清成功就不写标记，下次启动再清
        if (secure.clear()) preferences.set(INSTALLED_KEY, "1")
    }
    return secure
}

internal interface ClearableStore : KeyValueStore {
    /** 返回是否已清空，本来就是空的也算。 */
    fun clear(): Boolean
}

private const val INSTALLED_KEY = "installed"

internal class UserDefaultsStore(private val defaults: NSUserDefaults) : KeyValueStore {
    override fun get(key: String): String? = defaults.stringForKey(PREFIX + key)
    override fun set(key: String, value: String) = defaults.setObject(value, forKey = PREFIX + key)
    override fun remove(key: String) = defaults.removeObjectForKey(PREFIX + key)

    private companion object {
        const val PREFIX = "kmpapp."
    }
}

/** 设备首次解锁后可读，不随备份迁移到别的设备。 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private class KeychainStore : ClearableStore {
    override fun get(key: String): String? = withQuery(key) { query ->
        CFDictionaryAddValue(query, kSecReturnData, kCFBooleanTrue)
        memScoped {
            val result = alloc<CFTypeRefVar>()
            if (SecItemCopyMatching(query, result.ptr) != errSecSuccess) return@withQuery null
            val data = CFBridgingRelease(result.value) as? NSData ?: return@withQuery null
            NSString.create(data, NSUTF8StringEncoding) as String?
        }
    }

    override fun set(key: String, value: String) {
        val data = NSString.create(string = value).dataUsingEncoding(NSUTF8StringEncoding) ?: return
        remove(key)
        withQuery(key) { query ->
            CFDictionaryAddValue(query, kSecAttrAccessible, kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly)
            val retained = CFBridgingRetain(data)
            CFDictionaryAddValue(query, kSecValueData, retained)
            val status = SecItemAdd(query, null)
            if (status != errSecSuccess) NSLog("KMPApp keychain write failed: $status")
            CFRelease(retained)
        }
    }

    override fun remove(key: String) {
        withQuery(key) { SecItemDelete(it) }
    }

    override fun clear(): Boolean =
        withQuery(key = null) { SecItemDelete(it) } in listOf(errSecSuccess, errSecItemNotFound)

    private fun <T> withQuery(key: String?, block: (CFMutableDictionaryRef?) -> T): T {
        val query = CFDictionaryCreateMutable(
            null, 0, kCFTypeDictionaryKeyCallBacks.ptr, kCFTypeDictionaryValueCallBacks.ptr,
        )
        try {
            CFDictionaryAddValue(query, kSecClass, kSecClassGenericPassword)
            query.addString(kSecAttrService, SERVICE)
            if (key != null) query.addString(kSecAttrAccount, key)
            return block(query)
        } finally {
            CFRelease(query)
        }
    }

    private fun CFMutableDictionaryRef?.addString(name: CFStringRef?, value: String) {
        val retained = CFBridgingRetain(value)
        CFDictionaryAddValue(this, name, retained)
        CFRelease(retained)
    }

    private companion object {
        const val SERVICE = "com.hlc.kmpapp.session"
    }
}
