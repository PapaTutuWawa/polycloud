package me.polynom.polycloud.plugins

import org.pf4j.DefaultPluginDescriptor
import org.pf4j.PluginDescriptor
import org.pf4j.PropertiesPluginDescriptorFinder
import java.util.Properties

private const val PLUGIN_EXPORTS = "plugin.exports"

class PolycloudPluginDescriptor : DefaultPluginDescriptor() {
    var exports: List<String> = emptyList()
        internal set

    fun exportsClass(className: String): Boolean {
        val pkg = className.substringBeforeLast('.', "")
        return exports.any { pkg == it || pkg.startsWith("$it.") }
    }
}

class PolycloudPluginDescriptorFinder : PropertiesPluginDescriptorFinder() {
    override fun createPluginDescriptorInstance() = PolycloudPluginDescriptor()

    override fun createPluginDescriptor(properties: Properties): PluginDescriptor {
        val descriptor = super.createPluginDescriptor(properties) as PolycloudPluginDescriptor
        descriptor.exports =
            properties
                .getProperty(PLUGIN_EXPORTS, "")
                .split(",")
                .map(String::trim)
                .filter(String::isNotEmpty)
        return descriptor
    }
}
