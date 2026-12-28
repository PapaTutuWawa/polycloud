import org.springframework.boot.gradle.tasks.run.BootRun

plugins {
    id("me.polynom.common")
    alias(libs.plugins.spring.boot)
}

dependencies {
    // Externalised type definitions
    implementation(project(":pluginApi"))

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

// Plugins loaded by bootRun, e.g. -Ppolycloud.devPlugins=stubAuth,files,calendar,authOidc
val devPlugins =
    providers
        .gradleProperty("polycloud.devPlugins")
        .orElse("stubAuth,files,calendar")
        .map { ids -> ids.split(",").map(String::trim).filter(String::isNotEmpty) }

val devPluginsDir = layout.buildDirectory.dir("dev-plugins")

val syncDevPlugins =
    tasks.register<Sync>("syncDevPlugins") {
        description = "Collects the plugin bundles loaded by bootRun"
        into(devPluginsDir)
        devPlugins.get().forEach { id ->
            dependsOn(":$id:pluginBundle")
            from(rootProject.layout.projectDirectory.dir("plugins/$id/build/polycloud-plugin/$id")) { into(id) }
        }
    }

tasks.withType<BootRun> {
    dependsOn(syncDevPlugins)
    // Enable custom profiles while running locally
    systemProperty("spring.profiles.active", "dev,papatutuwawa,ostylk")
    systemProperty("polycloud.plugins.dir", devPluginsDir.get().asFile.absolutePath)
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
