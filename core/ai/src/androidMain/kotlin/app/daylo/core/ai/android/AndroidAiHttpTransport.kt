package app.daylo.core.ai.android

import app.daylo.core.ai.AiHttpOutcome
import app.daylo.core.ai.AiHttpTransport
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URI
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class AndroidAiHttpTransport : AiHttpTransport {
    override suspend fun postJson(
        url: String,
        headers: Map<String, String>,
        body: String,
        timeoutMillis: Long,
    ): AiHttpOutcome = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            val bodyBytes = body.toByteArray(Charsets.UTF_8)
            connection = (URI.create(url).toURL().openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                useCaches = false
                connectTimeout = 20_000
                readTimeout = timeoutMillis.coerceIn(5_000L, 120_000L).toInt()
                setFixedLengthStreamingMode(bodyBytes.size)
                headers.forEach { (key, value) -> setRequestProperty(key, value) }
            }
            connection.outputStream.use { out ->
                out.write(bodyBytes)
                out.flush()
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val retryAfter = connection.getHeaderField("Retry-After")?.trim()?.toIntOrNull()
            AiHttpOutcome.Response(statusCode = code, body = text, retryAfterSeconds = retryAfter)
        } catch (e: SocketTimeoutException) {
            AiHttpOutcome.NetworkFailure(isTimeout = true, detail = e.message)
        } catch (e: IOException) {
            AiHttpOutcome.NetworkFailure(isTimeout = false, detail = e.message)
        } finally {
            connection?.disconnect()
        }
    }
}
