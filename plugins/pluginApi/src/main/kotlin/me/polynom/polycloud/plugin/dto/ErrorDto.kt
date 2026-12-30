package me.polynom.polycloud.plugin.dto

/**
 * Base class for details to attach to an error response.
 */
abstract class ErrorDetailsDto

/**
 * A common error DTO for plugins.
 */
data class ErrorDto(
    /** The plugin that triggered the error. */
    val plugin: String,
    /** The plugin specific error code. */
    val errorCode: String,
    /** Optional description. */
    val description: String? = null,
    /** Optional details by the plugin. */
    val details: ErrorDetailsDto? = null,
)
