package me.polynom.polycloud.apps.calendar.api.dto

import java.util.UUID

/**
 * DTO for requests listing events in multiple calendars at once.
 */
data class CalendarEventListingRequestDto(
    /** Calendars to list from. */
    val calendars: List<UUID>,
)
