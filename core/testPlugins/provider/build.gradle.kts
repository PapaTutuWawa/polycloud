plugins {
    id("me.polynom.plugin")
}

polycloudPlugin {
    id = "provider"
    exports("me.polynom.polycloud.testplugins.provider.api")
}

dependencies {
    implementation("org.jsoup:jsoup:1.18.1")
}
