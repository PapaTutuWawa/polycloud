import org.springframework.boot.gradle.tasks.run.BootRun

plugins {
    id("me.polynom.common")
    alias(libs.plugins.spring.boot)
}

dependencies {
    // Externalised type definitions
    implementation(project(":pluginApi"))

    // Add all first-party plugins only while developing.
    developmentOnly(project(":authOidc"))
    developmentOnly(project(":files"))
    developmentOnly(project(":stubAuth"))
    developmentOnly(project(":calendar"))

    // SpringBoot
    implementation(libs.spring.boot.starter.webmvc)
    implementation(libs.spring.boot.starter.validation)
    implementation(libs.spring.boot.starter.data.jpa)
    implementation(libs.spring.boot.starter.actuator)

    // JSON
    implementation(libs.jackson.module.kotlin)
    implementation(libs.kotlin.reflect)

    // Allow generating OpenAPI specs
    implementation(libs.springdoc.openapi.starter.webmvc.ui)

    // Database driver
    runtimeOnly(libs.postgresql)

    // Plugin loading
    implementation(libs.pf4j)

    // JWT
    implementation(libs.java.jwt)

    // Testing
    testImplementation(libs.bundles.test)
    testImplementation(libs.spring.boot.starter.webmvc.test)
    testImplementation(libs.spring.boot.testcontainers)
    testImplementation(libs.testcontainers)
    testImplementation(libs.testcontainers.junit)
    testImplementation(libs.testcontainers.postgresql)
}

tasks.withType<BootRun> {
    // Enable custom profiles while running locally
    systemProperty("spring.profiles.active", "dev,papatutuwawa,ostylk")
}
springBoot {
    buildInfo {
        excludes.set(setOf("time"))
    }
}

val testPlugins = listOf("alpha", "beta", "provider", "consumer", "notes")

tasks.withType<Test>().configureEach {
    testPlugins.forEach { id ->
        dependsOn(":testPlugin${id.replaceFirstChar(Char::uppercase)}:pluginBundle")
        systemProperty(
            "polycloud.test-plugin.$id",
            layout.projectDirectory.dir("testPlugins/$id/build/polycloud-plugin/$id").asFile.absolutePath,
        )
    }
}
