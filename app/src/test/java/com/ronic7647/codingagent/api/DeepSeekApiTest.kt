package com.ronic7647.codingagent.api

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException

class DeepSeekApiTest {

    @Test
    fun buildChatRequestBodyIncludesModelAndMessages() {
        val body = JSONObject(
            buildChatRequestBody(
                listOf(
                    ChatMessage("system", "You are a coding assistant"),
                    ChatMessage("user", "Hello")
                ),
                "deepseek-chat"
            )
        )

        assertEquals("deepseek-chat", body.getString("model"))
        val messages = body.getJSONArray("messages")
        assertEquals(2, messages.length())
        assertEquals("user", messages.getJSONObject(1).getString("role"))
        assertEquals("Hello", messages.getJSONObject(1).getString("content"))
    }

    @Test
    fun parseContentReadsFirstChoice() {
        val response = """
            {
              "choices": [
                {
                  "message": {
                    "role": "assistant",
                    "content": "Hello from DeepSeek"
                  }
                }
              ]
            }
        """.trimIndent()

        assertEquals("Hello from DeepSeek", parseContent(response))
    }

    @Test(expected = IOException::class)
    fun parseContentRejectsEmptyChoices() {
        parseContent("{\"choices\":[]}")
    }
}
