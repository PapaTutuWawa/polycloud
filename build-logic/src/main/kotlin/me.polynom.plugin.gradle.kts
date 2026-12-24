import me.polynom.polycloud.gradle.AssemblePluginBundle
import me.polynom.polycloud.gradle.GeneratePluginDescriptor
import me.polynom.polycloud.gradle.PolycloudPluginExtension

plugins {
    id("me.polynom.common")
}

val polycloudPlugin = extensions.create<PolycloudPluginExtension>("polycloudPlugin")
polycloudPlugin.id.convention(project.name)
// The semver expressions PF4J uses cannot contain pre-release versions such as -SNAPSHOT.
polycloudPlugin.requiresCore.convention(provider { project.version.toString().substringBefore('-') })
extra["polycloudPluginId"] = polycloudPlugin.id

val libs = the<VersionCatalogsExtension>().named("libs")
val platformLibraries =
    listOf(
        "spring-boot-starter-webmvc",
        "spring-boot-starter-validation",
        "spring-boot-starter-data-jpa",
        "springdoc-openapi-starter-webmvc-ui",
        "jackson-module-kotlin",
        "kotlin-reflect",
    )

dependencies {
    "compileOnly"(project(":pluginApi"))
    "testImplementation"(project(":pluginApi"))
    for (alias in platformLibraries) {
        "compileOnly"(libs.findLibrary(alias).get())
        "testImplementation"(libs.findLibrary(alias).get())
    }
}

val runtimeClasspath = configurations.named("runtimeClasspath")

// Resolves exactly what core ships at runtime, so it can be left out of the bundle.
val platformRuntime =
    configurations.create("polycloudPlatformRuntime") {
        isCanBeConsumed = false
        isCanBeResolved = true
        attributes {
            attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
            attribute(Category.CATEGORY_ATTRIBUTE, objects.named(Category.LIBRARY))
            attribute(LibraryElements.LIBRARY_ELEMENTS_ATTRIBUTE, objects.named(LibraryElements.JAR))
            attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(Bundling.EXTERNAL))
            attribute(TargetJvmEnvironment.TARGET_JVM_ENVIRONMENT_ATTRIBUTE, objects.named(TargetJvmEnvironment.STANDARD_JVM))
        }
    }
dependencies { platformRuntime(project(":core")) }

val generatePluginDescriptor =
    tasks.register<GeneratePluginDescriptor>("generatePluginDescriptor") {
        pluginId.set(polycloudPlugin.id)
        pluginVersion.set(provider { project.version.toString() })
        pluginDescription.set(polycloudPlugin.description)
        requiresCore.set(polycloudPlugin.requiresCore)
        dependencies.set(polycloudPlugin.dependencies)
        exports.set(polycloudPlugin.exports)
        classes.from(sourceSets["main"].output.classesDirs)
        outputDir.set(layout.buildDirectory.dir("polycloud-plugin-descriptor"))
    }

tasks.register<AssemblePluginBundle>("pluginBundle") {
    group = "polycloud"
    description = "Assembles the plugin into a loadable plugin bundle directory"
    descriptorDir.set(generatePluginDescriptor.flatMap { it.outputDir })
    pluginJar.from(tasks.named("jar"))
    runtimeFiles.from(runtimeClasspath)
    platformFiles.from(platformRuntime)
    runtimeArtifacts.set(runtimeClasspath.flatMap { it.incoming.artifacts.resolvedArtifacts })
    platformArtifacts.set(platformRuntime.incoming.artifacts.resolvedArtifacts)
    outputDir.set(polycloudPlugin.id.flatMap { layout.buildDirectory.dir("polycloud-plugin/$it") })
}
