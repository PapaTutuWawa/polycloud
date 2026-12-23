package me.polynom.polycloud.plugins

import me.polynom.polycloud.plugin.app.PluginExport
import org.slf4j.LoggerFactory
import org.springframework.context.ApplicationContext
import org.springframework.context.ApplicationEvent
import org.springframework.context.SmartLifecycle
import org.springframework.context.annotation.AnnotationConfigApplicationContext
import org.springframework.stereotype.Component

class PluginContext(
    val plugin: InstalledPlugin,
    val context: AnnotationConfigApplicationContext,
)

class PluginsStartedEvent(
    source: Any,
    val contexts: List<PluginContext>,
) : ApplicationEvent(source)

/**
 * Runs every installed plugin in its own child context of the core context.
 */
@Component
class PluginContexts(
    private val installed: InstalledPlugins,
    private val core: ApplicationContext,
    private val registry: PluginRegistry,
) : SmartLifecycle {
    private val logger = LoggerFactory.getLogger(javaClass)

    @Volatile
    private var running = false

    private val started = mutableListOf<PluginContext>()

    val contexts: List<PluginContext>
        get() = started.toList()

    // Before the web server, so plugin endpoints exist once requests come in.
    override fun getPhase() = SmartLifecycle.DEFAULT_PHASE - PHASE_OFFSET

    override fun isRunning() = running

    @Suppress("TooGenericExceptionCaught")
    override fun start() {
        for (plugin in installed.plugins) {
            try {
                started += startPlugin(plugin)
            } catch (e: Exception) {
                stop()
                throw PluginLoadingException("Plugin ${plugin.id} failed to start: ${e.message}", e)
            }
        }
        running = true
        registry.update(started.map { it.context })
        core.publishEvent(PluginsStartedEvent(this, contexts))
    }

    override fun stop() {
        started.asReversed().forEach { it.context.close() }
        started.clear()
        registry.update(emptyList())
        running = false
    }

    private fun startPlugin(plugin: InstalledPlugin): PluginContext {
        val context = AnnotationConfigApplicationContext()
        context.id = "plugin:${plugin.id}"
        context.displayName = "Polycloud plugin ${plugin.id}"
        context.parent = core
        context.classLoader = plugin.classLoader
        exportsFor(plugin).forEach { (name, bean) -> context.beanFactory.registerSingleton(name, bean) }
        context.register(plugin.classLoader.loadClass(plugin.entryClassName))

        withContextClassLoader(plugin.classLoader) { context.refresh() }
        logger.info("Started plugin {}", plugin)
        return PluginContext(plugin, context)
    }

    private fun exportsFor(plugin: InstalledPlugin): Map<String, Any> =
        started
            .filter { it.plugin.id in plugin.dependencies }
            .flatMap { dependency ->
                dependency.context.getBeansWithAnnotation(PluginExport::class.java).map { (name, bean) ->
                    "${dependency.plugin.id}.$name" to bean
                }
            }.toMap()

    private companion object {
        const val PHASE_OFFSET = 4096
    }
}

internal fun <T> withContextClassLoader(
    classLoader: ClassLoader,
    block: () -> T,
): T {
    val thread = Thread.currentThread()
    val previous = thread.contextClassLoader
    thread.contextClassLoader = classLoader
    try {
        return block()
    } finally {
        thread.contextClassLoader = previous
    }
}
