package me.polynom.polycloud.apps.calendar.exceptions

/**
 * Plugin-specific error codes.
 */
enum class ErrorCodes(
    /** The stringified error code. */
    val value: String,
) {
    /** For when the permission is denied. */
    PERMISSION_DENIED("CAL_001"),

    /** For when the item is not found. */
    NOT_FOUND("CAL_002"),
}
