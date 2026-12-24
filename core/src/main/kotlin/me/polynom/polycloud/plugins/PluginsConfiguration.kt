package me.polynom.polycloud.plugins

import org.springframework.beans.factory.ObjectProvider
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.info.BuildProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.nio.file.Path

@ConfigurationProperties("polycloud.plugins")
data class PluginsProperties(
    val dir: Path? = null,
)

@Configuration
@EnableConfigurationProperties(PluginsProperties::class)
class PluginsConfiguration {
    @Bean(destroyMethod = "close")
    fun installedPlugins(
        properties: PluginsProperties,
        buildProperties: ObjectProvider<BuildProperties>,
    ): InstalledPlugins =
        InstalledPlugins.load(
            listOfNotNull(properties.dir),
            // Pre-releases are stripped like in plugin.requires; 0.0.0 (no build info) disables the check.
            buildProperties.ifAvailable?.version?.substringBefore('-') ?: "0.0.0",
        )
}
