package me.polynom.polycloud.testplugins.notes

import me.polynom.polycloud.plugin.app.PolycloudPluginApplication
import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.Configuration
import org.springframework.data.jpa.repository.config.EnableJpaRepositories

@PolycloudPluginApplication
@Configuration(proxyBeanMethods = false)
@ComponentScan
@EnableJpaRepositories
class NotesPlugin
