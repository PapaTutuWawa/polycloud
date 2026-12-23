package me.polynom.polycloud.plugins

import jakarta.persistence.EntityManagerFactory
import me.polynom.polycloud.database.MigrationManager
import org.springframework.beans.factory.ObjectProvider
import org.springframework.beans.factory.config.BeanDefinitionCustomizer
import org.springframework.boot.jpa.EntityManagerFactoryBuilder
import org.springframework.context.support.GenericApplicationContext
import org.springframework.orm.jpa.JpaTransactionManager
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean
import org.springframework.orm.jpa.persistenceunit.PersistenceManagedTypesScanner
import org.springframework.stereotype.Component
import java.util.function.Supplier
import javax.sql.DataSource

/**
 * Runs a plugin's migrations and gives plugins with JPA entities their own entity manager factory and
 * transaction manager on core's data source. Repositories still need `@EnableJpaRepositories`.
 */
@Component
class PluginPersistence(
    private val migrationManager: MigrationManager,
    private val dataSource: ObjectProvider<DataSource>,
    private val entityManagerFactoryBuilder: ObjectProvider<EntityManagerFactoryBuilder>,
) : PluginContextListener {
    override fun beforeRefresh(
        plugin: InstalledPlugin,
        context: GenericApplicationContext,
    ) {
        migrationManager.runPluginMigrations(plugin)

        val managedTypes = PersistenceManagedTypesScanner(context).scan(plugin.entryClassName.substringBeforeLast('.'))
        if (managedTypes.managedClassNames.isEmpty()) return

        val builder =
            entityManagerFactoryBuilder.ifAvailable
                ?: throw PluginLoadingException("Plugin ${plugin.id} has JPA entities, but core has no JPA set up")
        val primary = BeanDefinitionCustomizer { it.isPrimary = true }
        context.registerBean(
            "entityManagerFactory",
            LocalContainerEntityManagerFactoryBean::class.java,
            Supplier {
                builder
                    .dataSource(dataSource.getObject())
                    .managedTypes(managedTypes)
                    .persistenceUnit(plugin.id)
                    .build()
            },
            primary,
        )
        context.registerBean(
            "transactionManager",
            JpaTransactionManager::class.java,
            Supplier { JpaTransactionManager(context.getBean("entityManagerFactory", EntityManagerFactory::class.java)) },
            primary,
        )
    }
}
