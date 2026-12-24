package me.polynom.polycloud.api

import io.swagger.v3.oas.annotations.security.SecurityRequirement
import me.polynom.polycloud.api.dto.AuthMechanismDto
import me.polynom.polycloud.api.dto.AuthMechanismsDto
import me.polynom.polycloud.api.dto.EnabledAppDto
import me.polynom.polycloud.api.dto.EnabledAppsDto
import me.polynom.polycloud.api.dto.HealthDto
import me.polynom.polycloud.auth.jwt.JwtAuthPlugin
import me.polynom.polycloud.plugin.app.PolycloudPlugin
import me.polynom.polycloud.plugin.auth.PolycloudAuthPlugin
import me.polynom.polycloud.plugins.PluginRegistry
import me.polynom.polycloud.plugins.beansOfType
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/**
 * RestController that provides core-specific APIs.
 */
@RestController
@RequestMapping("/api/v1")
class CoreApiController(
    private val registry: PluginRegistry,
) {
    /**
     * Endpoint that indicates that the server is up.
     */
    @GetMapping("/public/health", produces = ["application/json"])
    fun health() =
        HealthDto(
            status = "OK",
        )

    @GetMapping("/public/auth/mechanisms")
    fun authMechanisms() =
        AuthMechanismsDto(
            mechanisms =
                registry
                    .beansOfType<PolycloudAuthPlugin>()
                    .filter {
                        // Exclude the middleware auth
                        it !is JwtAuthPlugin
                    }.map {
                        val data = it.getData()
                        AuthMechanismDto(
                            id = it.javaClass.name,
                            displayName = data.displayName,
                            data = data.data,
                        )
                    },
        )

    @GetMapping("/apps")
    @SecurityRequirement(name = "jwt")
    fun apps() =
        EnabledAppsDto(
            apps =
                registry
                    .beansOfType<PolycloudPlugin>()
                    .filter {
                        it !is PolycloudAuthPlugin
                    }.map {
                        EnabledAppDto(
                            id = it.javaClass.name,
                        )
                    },
        )
}
