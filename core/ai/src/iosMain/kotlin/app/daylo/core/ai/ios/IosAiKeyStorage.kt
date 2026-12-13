package app.daylo.core.ai.ios

import app.daylo.core.ai.AiKeyStorage
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import platform.CoreFoundation.CFDictionaryAddValue
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFMutableDictionaryRef
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFTypeRef
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFBooleanTrue
import platform.CoreFoundation.kCFTypeDictionaryKeyCallBacks
import platform.CoreFoundation.kCFTypeDictionaryValueCallBacks
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Foundation.create
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import platform.Security.kSecValueData
import platform.posix.memcpy

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal class IosAiKeyStorage : AiKeyStorage {

    override suspend fun readKey(): String? = withQueryDictionary(
        configure = { dict, _ ->
            CFDictionaryAddValue(dict, kSecReturnData, kCFBooleanTrue)
            CFDictionaryAddValue(dict, kSecMatchLimit, kSecMatchLimitOne)
        },
        block = { dict ->
            memScoped {
                val result = alloc<CFTypeRefVar>()
                val status = SecItemCopyMatching(dict, result.ptr)
                if (status != errSecSuccess) return@memScoped null
                val data = CFBridgingRelease(result.value) as? NSData ?: return@memScoped null
                data.toUtf8String()
            }
        },
    )

    override suspend fun writeKey(key: String) {
        clearKey()
        val bytes = key.encodeToByteArray()
        val data = if (bytes.isEmpty()) {
            NSData()
        } else {
            bytes.usePinned { pinned ->
                NSData.create(bytes = pinned.addressOf(0), length = bytes.size.convert())
            }
        }
        withQueryDictionary(
            configure = { dict, retained ->
                val cfData = CFBridgingRetain(data)
                if (cfData != null) {
                    retained += cfData
                    CFDictionaryAddValue(dict, kSecValueData, cfData)
                }
                CFDictionaryAddValue(dict, kSecAttrAccessible, kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly)
            },
            block = { dict ->
                SecItemAdd(dict, null)
            },
        )
    }

    override suspend fun clearKey() {
        withQueryDictionary(
            configure = { _, _ -> },
            block = { dict ->
                SecItemDelete(dict)
            },
        )
    }

    private inline fun <T> withQueryDictionary(
        configure: (CFMutableDictionaryRef?, MutableList<CFTypeRef>) -> Unit,
        block: (CFMutableDictionaryRef?) -> T,
    ): T {
        val dict = CFDictionaryCreateMutable(
            allocator = null,
            capacity = 6,
            keyCallBacks = kCFTypeDictionaryKeyCallBacks.ptr,
            valueCallBacks = kCFTypeDictionaryValueCallBacks.ptr,
        )
        val retained = mutableListOf<CFTypeRef>()
        try {
            val cfService = CFBridgingRetain(SERVICE)
            val cfAccount = CFBridgingRetain(ACCOUNT)
            if (cfService != null) retained += cfService
            if (cfAccount != null) retained += cfAccount
            CFDictionaryAddValue(dict, kSecClass, kSecClassGenericPassword)
            CFDictionaryAddValue(dict, kSecAttrService, cfService)
            CFDictionaryAddValue(dict, kSecAttrAccount, cfAccount)
            configure(dict, retained)
            return block(dict)
        } finally {
            retained.forEach { CFRelease(it) }
            if (dict != null) CFRelease(dict)
        }
    }

    private fun NSData.toUtf8String(): String {
        val len = length.toInt()
        if (len <= 0) return ""
        val bytes = ByteArray(len)
        bytes.usePinned { pinned ->
            memcpy(pinned.addressOf(0), this.bytes, length)
        }
        return bytes.decodeToString()
    }

    private companion object {
        const val SERVICE = "app.daylo.ai"
        const val ACCOUNT = "gemini_api_key"
    }
}
