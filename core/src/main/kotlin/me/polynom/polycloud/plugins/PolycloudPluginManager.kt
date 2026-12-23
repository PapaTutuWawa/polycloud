package me.polynom.polycloud.plugins

import org.pf4j.BasePluginRepository
import org.pf4j.DefaultPluginManager
import org.pf4j.Plugin
import org.pf4j.PluginDescriptor
import org.pf4j.PluginDescriptorFinder
import org.pf4j.PluginFactory
import org.pf4j.PluginLoader
import org.pf4j.PluginRepository
import org.pf4j.PluginStatusProvider
import org.pf4j.util.AndFileFilter
import org.pf4j.util.DirectoryFileFilter
import org.pf4j.util.HiddenFilter
import org.pf4j.util.NotFileFilter
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.extension
import kotlin.io.path.isRegularFile
import kotlin.io.path.listDirectoryEntries

// Every bundle directory is enabled. Spring drives the plugin lifecycle, so PF4J gets an empty Plugin.
class PolycloudPluginManager(
    roots: List<Path>,
    coreVersion: String,
) : DefaultPluginManager(roots) {
    init {
        systemVersion = coreVersion
        isExactVersionAllowed = true
    }

    override fun createPluginDescriptorFinder(): PluginDescriptorFinder = PolycloudPluginDescriptorFinder()

    override fun createPluginRepository(): PluginRepository =
        BasePluginRepository(pluginsRoots, AndFileFilter(DirectoryFileFilter(), NotFileFilter(HiddenFilter())))

    override fun createPluginLoader(): PluginLoader = BundlePluginLoader()

    override fun createPluginFactory(): PluginFactory = PluginFactory { Plugin() }

    override fun createPluginStatusProvider(): PluginStatusProvider = AlwaysEnabled

    private inner class BundlePluginLoader : PluginLoader {
        override fun isApplicable(pluginPath: Path) = Files.isDirectory(pluginPath)

        override fun loadPlugin(
            pluginPath: Path,
            pluginDescriptor: PluginDescriptor,
        ): ClassLoader {
            val loader =
                PolycloudPluginClassLoader(
                    this@PolycloudPluginManager,
                    pluginDescriptor as PolycloudPluginDescriptor,
                    PolycloudPluginManager::class.java.classLoader,
                )
            (jars(pluginPath) + jars(pluginPath.resolve("lib"))).forEach { loader.addFile(it.toFile()) }
            return loader
        }

        private fun jars(dir: Path): List<Path> =
            if (Files.isDirectory(dir)) {
                dir.listDirectoryEntries().filter { it.isRegularFile() && it.extension == "jar" }.sorted()
            } else {
                emptyList()
            }
    }

    private object AlwaysEnabled : PluginStatusProvider {
        override fun isPluginDisabled(pluginId: String) = false

        override fun disablePlugin(pluginId: String) = throw UnsupportedOperationException("Plugins are disabled by removing their bundle")

        override fun enablePlugin(pluginId: String) = Unit
    }
}
