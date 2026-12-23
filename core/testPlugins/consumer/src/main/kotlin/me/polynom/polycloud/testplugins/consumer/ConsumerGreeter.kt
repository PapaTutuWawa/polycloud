package me.polynom.polycloud.testplugins.consumer

import me.polynom.polycloud.plugin.app.PolycloudPlugin
import me.polynom.polycloud.plugin.auth.UserContext
import me.polynom.polycloud.testplugins.provider.api.GreetingService
import org.springframework.stereotype.Component

@Component
class ConsumerGreeter(
    private val greetingService: GreetingService,
    private val userContext: UserContext,
) : PolycloudPlugin {
    fun greeting() = "${greetingService.greet()} to ${userContext.getUser()?.username ?: "nobody"}"

    override fun register() = Unit
}
