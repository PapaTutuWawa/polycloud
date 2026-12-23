package me.polynom.polycloud.plugin.app

import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.Configuration
import org.springframework.transaction.annotation.EnableTransactionManagement

/**
 * Marks the entry class of a Polycloud plugin. Exactly one class per plugin must carry it.
 *
 * Like `@SpringBootApplication`, it scans the entry class's package for components and
 * `@ConfigurationProperties`. Plugins with JPA repositories add `@EnableJpaRepositories`.
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
@Configuration(proxyBeanMethods = false)
@ComponentScan
@ConfigurationPropertiesScan
@EnableTransactionManagement
annotation class PolycloudPluginApplication
