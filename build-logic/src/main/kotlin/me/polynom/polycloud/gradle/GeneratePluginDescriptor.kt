package me.polynom.polycloud.gradle

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import java.lang.classfile.Attributes
import java.lang.classfile.ClassFile
import java.util.Properties

private const val ENTRY_ANNOTATION = "Lme/polynom/polycloud/plugin/app/PolycloudPluginApplication;"

/**
 * Writes `plugin.properties` (read by PF4J) and `plugin.json` (read by Nix at evaluation time).
 */
abstract class GeneratePluginDescriptor : DefaultTask() {
    @get:Input
    abstract val pluginId: Property<String>

    @get:Input
    abstract val pluginVersion: Property<String>

    @get:Input
    @get:Optional
    abstract val pluginDescription: Property<String>

    @get:Input
    abstract val requiresCore: Property<String>

    @get:Input
    abstract val dependencies: ListProperty<String>

    @get:Input
    abstract val exports: ListProperty<String>

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val classes: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val entryClass = findEntryClass()
        val out = outputDir.get().asFile
        out.mkdirs()

        val properties = Properties()
        properties["plugin.id"] = pluginId.get()
        properties["plugin.class"] = entryClass
        properties["plugin.version"] = pluginVersion.get()
        properties["plugin.requires"] = requiresCore.get()
        properties["plugin.dependencies"] = dependencies.get().joinToString(",")
        properties["plugin.exports"] = exports.get().joinToString(",")
        pluginDescription.orNull?.let { properties["plugin.description"] = it }
        out.resolve("plugin.properties").writer().use { properties.store(it, null) }
        stripTimestamp(out.resolve("plugin.properties"))

        out.resolve("plugin.json").writeText(manifestJson(entryClass))
    }

    private fun findEntryClass(): String {
        val parser = ClassFile.of()
        val candidates =
            classes.asFileTree
                .matching { include("**/*.class") }
                .files
                .mapNotNull { file ->
                    val model = parser.parse(file.readBytes())
                    val annotated =
                        model
                            .findAttribute(Attributes.runtimeVisibleAnnotations())
                            .map { attr -> attr.annotations().any { it.className().stringValue() == ENTRY_ANNOTATION } }
                            .orElse(false)
                    if (annotated) model.thisClass().asInternalName().replace('/', '.') else null
                }
        return candidates.singleOrNull()
            ?: throw GradleException(
                "Plugin '${pluginId.get()}' needs exactly one @PolycloudPluginApplication class, found: $candidates",
            )
    }

    private fun manifestJson(entryClass: String): String {
        val deps =
            dependencies.get().joinToString(",") { entry ->
                val (idPart, range) = entry.split("@", limit = 2).let { it[0] to it.getOrNull(1) }
                val optional = idPart.endsWith("?")
                val rangeJson = range?.let { json(it) } ?: "null"
                """{"id":${json(idPart.removeSuffix("?"))},"optional":$optional,"version":$rangeJson}"""
            }
        val exportsJson = exports.get().joinToString(",") { json(it) }
        return """
            {
              "id": ${json(pluginId.get())},
              "version": ${json(pluginVersion.get())},
              "class": ${json(entryClass)},
              "requires": ${json(requiresCore.get())},
              "dependencies": [$deps],
              "exports": [$exportsJson]
            }
            """.trimIndent() + "\n"
    }

    private fun json(value: String) = "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

    // Properties.store always writes a date comment, which breaks reproducible builds.
    private fun stripTimestamp(file: java.io.File) {
        file.writeText(file.readLines().filterNot { it.startsWith("#") }.sorted().joinToString("\n", postfix = "\n"))
    }
}
