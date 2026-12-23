plugins {
    id("me.polynom.plugin")
}

polycloudPlugin {
    id = "consumer"
    requires("provider")
}

dependencies {
    compileOnly(project(":testPluginProvider"))
}
