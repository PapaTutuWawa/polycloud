plugins {
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.kapt) apply false
    alias(libs.plugins.kotlin.spring) apply false
    alias(libs.plugins.kotlin.jpa) apply false
    alias(libs.plugins.spring.boot) apply false
    alias(libs.plugins.spring.bom) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.spotless) apply false
}

tasks.register("run-core") {
    description = "Runs the core service"
    dependsOn(project(":core").tasks.named("bootRun"))
}

tasks.register("jar") {
    description = "Packages each subproject into a jar file"
    subprojects.forEach {
        dependsOn(it.tasks.named("jar"))
    }
}

val pluginsDir = layout.projectDirectory.dir("plugins").asFile
val pluginProjects =
    provider { subprojects.filter { it.plugins.hasPlugin("me.polynom.plugin") && it.projectDir.parentFile == pluginsDir } }

tasks.register("pluginBundles") {
    group = "polycloud"
    description = "Assembles every plugin into its bundle directory"
    dependsOn(pluginProjects.map { projects -> projects.map { "${it.path}:pluginBundle" } })
}

val nixManifestDir = layout.projectDirectory.dir("nix/packages/polycloud/manifests")

@Suppress("UNCHECKED_CAST")
fun Project.pluginId() = (extra["polycloudPluginId"] as Provider<String>).get()

fun Project.pluginManifest() = layout.buildDirectory.file("polycloud-plugin-descriptor/plugin.json")

tasks.register<Sync>("nixManifests") {
    group = "polycloud"
    description = "Copies every plugin's plugin.json to the Nix package for evaluation-time dependency resolution"
    into(nixManifestDir)
    pluginProjects.get().forEach { p ->
        dependsOn("${p.path}:generatePluginDescriptor")
        from(p.pluginManifest()) { rename { "${p.pluginId()}.json" } }
    }
}

tasks.register("nixManifestsCheck") {
    group = "verification"
    description = "Fails if the committed Nix plugin manifests are out of date"
    dependsOn(pluginProjects.map { projects -> projects.map { "${it.path}:generatePluginDescriptor" } })
    doLast {
        val stale =
            pluginProjects.get().filter { p ->
                val generated = p.pluginManifest().get().asFile
                val committed = nixManifestDir.file("${p.pluginId()}.json").asFile
                !committed.exists() || committed.readText() != generated.readText()
            }
        if (stale.isNotEmpty()) {
            throw GradleException("Nix plugin manifests are stale for ${stale.map { it.path }}. Run ./gradlew nixManifests")
        }
    }
}

tasks.register("lint") {
    description = "Runs the linter and formatter on all projects"
    subprojects.forEach {
        dependsOn(it.tasks.named("spotlessApply"))
        dependsOn(it.tasks.named("detekt"))
    }
}

tasks.register("ci") {
    description = "Runs the linter and formatting checks on all projects without modifying files"
    subprojects.forEach {
        dependsOn(it.tasks.named("spotlessCheck"))
        dependsOn(it.tasks.named("detekt"))
        dependsOn(it.tasks.named("test"))
    }
    dependsOn("nixManifestsCheck")
    dependsOn(":core:jreModulesCheck")
}
