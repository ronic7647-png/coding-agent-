package com.ronic7647.codingagent.plugins

interface AgentPlugin {
    val id: String
    val name: String
    val description: String

    fun execute(arguments: String): String
}
