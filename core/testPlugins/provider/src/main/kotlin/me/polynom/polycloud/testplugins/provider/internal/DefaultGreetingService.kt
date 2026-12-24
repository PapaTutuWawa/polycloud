package me.polynom.polycloud.testplugins.provider.internal

import me.polynom.polycloud.plugin.app.PluginExport
import me.polynom.polycloud.testplugins.provider.api.Greeting
import me.polynom.polycloud.testplugins.provider.api.GreetingService
import org.springframework.stereotype.Component

@Component
@PluginExport
class DefaultGreetingService : GreetingService {
    override fun greet() = Greeting.text()
}

@Component
class ProviderOnlyBean
