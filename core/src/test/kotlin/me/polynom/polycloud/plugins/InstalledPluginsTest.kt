package me.polynom.polycloud.plugins

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.nio.file.Path
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

private const val CORE_VERSION = "0.0.1"

class InstalledPluginsTest {
    @TempDir
    lateinit var pluginsDir: Path

    private var installed: InstalledPlugins? = null

    @AfterEach
    fun tearDown() {
        installed?.close()
    }

    private fun install(vararg ids: String) {
        ids.forEach { id ->
            File(System.getProperty("polycloud.test-plugin.$id")).copyRecursively(pluginsDir.resolve(id).toFile())
        }
    }

    private fun load(): InstalledPlugins = InstalledPlugins.load(listOf(pluginsDir), CORE_VERSION).also { installed = it }

    private fun InstalledPlugins.plugin(id: String) = plugins.single { it.id == id }

    private fun InstalledPlugin.callProbe(method: String): Any? =
        classLoader
            .loadClass(entryClassName.substringBeforeLast('.') + ".Probe")
            .getMethod(method)
            .invoke(null)

    @Test
    fun `loads nothing without plugin directories`() {
        assertTrue(InstalledPlugins.load(emptyList(), CORE_VERSION).plugins.isEmpty())
    }

    @Test
    fun `each plugin uses its own version of a private library`() {
        install("alpha", "beta")
        val plugins = load()

        assertContains(plugins.plugin("alpha").callProbe("libraryLocation") as String, "jsoup-1.17.2.jar")
        assertContains(plugins.plugin("beta").callProbe("libraryLocation") as String, "jsoup-1.18.1.jar")
    }

    @Test
    fun `plugins are ordered by their dependencies`() {
        install("consumer", "provider")

        assertEquals(listOf("provider", "consumer"), load().plugins.map { it.id })
    }

    @Test
    fun `dependent plugin can use exported packages`() {
        install("provider", "consumer")

        assertEquals("hello from provider", load().plugin("consumer").callProbe("greet"))
    }

    @Test
    fun `dependent plugin cannot load unexported classes or private libraries of a dependency`() {
        install("provider", "consumer")
        val consumer = load().plugin("consumer")

        assertFailsWith<ClassNotFoundException> {
            consumer.classLoader.loadClass("me.polynom.polycloud.testplugins.provider.internal.Secret")
        }
        assertFailsWith<ClassNotFoundException> { consumer.classLoader.loadClass("org.jsoup.Jsoup") }
    }

    @Test
    fun `missing dependency fails loading`() {
        install("consumer")

        val error = assertFailsWith<PluginLoadingException> { load() }
        assertContains(error.message!!, "provider")
    }

    @Test
    fun `plugin requiring another core version fails loading`() {
        install("alpha")
        val properties = pluginsDir.resolve("alpha/plugin.properties").toFile()
        properties.writeText(properties.readText().replace("plugin.requires=$CORE_VERSION", "plugin.requires=>=9.0.0"))

        val error = assertFailsWith<PluginLoadingException> { load() }
        assertContains(error.message!!, "alpha (requires >=9.0.0)")
    }
}
