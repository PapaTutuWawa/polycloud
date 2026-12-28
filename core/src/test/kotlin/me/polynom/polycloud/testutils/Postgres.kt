package me.polynom.polycloud.testutils

import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.test.context.DynamicPropertyRegistrar
import org.springframework.test.context.DynamicPropertyRegistry
import org.testcontainers.postgresql.PostgreSQLContainer
import org.testcontainers.utility.DockerImageName

/**
 * Implementation class that starts a Postgres container in the background
 * using Docker/Podman.
 */
@TestConfiguration(proxyBeanMethods = false)
class PostgresIntegrationTestImplementation {
    @Bean
    fun postgres(): PostgreSQLContainer =
        PostgreSQLContainer(
            DockerImageName
                .parse("docker.io/library/postgres:18")
                .asCompatibleSubstituteFor("postgres"),
        )

    @Bean
    fun postgresProperties(postgres: PostgreSQLContainer): DynamicPropertyRegistrar {
        postgres.start()
        return DynamicPropertyRegistrar { registry: DynamicPropertyRegistry ->
            registry.add("spring.datasource.url", postgres::getJdbcUrl)
            registry.add("spring.datasource.username", postgres::getUsername)
            registry.add("spring.datasource.password", postgres::getPassword)
        }
    }
}

/**
 * Annotation that, when added to a test, will start a PostgreSQL instance in the background
 * and configure it as the data source.
 */
@Retention(AnnotationRetention.RUNTIME)
@Target(AnnotationTarget.CLASS)
@Import(PostgresIntegrationTestImplementation::class)
annotation class PostgresIntegrationTest
