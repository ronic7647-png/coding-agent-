package com.ronic7647.codingagent

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import com.ronic7647.codingagent.api.ChatMessage
import com.ronic7647.codingagent.api.DeepSeekApi
import com.ronic7647.codingagent.plugins.PluginManager
import com.ronic7647.codingagent.security.SecureApiKeyStore
import java.util.concurrent.Executors

class MainActivity : Activity() {

    private lateinit var apiKeyInput: EditText
    private lateinit var messageInput: EditText
    private lateinit var sendButton: Button
    private lateinit var statusText: TextView
    private lateinit var pluginsText: TextView
    private lateinit var messagesContainer: LinearLayout
    private lateinit var keyStore: SecureApiKeyStore
    private lateinit var pluginManager: PluginManager

    private val executor = Executors.newSingleThreadExecutor()
    private val conversation = mutableListOf<ChatMessage>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        apiKeyInput = findViewById(R.id.apiKeyInput)
        messageInput = findViewById(R.id.messageInput)
        sendButton = findViewById(R.id.sendButton)
        statusText = findViewById(R.id.statusText)
        pluginsText = findViewById(R.id.pluginsText)
        messagesContainer = findViewById(R.id.messagesContainer)
        val saveKeyButton = findViewById<Button>(R.id.saveKeyButton)
        val addPluginButton = findViewById<Button>(R.id.addPluginButton)

        keyStore = SecureApiKeyStore(this)
        pluginManager = PluginManager(this)

        saveKeyButton.setOnClickListener { saveApiKey() }
        addPluginButton.setOnClickListener { openPluginPicker() }
        sendButton.setOnClickListener { sendMessage() }

        updatePluginList()
        statusText.text = if (keyStore.load() == null) {
            "Enter your DeepSeek API key to start."
        } else {
            "DeepSeek API key saved on this device."
        }
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }

    @Deprecated("Use the activity result API in a future refactor")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != PLUGIN_PICKER_REQUEST || resultCode != RESULT_OK) return
        val uri = data?.data ?: return

        statusText.text = "Installing plugin..."
        executor.execute {
            try {
                val loaded = pluginManager.installPlugin(this@MainActivity, uri)
                runOnUiThread {
                    statusText.text = "Loaded plugins: ${loaded.joinToString()}"
                    updatePluginList()
                }
            } catch (error: Throwable) {
                runOnUiThread {
                    statusText.text = "Plugin installation failed: ${error.message ?: "unknown error"}"
                }
            }
        }
    }

    private fun saveApiKey() {
        val apiKey = apiKeyInput.text.toString().trim()
        if (apiKey.isEmpty()) {
            statusText.text = "API key cannot be empty."
            return
        }
        try {
            keyStore.save(apiKey)
            apiKeyInput.setText("")
            statusText.text = "DeepSeek API key saved securely."
        } catch (error: Exception) {
            statusText.text = "Could not save API key: ${error.message}"
        }
    }

    private fun sendMessage() {
        val text = messageInput.text.toString().trim()
        if (text.isEmpty()) return
        messageInput.setText("")

        if (text.startsWith("/")) {
            addMessage("Plugin", pluginManager.execute(text))
            updatePluginList()
            return
        }

        val apiKey = keyStore.load()
        if (apiKey.isNullOrBlank()) {
            statusText.text = "Save a DeepSeek API key first."
            return
        }

        conversation.add(ChatMessage("user", text))
        addMessage("You", text)
        statusText.text = "Waiting for DeepSeek..."
        sendButton.isEnabled = false
        val api = DeepSeekApi(apiKey)

        executor.execute {
            try {
                val reply = api.sendBlocking(conversation.toList())
                conversation.add(ChatMessage("assistant", reply))
                runOnUiThread {
                    addMessage("DeepSeek", reply)
                    statusText.text = "Ready."
                    sendButton.isEnabled = true
                }
            } catch (error: Exception) {
                runOnUiThread {
                    addMessage("Error", error.message ?: "Unknown error")
                    statusText.text = "Request failed."
                    sendButton.isEnabled = true
                }
            }
        }
    }

    private fun openPluginPicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(
                Intent.EXTRA_MIME_TYPES,
                arrayOf(
                    "application/java-archive",
                    "application/vnd.android.package-archive",
                    "application/octet-stream"
                )
            )
        }
        startActivityForResult(intent, PLUGIN_PICKER_REQUEST)
    }

    private fun updatePluginList() {
        pluginsText.text = "Plugins: ${pluginManager.describePlugins()}"
    }

    private fun addMessage(sender: String, content: String) {
        val messageView = TextView(this).apply {
            text = "$sender: $content"
            textSize = 16f
            setPadding(0, 8, 0, 8)
        }
        messagesContainer.addView(messageView)
    }

    companion object {
        private const val PLUGIN_PICKER_REQUEST = 1001
    }
}
