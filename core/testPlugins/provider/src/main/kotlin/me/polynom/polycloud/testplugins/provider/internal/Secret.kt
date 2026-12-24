package me.polynom.polycloud.testplugins.provider.internal

import org.jsoup.Jsoup

object Secret {
    val NAME: String = Jsoup.parse("<p>provider</p>").text()
}
