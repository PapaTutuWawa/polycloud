package me.polynom.polycloud.plugins

import org.pf4j.ClassLoadingStrategy
import org.pf4j.PluginClassLoader
import org.pf4j.PluginManager
import java.net.URL

// Types crossing the core/plugin boundary must always come from core, even if a plugin bundles them.
private val PLATFORM_PACKAGES =
    listOf(
        "kotlin.",
        "org.springframework.",
        "org.springdoc.",
        "io.swagger.",
        "jakarta.",
        "org.hibernate.",
        "tools.jackson.",
        "com.fasterxml.jackson.",
        "org.slf4j.",
        "me.polynom.polycloud.plugin.",
    )

// Lookup order: platform packages from core, own jars and lib/, exported packages of dependencies, core.
class PolycloudPluginClassLoader(
    private val pluginManager: PluginManager,
    private val descriptor: PolycloudPluginDescriptor,
    parent: ClassLoader,
) : PluginClassLoader(pluginManager, descriptor, parent, ClassLoadingStrategy.PDA) {
    override fun shouldDelegateToParent(className: String): Boolean =
        super.shouldDelegateToParent(className) || PLATFORM_PACKAGES.any { className.startsWith(it) }

    override fun loadClassFromDependencies(className: String): Class<*>? =
        descriptor.dependencies
            .asSequence()
            .mapNotNull { pluginManager.getPlugin(it.pluginId) }
            .filter { (it.descriptor as PolycloudPluginDescriptor).exportsClass(className) }
            .mapNotNull { (it.pluginClassLoader as? PolycloudPluginClassLoader)?.loadOwnClass(className) }
            .firstOrNull()

    override fun findResourceFromDependencies(name: String): URL? = null

    override fun findResourcesFromDependencies(name: String): Collection<URL> = emptyList()

    private fun loadOwnClass(className: String): Class<*>? =
        synchronized(getClassLoadingLock(className)) {
            findLoadedClass(className) ?: runCatching { findClass(className) }.getOrNull()
        }
}
