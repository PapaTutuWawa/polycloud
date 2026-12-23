rootProject.name = "polycloud"

pluginManagement {
    includeBuild("build-logic")
}

// Add submodules
include("core")

// Plugin types
include("pluginApi")
project(":pluginApi").projectDir = file("plugins/pluginApi")

// OIDC Plugin
include("authOidc")
project(":authOidc").projectDir = file("plugins/authOidc")

// Example auth plugin
include("stubAuth")
project(":stubAuth").projectDir = file("plugins/stubAuth")

// Files
include("files")
project(":files").projectDir = file("plugins/files")

// Calendar
include("calendar")
project(":calendar").projectDir = file("plugins/calendar")
// Plugins used by core's plugin loading tests
listOf("alpha", "beta", "provider", "consumer", "notes").forEach {
    val name = "testPlugin" + it.replaceFirstChar(Char::uppercase)
    include(name)
    project(":$name").projectDir = file("core/testPlugins/$it")
}
