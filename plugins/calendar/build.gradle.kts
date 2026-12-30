plugins {
    id("me.polynom.plugin")
    alias(libs.plugins.kotlin.jpa)
}

polycloudPlugin {
    description = "Calendars and events"
}

dependencies {
    // Plugin types
    implementation(project(":pluginApi"))

    // Spring MVC
    compileOnly(libs.spring.boot.starter.webmvc)
    testImplementation(libs.spring.boot.starter.webmvc)

    // Data JPA
    compileOnly(libs.spring.boot.starter.data.jpa)
    testImplementation(libs.spring.boot.starter.data.jpa)
    implementation(libs.hypersistence.utils.hibernate)

    // Serialization
    implementation(libs.jackson.module.kotlin)
    implementation(libs.kotlin.reflect)

    // Mapstruct
    implementation(libs.mapstruct)
    kapt(libs.mapstruct.processor)

    // OpenAPI
    compileOnly(libs.springdoc.openapi.starter.webmvc.ui)

    // Testing
    testImplementation(libs.bundles.test)
    testImplementation(libs.bundles.spring.test)
}

tasks.withType<Test> {
    useJUnitPlatform()
}