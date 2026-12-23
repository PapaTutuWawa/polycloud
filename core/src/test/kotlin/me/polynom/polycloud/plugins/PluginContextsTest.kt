package me.polynom.polycloud.plugins

import me.polynom.polycloud.plugin.app.PolycloudPlugin
import me.polynom.polycloud.plugin.auth.UserContext
import me.polynom.polycloud.plugin.auth.dto.AuthVerificationResult
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.springframework.context.annotation.AnnotationConfigApplicationContext
import java.nio.file.Path
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PluginContextsTest {
    @TempDir
    lateinit var pluginsDir: Path

    private val core =
        AnnotationConfigApplicationContext().apply {
            beanFactory.registerSingleton("userContext", UserContextStub)
            refresh()
        }

    private val registry = PluginRegistry(core)

    private lateinit var installed: InstalledPlugins
    private lateinit var contexts: PluginContexts

    private object UserContextStub : UserContext {
        override fun getUser() = AuthVerificationResult("alice", emptyList())
    }

    private fun start(vararg ids: String) {
        installTestPlugins(pluginsDir, *ids)
        installed = InstalledPlugins.load(listOf(pluginsDir), CORE_VERSION)
        contexts = PluginContexts(installed, core, registry)
        contexts.start()
    }

    @AfterEach
    fun tearDown() {
        contexts.stop()
        installed.close()
        core.close()
    }

    private fun context(id: String) = contexts.contexts.single { it.plugin.id == id }.context

    @Test
    fun `plugin beans can use core beans and exported beans of dependencies`() {
        start("provider", "consumer")

        val greeter = registry.beansOfType<PolycloudPlugin>().single()
        assertEquals("hello from provider to alice", greeter.javaClass.getMethod("greeting").invoke(greeter))
    }

    @Test
    fun `only exported beans are shared with dependent plugins`() {
        start("provider", "consumer")

        assertTrue(context("provider").containsBean("providerOnlyBean"))
        assertFalse(context("consumer").containsBean("providerOnlyBean"))
    }

    @Test
    fun `stopping closes all plugin contexts and empties the registry`() {
        start("provider", "consumer")
        val pluginContexts = contexts.contexts.map { it.context }

        contexts.stop()

        assertTrue(pluginContexts.none { it.isActive })
        assertTrue(registry.beansOfType<PolycloudPlugin>().isEmpty())
    }
}
