package com.ronic7647.codingagent.plugins

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import dalvik.system.PathClassLoader
import java.io.File
import java.io.IOException
import java.util.ServiceLoader

class PluginManager(context: Context) {

    private val registry = PluginRegistry()
    private val classLoaders = mutableListOf<ClassLoader>()
    private val pluginDirectory = File(context.filesDir, "plugins").apply { mkdirs() }

    init {
        BuiltinPlugins.create().forEach(registry::register)
    }

    fun describePlugins(): String = registry.describe()

    fun execute(commandLine: String): String = registry.execute(commandLine)

    fun installPlugin(context: Context, uri: Uri): List<String> {
        val fileName = displayName(context, uri)
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .ifBlank { "plugin-${System.currentTimeMillis()}.jar" }
        val destination = File(pluginDirectory, fileName)
        val input = context.contentResolver.openInputStream(uri)
            ?: throw IOException("Could not open the selected plugin")
        input.use { source ->
            destination.outputStream().use { output -> source.copyTo(output) }
        }

        return try {
            loadPlugin(destination.absolutePath)
        } catch (error: Throwable) {
            destination.delete()
            throw error
        }
    }

    fun loadPlugin(path: String): List<String> {
        val classLoader = PathClassLoader(path, null, javaClass.classLoader)
        classLoaders.add(classLoader)
        val loaded = mutableListOf<String>()
        ServiceLoader.load(AgentPlugin::class.java, classLoader).forEach { plugin ->
            registry.register(plugin)
            loaded.add(plugin.id)
        }
        if (loaded.isEmpty()) {
            throw IOException("No AgentPlugin services found in $path")
        }
        return loaded
    }

    private fun displayName(context: Context, uri: Uri): String {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIndex >= 0 && cursor.moveToFirst()) {
                return cursor.getString(nameIndex)
            }
        }
        return "plugin-${System.currentTimeMillis()}.jar"
    }
}
