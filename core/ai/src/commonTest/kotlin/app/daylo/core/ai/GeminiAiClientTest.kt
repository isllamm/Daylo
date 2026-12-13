package app.daylo.core.ai

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

class GeminiAiClientTest {
    private class FakeConfigRepo(initial: AiConfig) : AiConfigRepository {
        val state = MutableStateFlow(initial)
        override val config: Flow<AiConfig> = state
        override suspend fun setEnabled(enabled: Boolean) { state.value = state.value.copy(enabled = enabled) }
        override suspend fun saveApiKey(rawKey: String) = Unit
        override suspend fun clearApiKey() = Unit
        override suspend fun setModel(model: AiModel) { state.value = state.value.copy(model = model) }
        override suspend fun setScopeEnabled(scope: AiScope, enabled: Boolean) = Unit
    }

    private class FakeKeyStorage(var key: String? = "AIzaTestKey123456") : AiKeyStorage {
        override suspend fun readKey(): String? = key
        override suspend fun writeKey(key: String) { this.key = key }
        override suspend fun clearKey() { this.key = null }
    }

    private class FakeHttpTransport(var handler: () -> AiHttpOutcome) : AiHttpTransport {
        var lastUrl: String? = null
        var lastHeaders: Map<String, String> = emptyMap()
        var lastBody: String = ""

        override suspend fun postJson(
            url: String,
            headers: Map<String, String>,
            body: String,
            timeoutMillis: Long,
        ): AiHttpOutcome {
            lastUrl = url
            lastHeaders = headers
            lastBody = body
            return handler()
        }
    }

    @Test
    fun disabledOrMissingKeyFailsBeforeNetworkCall() = runTest {
        var called = false
        val transport = FakeHttpTransport {
            called = true
            AiHttpOutcome.Response(200, "{}")
        }
        val repo = FakeConfigRepo(AiConfig(enabled = false, hasApiKey = true))
        val keys = FakeKeyStorage("AIzaTestKey123456")
        val client = GeminiAiClient(repo, keys, transport)

        val request = AiRequest(AiModel.Hydrogen, "System", listOf(AiStep.UserInput(listOf(AiContentPart.Text("Hi")))))
        assertEquals(AiResult.Failure(AiError.Disabled), client.generate(request))
        assertFalse(called)

        repo.setEnabled(true)
        keys.key = null
        assertEquals(AiResult.Failure(AiError.MissingApiKey), client.generate(request))
        assertFalse(called)
    }

    @Test
    fun buildsStatelessInteractionsPayloadAndParsesStructuredResponse() = runTest {
        val repo = FakeConfigRepo(AiConfig(enabled = true, hasApiKey = true, model = AiModel.Hydrogen))
        val keys = FakeKeyStorage("AIzaSecret9999")
        val transport = FakeHttpTransport {
            AiHttpOutcome.Response(
                200,
                """
                {
                  "id": "int_1",
                  "status": "completed",
                  "steps": [
                    {"type": "thought", "signature": "sig_abc"},
                    {"type": "model_output", "content": [{"type": "text", "text": "{\"amount\":12500}"}]}
                  ]
                }
                """.trimIndent(),
            )
        }
        val client = GeminiAiClient(repo, keys, transport)
        val schema = buildJsonObject {
            put("type", "object")
        }
        val result = client.generate(
            AiRequest(
                model = AiModel.Hydrogen,
                systemInstruction = "Return JSON only.",
                steps = listOf(
                    AiStep.UserInput(
                        listOf(
                            AiContentPart.Text("Scan receipt"),
                            AiContentPart.JpegImage(byteArrayOf(1, 2, 3)),
                        ),
                    ),
                ),
                responseJsonSchema = schema,
                store = false,
            ),
        )

        val success = assertIs<AiResult.Success<AiResponse>>(result).value
        assertEquals("{\"amount\":12500}", success.text)
        assertEquals("int_1", success.interactionId)
        assertEquals(2, success.rawModelSteps.size)

        assertEquals(GeminiAiClient.INTERACTIONS_ENDPOINT, transport.lastUrl)
        assertEquals("AIzaSecret9999", transport.lastHeaders["x-goog-api-key"])
        assertEquals(GeminiAiClient.API_REVISION, transport.lastHeaders["Api-Revision"])

        val sent = Json.parseToJsonElement(transport.lastBody).jsonObject
        assertEquals("gemini-4-hydrogen", sent["model"]?.jsonPrimitive?.content)
        assertEquals("false", sent["store"]?.jsonPrimitive?.content)
        val genCfg = sent["generation_config"]!!.jsonObject
        assertEquals("low", genCfg["thinking_level"]?.jsonPrimitive?.content)
        assertNull(genCfg["temperature"])
        assertNull(genCfg["top_p"])
        assertNull(genCfg["top_k"])
        assertEquals("application/json", sent["response_format"]!!.jsonObject["mime_type"]?.jsonPrimitive?.content)
        val userContent = sent["input"]!!.jsonArray[0].jsonObject["content"]!!.jsonArray
        assertEquals("image/jpeg", userContent[1].jsonObject["mime_type"]?.jsonPrimitive?.content)
        assertEquals("AQID", userContent[1].jsonObject["data"]?.jsonPrimitive?.content)
    }

