package me.polynom.polycloud.apps.calendar.api.dto

import java.time.ZonedDateTime
import java.util.UUID

/**
 * DTO for a single event.
 */
data class CalendarSeriesDto(
    /** The ID of the event. */
    val id: String,
    /** The name of the event. */
    val title: String,
    /** The description of the event. */
    val description: String? = null,
    /** The start time of the event. */
    val start: ZonedDateTime,
    /** The end time of the event */
    val end: ZonedDateTime,
    /** Flag indicating an all-day event. */
    val allDay: Boolean,
    /** Place where the event takes place. */
    val place: String? = null,
    /** The owning calendar's UUID. */
    val calendar: UUID,
    /** The color of the calendar. */
    val color: String? = null,
    /** The series information. */
    val recurrence: RecurrenceDto? = null,
)
