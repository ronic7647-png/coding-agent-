package com.ronic7647.codingagent.api

import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

class DeepSeekApi(
    private val apiKey: String,
    private val endpoint: String = DEFAULT_ENDPOINT,
    private val model: String = DEFAULT_MODEL
) {

    fun sendBlocking(messages: List<ChatMessage>): String {
        val connection = URL(endpoint).openConnection() as HttpURLConnection
        return try {
            connection.requestMethod = "POST"
            connection.connectTimeout = CONNECT_TIMEOUT_MS
            connection.readTimeout = READ_TIMEOUT_MS
            connection.doOutput = true
            connection.setRequestProperty("Authorization", "Bearer $apiKey")
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("Accept", "application/json")

            val requestBody = buildChatRequestBody(messages, model)
            connection.outputStream.use { output ->
                output.write(requestBody.toByteArray(Charsets.UTF_8))
            }

            val status = connection.responseCode
            val response = if (status in 200..299) {
                readStream(connection.inputStream)
            } else {
                readStream(connection.errorStream)
            }

            if (status !in 200..299) {
                throw IOException("DeepSeek API returned HTTP $status: ${errorMessage(response)}")
            }

            parseContent(response)
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        const val DEFAULT_ENDPOINT = "https://api.deepseek.com/v1/chat/completions"
        const val DEFAULT_MODEL = "deepseek-chat"
        private const val CONNECT_TIMEOUT_MS = 30_000
        private const val READ_TIMEOUT_MS = 60_000
    }
}

internal fun buildChatRequestBody(messages: List<ChatMessage>, model: String): String {
    val messageArray = JSONArray()
    messages.forEach { message ->
        messageArray.put(
            JSONObject()
                .put("role", message.role)
                .put("content", message.content)
        )
    }
    return JSONObject()
        .put("model", model)
        .put("messages", messageArray)
        .toString()
}

internal fun parseContent(responseBody: String): String {
    val choices = JSONObject(responseBody).getJSONArray("choices")
    if (choices.length() == 0) {
        throw IOException("DeepSeek API returned no choices")
    }
    return choices.getJSONObject(0)
        .getJSONObject("message")
        .getString("content")
}

private fun errorMessage(responseBody: String): String {
    if (responseBody.isBlank()) return "empty response"
    return try {
        JSONObject(responseBody)
            .getJSONObject("error")
            .optString("message", responseBody)
    } catch (_: Exception) {
        responseBody
    }
}

private fun readStream(stream: InputStream?): String {
    return stream?.bufferedReader()?.use { it.readText() } ?: ""
}
