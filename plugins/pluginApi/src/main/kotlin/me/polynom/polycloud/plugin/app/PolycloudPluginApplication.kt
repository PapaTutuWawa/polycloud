package me.polynom.polycloud.plugin.app

/**
 * Marks the entry class of a Polycloud plugin. Exactly one class per plugin must carry it.
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class PolycloudPluginApplication
