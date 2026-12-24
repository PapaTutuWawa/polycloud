package me.polynom.polycloud.plugins

import jakarta.persistence.EntityManagerFactory
import me.polynom.polycloud.database.MigrationManager
import me.polynom.polycloud.persistence.entities.Migration
import me.polynom.polycloud.persistence.repository.MigrationRepository
import me.polynom.polycloud.plugin.app.PolycloudPlugin
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.autoconfigure.ImportAutoConfiguration
import org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration
import org.springframework.boot.persistence.autoconfigure.EntityScan
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.transaction.autoconfigure.TransactionAutoConfiguration
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Import
import org.springframework.data.jpa.repository.config.EnableJpaRepositories
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import java.nio.file.Files
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@SpringBootTest(
    classes = [PluginPersistenceTest.TestApplication::class],
    properties = ["spring.datasource.url=jdbc:h2:mem:plugins;MODE=PostgreSQL;DB_CLOSE_DELAY=-1"],
)
class PluginPersistenceTest {
    @Autowired
    lateinit var registry: PluginRegistry

    @Autowired
    lateinit var migrations: MigrationRepository

    @Autowired
    lateinit var coreEntityManagerFactory: EntityManagerFactory

    @Configuration
    @ImportAutoConfiguration(DataSourceAutoConfiguration::class, HibernateJpaAutoConfiguration::class, TransactionAutoConfiguration::class)
    @EntityScan(basePackageClasses = [Migration::class])
    @EnableJpaRepositories(basePackageClasses = [MigrationRepository::class])
    @Import(MigrationManager::class, PluginsConfiguration::class, PluginContexts::class, PluginRegistry::class, PluginPersistence::class)
    class TestApplication

    private val notes get() = registry.beansOfType<PolycloudPlugin>().single()

    @Test
    fun `runs the plugin's migrations in version order`() {
        assertEquals(2, migrations.findById("notes").get().version)
    }

    @Test
    fun `plugin repositories use the plugin's own entity manager factory`() {
        notes.javaClass.getMethod("add", String::class.java).invoke(notes, "remember the milk")

        assertEquals(1L, notes.javaClass.getMethod("count").invoke(notes))
        assertTrue(coreEntityManagerFactory.metamodel.entities.none { it.name == "Note" })
    }

    companion object {
        @JvmStatic
        @DynamicPropertySource
        fun pluginsDir(registry: DynamicPropertyRegistry) {
            val dir = Files.createTempDirectory("polycloud-plugins")
            installTestPlugins(dir, "notes")
            registry.add("polycloud.plugins.dir") { dir.toString() }
        }
    }
}
