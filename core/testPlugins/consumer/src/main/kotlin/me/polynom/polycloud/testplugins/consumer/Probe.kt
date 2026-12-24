package me.polynom.polycloud.testplugins.consumer

import me.polynom.polycloud.testplugins.provider.api.Greeting

object Probe {
    @JvmStatic
    fun greet(): String = Greeting.text()
}
