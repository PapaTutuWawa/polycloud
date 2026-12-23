plugins {
    id("me.polynom.plugin")
}

polycloudPlugin {
    description = "OpenID Connect authentication"
}

dependencies {
    implementation(libs.java.jwt)
    implementation(libs.jwks.rsa)
}
