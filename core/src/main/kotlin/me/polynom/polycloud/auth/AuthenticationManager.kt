package me.polynom.polycloud.auth

import me.polynom.polycloud.plugin.auth.PolycloudAuthPlugin
import me.polynom.polycloud.plugin.auth.dto.AuthVerificationResult
import me.polynom.polycloud.plugins.PluginRegistry
import me.polynom.polycloud.plugins.beansOfType
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

/**
 * Bean dealing with authentication checks.
 */
@Service
class AuthenticationManager(
    private val registry: PluginRegistry,
) {
    /** Logger. */
    private val logger = LoggerFactory.getLogger(javaClass)

    @Suppress("ReturnCount")
    fun authenticate(token: String): AuthVerificationResult? {
        val parts = token.split(" ")
        if (parts.size != 2) {
            logger.warn("Token is of wrong format. Expected 2 parts, got [{}]", parts.size)
            return null
        }

        val plugin =
            registry.beansOfType<PolycloudAuthPlugin>().find a@{
                // Exclude plugins that do not register a scheme.
                val scheme = it.getData().scheme ?: return@a false
                scheme == parts[0]
            }
        if (plugin == null) {
            return null
        }

        logger.debug("Chose [{}] as the authenticating plugin", plugin.javaClass.name)
        return plugin.verify(token)
    }
}
