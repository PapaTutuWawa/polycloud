package me.polynom.polycloud.testplugins.provider.api

import me.polynom.polycloud.testplugins.provider.internal.Secret

object Greeting {
    @JvmStatic
    fun text(): String = "hello from ${Secret.NAME}"
}
