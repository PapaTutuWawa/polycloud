package me.polynom.polycloud.gradle

import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property

abstract class PolycloudPluginExtension {
    abstract val id: Property<String>
    abstract val description: Property<String>

    /** Semver expression of core versions this plugin works with. */
    abstract val requiresCore: Property<String>

    /** PF4J dependency entries, e.g. `files` or `files?@>=0.1.0`. */
    abstract val dependencies: ListProperty<String>

    /** Packages that dependent plugins may load from this plugin. */
    abstract val exports: ListProperty<String>

    fun requires(
        pluginId: String,
        versionRange: String? = null,
    ) {
        dependencies.add(dependencyEntry(pluginId, versionRange, optional = false))
    }

    fun optional(
        pluginId: String,
        versionRange: String? = null,
    ) {
        dependencies.add(dependencyEntry(pluginId, versionRange, optional = true))
    }

    fun exports(vararg packages: String) {
        exports.addAll(packages.toList())
    }

    private fun dependencyEntry(
        pluginId: String,
        versionRange: String?,
        optional: Boolean,
    ): String {
        val id = if (optional) "$pluginId?" else pluginId
        return if (versionRange == null) id else "$id@$versionRange"
    }
}
