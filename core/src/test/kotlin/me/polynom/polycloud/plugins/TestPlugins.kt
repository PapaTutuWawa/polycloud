package me.polynom.polycloud.plugins

import java.io.File
import java.nio.file.Path

const val CORE_VERSION = "0.0.1"

/** Copies bundles of core/testPlugins, built by Gradle before the tests run, into a plugins directory. */
fun installTestPlugins(
    pluginsDir: Path,
    vararg ids: String,
) {
    ids.forEach { id ->
        File(System.getProperty("polycloud.test-plugin.$id")).copyRecursively(pluginsDir.resolve(id).toFile())
    }
}
