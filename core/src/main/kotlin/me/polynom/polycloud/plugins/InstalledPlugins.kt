package me.polynom.polycloud.plugins

import org.pf4j.PluginState
import org.pf4j.PluginWrapper
import org.slf4j.LoggerFactory
import java.nio.file.Path

class InstalledPlugin(
    val id: String,
    val version: String,
    val entryClassName: String,
    val dependencies: List<String>,
    val classLoader: ClassLoader,
    val path: Path,
) {
    override fun toString() = "$id@$version"
}

class PluginLoadingException(
    message: String,
    cause: Throwable? = null,
) : RuntimeException(message, cause)

class InstalledPlugins private constructor(
    private val manager: PolycloudPluginManager?,
    val plugins: List<InstalledPlugin>,
) : AutoCloseable {
    override fun close() {
        manager?.stopPlugins()
        manager?.unloadPlugins()
    }

    companion object {
        private val logger = LoggerFactory.getLogger(InstalledPlugins::class.java)

        fun none() = InstalledPlugins(null, emptyList())

        @Suppress("TooGenericExceptionCaught")
        fun load(
            roots: List<Path>,
            coreVersion: String,
        ): InstalledPlugins {
            if (roots.isEmpty()) return none()

            val manager = PolycloudPluginManager(roots, coreVersion)
            try {
                manager.loadPlugins()
            } catch (e: RuntimeException) {
                manager.unloadPlugins()
                throw PluginLoadingException("Failed to load plugins from $roots: ${e.message}", e)
            }

            val broken = manager.plugins.filter { it.pluginState != PluginState.RESOLVED }
            if (broken.isNotEmpty()) {
                manager.unloadPlugins()
                throw PluginLoadingException(
                    "Plugins incompatible with core $coreVersion: " +
                        broken.joinToString { "${it.pluginId} (requires ${it.descriptor.requires})" },
                )
            }

            manager.startPlugins()
            val plugins = manager.startedPlugins.map(::installedPlugin)
            logger.info("Loaded plugins {}", plugins)
            return InstalledPlugins(manager, plugins)
        }

        private fun installedPlugin(wrapper: PluginWrapper) =
            InstalledPlugin(
                id = wrapper.pluginId,
                version = wrapper.descriptor.version,
                entryClassName = wrapper.descriptor.pluginClass,
                dependencies = wrapper.descriptor.dependencies.map { it.pluginId },
                classLoader = wrapper.pluginClassLoader,
                path = wrapper.pluginPath,
            )
    }
}
