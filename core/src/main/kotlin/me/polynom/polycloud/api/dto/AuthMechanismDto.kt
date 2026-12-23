package me.polynom.polycloud.api.dto

/**
 * DTO describing a single auth mechanisms.
 */
data class AuthMechanismDto(
    /** The ID of the mechanism. */
    val id: String,
    /** The display name of the mechanism. */
    val displayName: String,
    /** Data provided by the plugin. */
    val data: Map<String, String>?,
)
