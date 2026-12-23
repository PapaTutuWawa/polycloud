package me.polynom.polycloud.testplugins.alpha

import org.jsoup.Jsoup

object Probe {
    @JvmStatic
    fun libraryLocation(): String =
        Jsoup::class.java.protectionDomain.codeSource.location
            .toString()
}
