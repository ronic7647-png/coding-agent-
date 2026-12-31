-keep class com.ronic7647.codingagent.plugins.AgentPlugin { *; }
-keepclassmembers class * implements com.ronic7647.codingagent.plugins.AgentPlugin {
    public <init>();
}
