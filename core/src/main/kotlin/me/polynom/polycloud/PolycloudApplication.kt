package me.polynom.polycloud

import me.polynom.polycloud.config.JwtConfig
import me.polynom.polycloud.plugin.app.PolycloudPlugin
import me.polynom.polycloud.plugins.PluginRegistry
import me.polynom.polycloud.plugins.beansOfType
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.event.ApplicationReadyEvent
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.runApplication
import org.springframework.context.event.EventListener
import org.springframework.data.jpa.repository.config.EnableJpaRepositories

@SpringBootApplication
@EnableConfigurationProperties(JwtConfig::class)
@EnableJpaRepositories(basePackages = ["me.polynom.polycloud.persistence"])
class PolycloudApplication(
    private val registry: PluginRegistry,
) {
    @EventListener(ApplicationReadyEvent::class)
    fun applicationReadyEvent() {
        registry.beansOfType<PolycloudPlugin>().forEach(PolycloudPlugin::register)
    }
}

fun main(args: Array<String>) {
    runApplication<PolycloudApplication>(*args)
}
