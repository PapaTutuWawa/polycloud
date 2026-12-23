package me.polynom.polycloud.plugins

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Import
import org.springframework.test.context.ContextConfiguration
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController
import java.nio.file.Files

@WebMvcTest
@ContextConfiguration(classes = [PluginMvcTest.TestApplication::class])
class PluginMvcTest {
    @Autowired
    lateinit var mockMvc: MockMvc

    @Configuration
    @Import(
        PluginsConfiguration::class,
        PluginContexts::class,
        PluginRegistry::class,
        PluginMvc::class,
        PluginMvcConfiguration::class,
        CoreController::class,
    )
    class TestApplication

    @RestController
    class CoreController {
        @GetMapping("/core/hello")
        fun hello() = mapOf("hello" to "core")
    }

    @Test
    fun `serves plugin controllers with core's JSON setup`() {
        mockMvc.get("/api/apps/provider/greeting").andExpect {
            status { isOk() }
            jsonPath("$.greeting") { value("hello from provider") }
        }
    }

    @Test
    fun `applies the plugin's converters`() {
        mockMvc.get("/api/apps/provider/shout?text=hi").andExpect {
            status { isOk() }
            jsonPath("$.greeting") { value("HI") }
        }
    }

    @Test
    fun `applies the plugin's controller advice to its own controllers`() {
        mockMvc.get("/api/apps/provider/fail").andExpect {
            status { isConflict() }
            header { string("X-Provider", "yes") }
        }
    }

    @Test
    fun `does not apply plugin controller advice to core controllers`() {
        mockMvc.get("/core/hello").andExpect {
            status { isOk() }
            header { doesNotExist("X-Provider") }
        }
    }

    companion object {
        @JvmStatic
        @DynamicPropertySource
        fun pluginsDir(registry: DynamicPropertyRegistry) {
            val dir = Files.createTempDirectory("polycloud-plugins")
            installTestPlugins(dir, "provider")
            registry.add("polycloud.plugins.dir") { dir.toString() }
        }
    }
}
