package me.polynom.polycloud.apps.calendar.persistence.repository

import io.hypersistence.utils.hibernate.type.range.Range
import me.polynom.polycloud.apps.calendar.persistence.entities.Event
import org.springframework.data.jpa.repository.NativeQuery
import org.springframework.data.repository.CrudRepository
import java.time.ZonedDateTime
import java.util.UUID

/**
 * Repository for event entities.
 */
interface EventRepository : CrudRepository<Event, String> {
    /**
     * Deletes an event based on the event ID and the calendar.
     *
     * @param calendar  The calendar's UUID.
     * @param id        The event's ID.
     */
    fun deleteByCalendarAndId(
        calendar: UUID,
        id: String,
    )

    /**
     * Finds an event by its ID and the associated calendar.
     *
     * @param calendar The calendar's UUID.
     * @param id       The event's ID.
     */
    fun findByCalendarAndId(
        calendar: UUID,
        id: String,
    ): Event?

    // TODO: Unify this with the other API.

    /**
     * Finds all events that somehow overlap with the specified timeframe.
     *
     * @param calendarIds   The UUIDs of the calendars.
     * @param timeframe     The timeframe that has to overlap the event's duration.
     */
    @NativeQuery(
        """
        SELECT
            event.*
        FROM
            event
        JOIN calendar ON event.calendar = calendar.id
        WHERE
            (calendar.public = TRUE OR calendar.owner = ?1) AND
            event.calendar IN ?2 AND
            event.parent_id IS NULL AND
            (
                event.timeframe && ?3 OR
                event.repeat_valid_until IS NOT NULL AND
                    tstzrange(lower(event.timeframe), event.repeat_valid_until, '()') && ?3
                    OR (event.repeat_mode IS NOT NULL AND event.repeat_valid_until IS NULL AND tstzrange(lower(event.timeframe), NULL, '()') && ?3)
            )
        """,
    )
    fun findAllByCalenderIdsAndTimeframeOverlapWithTimeframe(
        username: String?,
        calendarIds: List<UUID>,
        timeframe: Range<ZonedDateTime>,
    ): List<Event>

    /**
     * Find events that have a given one as a parent.
     *
     * @param parentIds List of event IDs to query parents of.
     */
    @NativeQuery(
        """
        SELECT
            event.*,
            calendar.color
        FROM
            event
        JOIN calendar ON event.calendar = calendar.id
        WHERE
            event.parent_id IN ?1
        """,
    )
    fun findAllByParentIds(parentIds: List<String>): List<Event>
}
