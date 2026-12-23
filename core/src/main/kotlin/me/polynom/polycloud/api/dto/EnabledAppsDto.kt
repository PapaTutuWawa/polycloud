package me.polynom.polycloud.api.dto

/**
 * DTO describing all enabled apps.
 */
data class EnabledAppsDto(
    /** List of apps that are enabled. This excludes authentication plugins. */
    val apps: List<EnabledAppDto>,
)
