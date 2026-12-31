package com.ronic7647.codingagent.plugins

class PluginRegistry {

    private val plugins = linkedMapOf<String, AgentPlugin>()

    @Synchronized
    fun register(plugin: AgentPlugin) {
        require(plugin.id.matches(PLUGIN_ID_PATTERN)) {
            "Plugin id must contain lowercase letters, digits, and hyphens"
        }
        plugins[plugin.id] = plugin
    }

    @Synchronized
    fun ids(): List<String> = plugins.keys.toList()

    @Synchronized
    fun describe(): String {
        if (plugins.isEmpty()) return "none"
        return plugins.values.joinToString { "${it.id} (${it.name})" }
    }

    @Synchronized
    fun execute(commandLine: String): String {
        val parts = commandLine.trim().removePrefix("/").split(WHITESPACE, limit = 2)
        val id = parts[0]
        val plugin = plugins[id]
            ?: return "Unknown plugin '/$id'. Available: ${plugins.keys.joinToString()}"
        val arguments = parts.getOrElse(1) { "" }
        return try {
            plugin.execute(arguments)
        } catch (error: Exception) {
            "Plugin '/$id' failed: ${error.message ?: "unknown error"}"
        }
    }

    companion object {
        private val PLUGIN_ID_PATTERN = Regex("[a-z0-9][a-z0-9-]*")
        private val WHITESPACE = Regex("\\s+")
    }
}
