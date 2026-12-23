package me.polynom.polycloud.apps.files

import me.polynom.polycloud.apps.files.config.StorageConfig
import me.polynom.polycloud.plugin.app.PolycloudPlugin
import me.polynom.polycloud.plugin.app.PolycloudPluginApplication
import org.slf4j.LoggerFactory
import org.springframework.data.jpa.repository.config.EnableJpaRepositories

@PolycloudPluginApplication
@EnableJpaRepositories
class FilesPlugin(
    val storageConfig: StorageConfig,
) : PolycloudPlugin {
    private val logger = LoggerFactory.getLogger(this.javaClass)

    override fun register() {
        logger.info("Files plugin loaded")
        storageConfig.local.forEach { local ->
            logger.info("Mapping ${local.path} into VFS at ${local.mount}. shared? ${local.shared}")
        }
    }
}
