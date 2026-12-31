# Plugin contract

Plugins implement the app's `AgentPlugin` interface:

```kotlin
package example

import com.ronic7647.codingagent.plugins.AgentPlugin

class HelloPlugin : AgentPlugin {
    override val id = "hello"
    override val name = "Hello"
    override val description = "Greets the user."

    override fun execute(arguments: String): String {
        return if (arguments.isBlank()) "Hello!" else "Hello, $arguments!"
    }
}
```

Plugin IDs must contain lowercase letters, digits, and hyphens. The `execute` method receives everything after the plugin command. For example, `/hello Android` passes `Android` as `arguments`.

Package the plugin as an Android-compatible DEX/JAR archive and include a Java service descriptor at:

```text
META-INF/services/com.ronic7647.codingagent.plugins.AgentPlugin
```

The descriptor contains the fully qualified implementation class name:

```text
example.HelloPlugin
```

Build the archive with the app's `AgentPlugin` interface on its compile classpath. Then tap **Add plugin** in the app and select the archive. The app copies it to app-private storage and loads it with `PathClassLoader`.

Only install trusted plugins. A plugin runs with the app's privileges and can perform any operation available to the app.
