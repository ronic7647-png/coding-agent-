package com.ronic7647.codingagent.plugins

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PluginRegistryTest {

    private val registry = PluginRegistry().apply {
        BuiltinPlugins.create().forEach(::register)
    }

    @Test
    fun echoPluginReturnsArguments() {
        assertEquals("hello", registry.execute("/echo hello"))
    }

    @Test
    fun jsonFormatterPrettifiesJson() {
        val result = registry.execute("/json-format {\"b\":1,\"a\":2}")
        val json = JSONObject(result)

        assertTrue(result.contains("\n"))
        assertEquals(2, json.getInt("a"))
        assertEquals(1, json.getInt("b"))
    }

    @Test
    fun unknownPluginListsAvailablePlugins() {
        val result = registry.execute("/missing")

        assertTrue(result.contains("echo"))
        assertTrue(result.contains("json-format"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun invalidPluginIdIsRejected() {
        registry.register(
            object : AgentPlugin {
                override val id = "Invalid_ID"
                override val name = "Invalid"
                override val description = "Invalid plugin id"
                override fun execute(arguments: String) = arguments
            }
        )
    }
}
