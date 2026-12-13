package app.daylo.core.ai.ios

import app.daylo.core.ai.AiHttpOutcome
import app.daylo.core.ai.AiHttpTransport
import kotlin.coroutines.resume
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSData
import platform.Foundation.NSHTTPURLResponse
import platform.Foundation.NSMutableURLRequest
import platform.Foundation.NSURL
import platform.Foundation.NSURLRequestReloadIgnoringLocalCacheData
import platform.Foundation.NSURLSession
import platform.Foundation.NSURLErrorTimedOut
import platform.Foundation.create
import platform.Foundation.dataTaskWithRequest
import platform.Foundation.setHTTPBody
import platform.Foundation.setHTTPMethod
import platform.Foundation.setValue
import platform.posix.memcpy

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal class IosAiHttpTransport : AiHttpTransport {
    override suspend fun postJson(
        url: String,
        headers: Map<String, String>,
        body: String,
        timeoutMillis: Long,
    ): AiHttpOutcome {
        val nsUrl = NSURL(string = url)
        val timeoutSec = (timeoutMillis.coerceIn(5_000L, 120_000L)).toDouble() / 1000.0
        val request = NSMutableURLRequest(nsUrl, NSURLRequestReloadIgnoringLocalCacheData, timeoutSec).apply {
            setHTTPMethod("POST")
            headers.forEach { (key, value) -> setValue(value, forHTTPHeaderField = key) }
            val bodyBytes = body.encodeToByteArray()
            val data = if (bodyBytes.isEmpty()) {
                NSData()
            } else {
                bodyBytes.usePinned { pinned ->
                    NSData.create(bytes = pinned.addressOf(0), length = bodyBytes.size.convert())
                }
            }
            setHTTPBody(data)
        }

        return suspendCancellableCoroutine { continuation ->
            val task = NSURLSession.sharedSession.dataTaskWithRequest(request) { data, response, error ->
                if (!continuation.isActive) return@dataTaskWithRequest
                if (error != null) {
                    val isTimeout = error.code == NSURLErrorTimedOut
                    continuation.resume(AiHttpOutcome.NetworkFailure(isTimeout = isTimeout, detail = error.localizedDescription))
                    return@dataTaskWithRequest
                }
                val http = response as? NSHTTPURLResponse
                if (http == null) {
                    continuation.resume(AiHttpOutcome.NetworkFailure(isTimeout = false, detail = "Missing HTTP response"))
                    return@dataTaskWithRequest
                }
                val statusCode = http.statusCode.toInt()
                val retryAfter = http.allHeaderFields.entries
                    .firstOrNull { (k, _) -> k?.toString()?.equals("Retry-After", ignoreCase = true) == true }
                    ?.value?.toString()?.trim()?.toIntOrNull()
                val text = data?.toUtf8String().orEmpty()
                continuation.resume(AiHttpOutcome.Response(statusCode = statusCode, body = text, retryAfterSeconds = retryAfter))
            }
            continuation.invokeOnCancellation { task.cancel() }
            task.resume()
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
}
