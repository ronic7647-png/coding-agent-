package com.ronic7647.codingagent.plugins

import org.json.JSONArray
import org.json.JSONObject

object BuiltinPlugins {
    fun create(): List<AgentPlugin> = listOf(EchoPlugin(), JsonFormatterPlugin())
}

class EchoPlugin : AgentPlugin {
    override val id = "echo"
    override val name = "Echo"
    override val description = "Returns the supplied text."

    override fun execute(arguments: String): String {
        return arguments.ifBlank { "Usage: /echo <text>" }
    }
}

class JsonFormatterPlugin : AgentPlugin {
    override val id = "json-format"
    override val name = "JSON Formatter"
    override val description = "Formats a JSON object or array."

    override fun execute(arguments: String): String {
        val input = arguments.trim()
        return try {
            when {
                input.startsWith("{") -> JSONObject(input).toString(2)
                input.startsWith("[") -> JSONArray(input).toString(2)
                else -> "Usage: /json-format <JSON object or array>"
            }
        } catch (error: Exception) {
            "Invalid JSON: ${error.message}"
        }
    }
}
