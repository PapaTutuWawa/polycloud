package me.polynom.polycloud.testplugins.consumer

import me.polynom.polycloud.plugin.app.PolycloudPluginApplication
import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.Configuration

@PolycloudPluginApplication
@Configuration(proxyBeanMethods = false)
@ComponentScan
class ConsumerPlugin
