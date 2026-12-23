package me.polynom.polycloud.plugin.app

/**
 * Makes a bean injectable into plugins that depend on this plugin. Its type must be in an exported package.
 */
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class PluginExport
