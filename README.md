# Coding Agent

A native Android coding-assistant app powered by the DeepSeek chat-completions API.

## Features

- Chat with DeepSeek using the `deepseek-chat` model.
- Store the DeepSeek API key with Android Keystore AES/GCM encryption.
- Run slash-command plugins without leaving the app.
- Built-in `/echo` and `/json-format` plugins.
- Install external Android plugin archives with the **Add plugin** button.

## Build

Use JDK 17 and Android SDK 35.

```bash
./gradlew testDebugUnitTest assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

## Use

1. Install the debug APK on an Android device or emulator.
2. Enter a DeepSeek API key and tap **Save key**.
3. Send a coding question, or try a plugin command:

```text
/echo hello
/json-format {"b":1,"a":2}
```

The API key is stored in app-private encrypted preferences. It is not written to source control or logs.

## Plugins

External plugins implement `AgentPlugin` and are discovered through Java `ServiceLoader`. See [docs/PLUGINS.md](docs/PLUGINS.md) for the plugin contract and a complete example.

Only install plugins from sources you trust. External plugins execute code inside the app process.
