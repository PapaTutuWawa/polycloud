package me.polynom.polycloud.apps.calendar

import me.polynom.polycloud.plugin.app.PolycloudPlugin
import me.polynom.polycloud.plugin.app.PolycloudPluginApplication
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.data.jpa.repository.config.EnableJpaRepositories

/**
 * Main plugin interface for the calendar.
 */
@PolycloudPluginApplication
@EnableJpaRepositories
class CalendarPlugin : PolycloudPlugin {
    /** Logging. */
    private val logger: Logger = LoggerFactory.getLogger(javaClass)

    override fun register() {
        logger.info("Calendar registered")
    }
}
