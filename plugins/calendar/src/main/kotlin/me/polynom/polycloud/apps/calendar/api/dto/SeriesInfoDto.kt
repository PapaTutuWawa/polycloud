package me.polynom.polycloud.apps.calendar.api.dto

import java.util.UUID

/**
 * DTO for information on a repeating event.
 */
data class SeriesInfoDto(
    /** The ID of the source event. */
    val seriesId: String,
    /** Is the event modified, i.e. does it deviate from the series. */
    val isModified: Boolean,
)
