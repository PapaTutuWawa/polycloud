plugins {
    id("me.polynom.common")
}

dependencies {
    // Plugin types
    implementation(project(":pluginApi"))

    // Spring
    compileOnly(libs.spring.boot.starter)

    // JSON
    implementation(libs.jackson.module.kotlin)

    // OpenAPI
    compileOnly(libs.springdoc.openapi.starter.webmvc.ui)

    // JWT verification
    implementation(libs.java.jwt)
    implementation(libs.jwks.rsa)
}
