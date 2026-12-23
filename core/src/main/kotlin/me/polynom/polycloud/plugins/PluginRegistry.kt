package me.polynom.polycloud.plugins

import org.springframework.context.ApplicationContext
import org.springframework.stereotype.Component
import java.util.concurrent.ConcurrentHashMap

/**
 * Beans of a type across core and all started plugins, core first and plugins in dependency order.
 */
@Component
class PluginRegistry(
    private val core: ApplicationContext,
) {
    @Volatile
    private var plugins: List<ApplicationContext> = emptyList()

    private val cache = ConcurrentHashMap<Class<*>, List<*>>()

    internal fun update(contexts: List<ApplicationContext>) {
        plugins = contexts
        cache.clear()
    }

    @Suppress("UNCHECKED_CAST")
    fun <T : Any> beansOfType(type: Class<T>): List<T> =
        cache.computeIfAbsent(type) {
            (listOf(core) + plugins).flatMap { it.getBeansOfType(type).values }
        } as List<T>
}

inline fun <reified T : Any> PluginRegistry.beansOfType(): List<T> = beansOfType(T::class.java)
