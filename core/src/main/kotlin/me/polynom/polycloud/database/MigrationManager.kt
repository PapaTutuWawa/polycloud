package me.polynom.polycloud.database

import jakarta.persistence.EntityManager
import me.polynom.polycloud.database.exceptions.MigrationDatabaseSetupException
import me.polynom.polycloud.database.exceptions.MigrationFailureException
import me.polynom.polycloud.persistence.entities.Migration
import me.polynom.polycloud.persistence.repository.MigrationRepository
import me.polynom.polycloud.plugins.InstalledPlugin
import me.polynom.polycloud.plugins.PluginContexts
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.context.SmartLifecycle
import org.springframework.core.io.support.PathMatchingResourcePatternResolver
import org.springframework.stereotype.Service
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.DefaultTransactionDefinition
import java.net.URLClassLoader
import kotlin.io.path.listDirectoryEntries

/**
 * Extracts the version name of a migration from its filename.
 *
 * @param name  The file name of the migration.
 * @return The numerical version number.
 */
private fun versionFromMigrationName(name: String): Int = name.split("__")[0].substring(1).toInt()

/**
 * Handles the execution of database migration scripts.
 *
 * Migrations are SQL scripts named "V<version>__<name>.sql" in db/migrations/, recorded under "core" or
 * the plugin id.
 */
@Service
class MigrationManager(
    /** The JPA entity manager. */
    private val entityManager: EntityManager,
    /** The JPA transaction manager. */
    private val transactionManager: PlatformTransactionManager,
    /** The repository for migration records. */
    private val migrationRepository: MigrationRepository,
) : SmartLifecycle {
    /** Logging. */
    private val logger: Logger = LoggerFactory.getLogger(javaClass)

    /**
     * To initialize the database, i.e. create the table that contains the migration records, we
     * have to do it here since
     */
    @Suppress("TooGenericExceptionCaught")
    fun initialiseDatabase() {
        val status = transactionManager.getTransaction(DefaultTransactionDefinition())
        try {
            entityManager
                .createNativeQuery(
                    """
                    CREATE TABLE IF NOT EXISTS migration (
                        plugin  TEXT NOT NULL PRIMARY KEY,
                        version INTEGER NOT NULL,
                        name    TEXT NOT NULL
                    );
                    """.trimIndent(),
                ).executeUpdate()
            transactionManager.commit(status)
            logger.info("Ran initial database setup")
        } catch (e: Exception) {
            transactionManager.rollback(status)
            logger.error("Error initialising database ", e)
            throw MigrationDatabaseSetupException()
        }
    }

    /**
     * Extract the current version of the migrations for the plugin.
     *
     * @param pluginName    The name of the plugin.
     * @return The version of the migrations for the plugin or null, if migrations for that plugin have not yet run.
     */
    private fun getLatestMigration(pluginName: String): Int? =
        migrationRepository
            .findById(pluginName)
            .map { it.version }
            .orElse(null)

    /**
     * Upsert a migration record into the database.
     *
     * @param pluginName    The name of the plugin.
     * @param version       The version number of the migration.
     * @param migration     The name of the migration that was run.
     */
    private fun createMigrationRecord(
        pluginName: String,
        version: Int,
        migration: String,
    ) {
        val entity =
            Migration(
                plugin = pluginName,
                version = version,
                name = migration,
            )
        migrationRepository.save(entity)
    }

    /**
     * Runs a single migration from a string inside a transaction.
     *
     * @param pluginName    The name of the plugin.
     * @param name          The name of the migration that is run.
     * @param content       The SQL script to run as the migration.
     */
    @Suppress("TooGenericExceptionCaught")
    private fun runMigration(
        pluginName: String,
        name: String,
        content: String,
    ) {
        val status = transactionManager.getTransaction(DefaultTransactionDefinition())
        try {
            entityManager.createNativeQuery(content).executeUpdate()
            transactionManager.commit(status)
            createMigrationRecord(
                pluginName,
                versionFromMigrationName(name),
                name,
            )
            logger.info("[{}] done.", name)
        } catch (e: Exception) {
            logger.error("Failed to run migration [{}]. Rolling back.", name, e)
            transactionManager.rollback(status)
            throw MigrationFailureException()
        }
    }

    @Volatile
    private var running = false

    // Core's migrations run before any plugin context starts.
    override fun getPhase() = PluginContexts.PHASE - 1

    override fun isRunning() = running

    override fun start() {
        runMigrations()
        running = true
    }

    override fun stop() {
        running = false
    }

    /**
     * Runs the migrations shipped in a plugin bundle's own jars.
     *
     * @param plugin    The installed plugin.
     */
    fun runPluginMigrations(plugin: InstalledPlugin) {
        val jars = plugin.path.listDirectoryEntries("*.jar").map { it.toUri().toURL() }
        URLClassLoader(jars.toTypedArray(), null).use { runMigrations(plugin.id, it) }
    }

    /**
     * Runs core's own migrations.
     */
    fun runMigrations() = runMigrations(CORE, javaClass.classLoader)

    private fun runMigrations(
        owner: String,
        classLoader: ClassLoader,
    ) {
        initialiseDatabase()
        val scripts =
            PathMatchingResourcePatternResolver(classLoader)
                .getResources("classpath*:db/migrations/V*__*.sql")
                .map { it.filename!! to it.getContentAsString(Charsets.UTF_8) }

        val latestMigration = getLatestMigration(owner)
        logger.debug("Discovered [{}] as latest version for [{}]", latestMigration, owner)
        val migrationsToRun =
            scripts
                .sortedBy { versionFromMigrationName(it.first) }
                .filter { latestMigration == null || versionFromMigrationName(it.first) > latestMigration }
        if (migrationsToRun.isEmpty()) {
            logger.info("No migrations required for [{}]", owner)
        }
        for ((name, content) in migrationsToRun) {
            logger.info("Running migration [{}] for [{}]", name, owner)
            runMigration(owner, name, content)
        }
    }

    private companion object {
        const val CORE = "core"
    }
}
