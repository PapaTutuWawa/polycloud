package me.polynom.polycloud.gradle

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.artifacts.component.ComponentIdentifier
import org.gradle.api.artifacts.component.ModuleComponentIdentifier
import org.gradle.api.artifacts.component.ProjectComponentIdentifier
import org.gradle.api.artifacts.result.ResolvedArtifactResult
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.FileSystemOperations
import org.gradle.api.provider.SetProperty
import org.gradle.api.tasks.Classpath
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import javax.inject.Inject

/**
 * Assembles a plugin bundle directory:
 *
 * ```
 * <id>/plugin.properties, plugin.json
 * <id>/<plugin>.jar + jars of the plugin's own subprojects (e.g. its exported api)
 * <id>/lib/<private external dependencies>
 * ```
 *
 * Everything core already ships at runtime (the platform) is left out.
 */
abstract class AssemblePluginBundle : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val descriptorDir: DirectoryProperty

    @get:InputFiles
    @get:Classpath
    abstract val pluginJar: ConfigurableFileCollection

    @get:InputFiles
    @get:Classpath
    abstract val runtimeFiles: ConfigurableFileCollection

    @get:InputFiles
    @get:Classpath
    abstract val platformFiles: ConfigurableFileCollection

    @get:Internal
    abstract val runtimeArtifacts: SetProperty<ResolvedArtifactResult>

    @get:Internal
    abstract val platformArtifacts: SetProperty<ResolvedArtifactResult>

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @get:Inject
    abstract val fs: FileSystemOperations

    @TaskAction
    fun assemble() {
        val platform = platformArtifacts.get().associate { key(it.id.componentIdentifier) to version(it.id.componentIdentifier) }

        val conflicts = mutableListOf<String>()
        val ownProjects = mutableListOf<ResolvedArtifactResult>()
        val privateLibs = mutableListOf<ResolvedArtifactResult>()
        for (artifact in runtimeArtifacts.get()) {
            val id = artifact.id.componentIdentifier
            val k = key(id)
            if (k in platform) {
                val provided = platform.getValue(k)
                if (provided != version(id)) conflicts += "$k:${version(id)} (core provides $provided)"
                continue
            }
            if (id is ProjectComponentIdentifier) ownProjects += artifact else privateLibs += artifact
        }
        if (conflicts.isNotEmpty()) {
            throw GradleException(
                "Plugin depends on platform libraries in a different version than core. " +
                    "Use compileOnly or align the version:\n  " + conflicts.joinToString("\n  "),
            )
        }

        fs.sync {
            into(outputDir)
            from(descriptorDir)
            from(pluginJar)
            from(ownProjects.map { it.file })
            into("lib") { from(privateLibs.map { it.file }) }
        }
    }

    private fun key(id: ComponentIdentifier): String =
        when (id) {
            is ModuleComponentIdentifier -> "${id.group}:${id.module}"
            is ProjectComponentIdentifier -> "project ${id.buildTreePath}"
            else -> id.displayName
        }

    private fun version(id: ComponentIdentifier): String? = (id as? ModuleComponentIdentifier)?.version
}
