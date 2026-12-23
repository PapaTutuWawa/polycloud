package me.polynom.polycloud.testplugins.provider.web

import me.polynom.polycloud.testplugins.provider.api.GreetingService
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

data class GreetingDto(
    val greeting: String,
)

class Shout(
    val text: String,
)

class ProviderException : RuntimeException("provider failed")

@RestController
@RequestMapping("/api/apps/provider")
class ProviderController(
    private val greetingService: GreetingService,
) {
    @GetMapping("/greeting")
    fun greeting() = GreetingDto(greetingService.greet())

    @GetMapping("/shout")
    fun shout(
        @RequestParam text: Shout,
    ) = GreetingDto(text.text)

    @GetMapping("/fail")
    fun fail(): GreetingDto = throw ProviderException()
}