    @Test
    fun liteModelUsesMinimalThinkingLevelAndParsesToolCalls() = runTest {
        val repo = FakeConfigRepo(AiConfig(enabled = true, hasApiKey = true, model = AiModel.Lite))
        val transport = FakeHttpTransport {
            AiHttpOutcome.Response(
                200,
                """
                {
                  "id": "int_2",
                  "status": "requires_action",
                  "steps": [
                    {"type": "function_call", "id": "call_1", "name": "get_bills", "arguments": {"days": 7}}
                  ]
                }
                """.trimIndent(),
            )
        }
        val client = GeminiAiClient(repo, FakeKeyStorage(), transport)
        val tool = AiToolDeclaration(
            name = "get_bills",
            description = "Get upcoming bills",
            parameters = buildJsonObject { put("type", "object") },
        )
        val result = client.generate(
            AiRequest(
                model = AiModel.Lite,
                systemInstruction = "Use tools",
                steps = listOf(
                    AiStep.UserInput(listOf(AiContentPart.Text("Bills?"))),
                    AiStep.FunctionResult("call_0", "prev", "{}"),
                ),
                tools = listOf(tool),
            ),
        )

        val success = assertIs<AiResult.Success<AiResponse>>(result).value
        assertEquals(1, success.toolCalls.size)
        assertEquals("call_1", success.toolCalls[0].id)
        assertEquals("get_bills", success.toolCalls[0].name)
        assertEquals("7", success.toolCalls[0].arguments["days"]?.jsonPrimitive?.content)

        val sent = Json.parseToJsonElement(transport.lastBody).jsonObject
        assertEquals("minimal", sent["generation_config"]!!.jsonObject["thinking_level"]?.jsonPrimitive?.content)
        assertTrue(sent["tools"]!!.jsonArray.isNotEmpty())
        assertEquals("function_result", sent["input"]!!.jsonArray[1].jsonObject["type"]?.jsonPrimitive?.content)
    }

    @Test
    fun testConnectionWorksEvenWhileAiIsToggledOffAndMapsHttpErrors() = runTest {
        val repo = FakeConfigRepo(AiConfig(enabled = false, hasApiKey = true, model = AiModel.Hydrogen))
        var nextOutcome: AiHttpOutcome = AiHttpOutcome.Response(200, """{"output_text":"OK"}""")
        val client = GeminiAiClient(repo, FakeKeyStorage(), FakeHttpTransport { nextOutcome })

        assertEquals(AiResult.Success(Unit), client.testConnection())

        nextOutcome = AiHttpOutcome.Response(401, """{"error":{"message":"API key not valid"}}""")
        assertEquals(AiResult.Failure(AiError.InvalidApiKey), client.testConnection())

        nextOutcome = AiHttpOutcome.Response(429, """{"error":{"message":"Quota exceeded"}}""", retryAfterSeconds = 12)
        assertEquals(AiResult.Failure(AiError.RateLimited(12)), client.testConnection())

        nextOutcome = AiHttpOutcome.NetworkFailure(isTimeout = true)
        assertEquals(AiResult.Failure(AiError.Timeout), client.testConnection())

        nextOutcome = AiHttpOutcome.NetworkFailure(isTimeout = false)
        assertEquals(AiResult.Failure(AiError.Offline), client.testConnection())
    }
}
