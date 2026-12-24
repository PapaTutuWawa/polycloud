package me.polynom.polycloud.plugins

import org.springdoc.core.models.GroupedOpenApi
import org.springdoc.core.providers.SpringWebProvider
import org.springdoc.core.utils.SpringDocUtils
import org.springdoc.webmvc.core.providers.SpringWebMvcProvider
import org.springframework.beans.factory.support.BeanDefinitionBuilder
import org.springframework.beans.factory.support.BeanDefinitionRegistry
import org.springframework.beans.factory.support.BeanDefinitionRegistryPostProcessor
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass
import org.springframework.boot.context.properties.bind.Binder
import org.springframework.context.EnvironmentAware
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.env.Environment
import org.springframework.stereotype.Component
import org.springframework.stereotype.Controller
import org.springframework.util.ClassUtils
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.listDirectoryEntries

/**
 * Documents plugin endpoints in one OpenAPI group per installed plugin. springdoc collects its groups
 * while core starts, so they are registered from the bundle descriptors instead of from the not yet
 * started plugin contexts.
 */
@Component
@ConditionalOnClass(name = ["org.springdoc.core.models.GroupedOpenApi"])
class PluginOpenApiGroups :
    BeanDefinitionRegistryPostProcessor,
    EnvironmentAware,
    PluginContextListener {
    private lateinit var environment: Environment

    override fun setEnvironment(environment: Environment) {
        this.environment = environment
    }

    // springdoc only documents controllers that are beans of the core context or registered here.
    override fun pluginStarted(plugin: PluginContext) {
        val controllers = plugin.context.getBeansWithAnnotation(Controller::class.java).values
        SpringDocUtils.getConfig().addRestControllers(*controllers.map { ClassUtils.getUserClass(it) }.toTypedArray())
    }

    override fun postProcessBeanDefinitionRegistry(registry: BeanDefinitionRegistry) {
        val dir =
            Binder.get(environment).bind("polycloud.plugins.dir", Path::class.java).orElse(null)
                ?: return
        val finder = PolycloudPluginDescriptorFinder()
        dir
            .listDirectoryEntries()
            .filter { Files.isDirectory(it) && finder.isApplicable(it) }
            .map(finder::find)
            .forEach { descriptor ->
                val group =
                    GroupedOpenApi
                        .builder()
                        .group(descriptor.pluginId)
                        .packagesToScan(descriptor.pluginClass.substringBeforeLast('.'))
                        .build()
                registry.registerBeanDefinition(
                    "${descriptor.pluginId}OpenApi",
                    BeanDefinitionBuilder
                        .genericBeanDefinition(GroupedOpenApi::class.java) { group }
                        .beanDefinition,
                )
            }
    }
}

@Configuration(proxyBeanMethods = false)
@ConditionalOnClass(name = ["org.springdoc.core.models.GroupedOpenApi"])
class PluginOpenApiConfiguration {
    // springdoc's provider caches handler methods during startup, before plugin endpoints exist.
    @Bean
    fun springWebProvider(): SpringWebProvider =
        object : SpringWebMvcProvider() {
            override fun getHandlerMethods(): MutableMap<Any?, Any?> {
                handlerMethods = null
                return super.getHandlerMethods()
            }
        }
}
