package me.polynom.polycloud.auth

import me.polynom.polycloud.plugin.security.PathAuthenticationConfig
import me.polynom.polycloud.plugins.PluginRegistry
import me.polynom.polycloud.plugins.PluginsStartedEvent
import me.polynom.polycloud.plugins.beansOfType
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.context.event.EventListener
import org.springframework.stereotype.Service

/**
 * Bean that holds the logic to evaluate if paths should be authenticated.
 */
@Service
class RouteAuthenticationEvaluator(
    private val registry: PluginRegistry,
) {
    /** Logging. */
    private val logger: Logger = LoggerFactory.getLogger(javaClass)

    /** The trie that holds all authenticated paths. */
    @Volatile
    private var pathTrie: PathTrie = buildTrie()

    @EventListener(PluginsStartedEvent::class)
    fun pluginsStarted() {
        pathTrie = buildTrie()
    }

    private fun buildTrie(): PathTrie {
        val trie = PathTrie("root")
        var addedRoutes = 0
        registry.beansOfType<PathAuthenticationConfig>().forEach { config ->
            config.paths.forEach {
                trie.addPath(it.pathTemplate, it.authenticated)
                addedRoutes++
            }
        }

        logger.info("Added [{}] authenticated routes", addedRoutes)
        return trie
    }

    /**
     * Checks if a path is supposed to be authenticated.
     *
     * @param path  The path to check.
     * @return True, if the path is authenticated. False, if not.
     */
    fun isPathAuthenticated(path: String): Boolean = pathTrie.traverse(path)?.getIsAuthenticated() ?: false
}
