package me.polynom.polycloud.api.dto

/**
 * DTO describing all available auth mechanisms.
 */
data class AuthMechanismsDto(
    /** The list of available mechanisms. */
    val mechanisms: List<AuthMechanismDto>,
)
