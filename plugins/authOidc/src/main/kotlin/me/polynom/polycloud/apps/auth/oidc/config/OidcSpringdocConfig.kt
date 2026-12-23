package me.polynom.polycloud.apps.auth.oidc.config

import org.springdoc.core.models.GroupedOpenApi
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

/**
 * SpringDoc config for OIDC.
 */
@Configuration
open class OidcSpringdocConfig {
    /**
     * SpringDoc config for OIDC.
     */
    @Bean("oidcOpenApi")
    open fun oidcOpenApi(): GroupedOpenApi =
        GroupedOpenApi
            .builder()
            .group("oidc")
            .packagesToScan("me.polynom.polycloud.apps.auth.oidc")
            .build()
}
