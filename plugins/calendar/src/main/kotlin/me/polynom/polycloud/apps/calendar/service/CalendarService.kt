package me.polynom.polycloud.apps.calendar.service

import io.hypersistence.utils.hibernate.type.range.Range
import jakarta.persistence.EntityManager
import me.polynom.polycloud.apps.calendar.api.dto.CalendarCreationRequestDto
import me.polynom.polycloud.apps.calendar.api.dto.CalendarDto
import me.polynom.polycloud.apps.calendar.api.dto.CalendarEventDto
import me.polynom.polycloud.apps.calendar.api.dto.CalendarEventListingRequestDto
import me.polynom.polycloud.apps.calendar.api.dto.CalendarSeriesDto
import me.polynom.polycloud.apps.calendar.api.dto.EventCreationRequestDto
import me.polynom.polycloud.apps.calendar.exceptions.NotFoundException
import me.polynom.polycloud.apps.calendar.exceptions.PermissionDeniedException
import me.polynom.polycloud.apps.calendar.mappers.CalendarEventMapper
import me.polynom.polycloud.apps.calendar.mappers.CalendarMapper
import me.polynom.polycloud.apps.calendar.mappers.CalendarSeriesMapper
import me.polynom.polycloud.apps.calendar.mappers.RepetitionMapper
import me.polynom.polycloud.apps.calendar.persistence.entities.Calendar
import me.polynom.polycloud.apps.calendar.persistence.entities.Event
import me.polynom.polycloud.apps.calendar.persistence.entities.EventOverride
import me.polynom.polycloud.apps.calendar.persistence.repository.CalendarRepository
import me.polynom.polycloud.apps.calendar.persistence.repository.EventRepository
import me.polynom.polycloud.plugin.auth.UserContext
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionTemplate
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.UUID

/**
 * Service holding the API logic.
 */
@Service
class CalendarService(
    /** The calendar CRUD repository. */
    private val calendarRepository: CalendarRepository,
    /** The event CRUD repository. */
    private val eventRepository: EventRepository,
    /** The user context. */
    private val userContext: UserContext,
    /** The mapper for calendar entities. */
    private val calendarMapper: CalendarMapper,
    /** The mapper for event entities. */
    private val eventMapper: CalendarEventMapper,
    /** Mapper for event series. */
    private val eventSeriesMapper: CalendarSeriesMapper,
    /** Transaction management. */
    private val transactionTemplate: TransactionTemplate,
    /** Virtual event handler. */
    private val virtualEventService: VirtualEventService,
    /** Mapper for repetition configuration. */
    private val repetitionMapper: RepetitionMapper,
    /** JPA entity manager */
    private val entityManager: EntityManager,
) {
    /** Logging. */
    private val logger: Logger = LoggerFactory.getLogger(javaClass)

    /**
     * Lists all calendars that the user is the owner of.
     *
     * @return List of {@link CalendarDto}
     */
    fun getCalendars(): List<CalendarDto> {
        val user = userContext.getUser()!!
        val calendars = calendarRepository.findByOwner(user.username)
        return calendars.map(calendarMapper::calendarToCalendarDto)
    }

    /**
     * Creates a calendar.
     *
     * @param creationRequest   The data of the calendar to be created.
     * @return The created {@link CalendarDto}.
     */
    fun createCalendar(creationRequest: CalendarCreationRequestDto): CalendarDto {
        val user = userContext.getUser() ?: throw PermissionDeniedException()
        val entity =
            Calendar(
                name = creationRequest.name,
                description = creationRequest.description,
                owner = user.username,
                color = creationRequest.color,
                public = creationRequest.public,
            )
        calendarRepository.save(entity)
        return calendarMapper.calendarToCalendarDto(entity)
    }

    /**
     * Gets a specific calendar by its ID. Returns the calendar with a 200 if
     * - the user is authenticated and the calendar is owned by the user.
     * - the calendar is public.
     *
     * 403s are used when
     * - the user is authenticated and the calendar is not public and not owned by the user.
     * - the user is unauthenticated and the calendar does not exist or is not public.
     *
     * 404s are used when
     * - the calendar does not exist.
     * - the calendar exists, is not public, and is not owned by the requesting user.
     *
     * @param id    The ID of the calendar.
     * @return A response entity that wraps the payload.
     */
    fun getCalendarById(id: UUID): CalendarDto {
        val calendar = getCalendarByIdWithAccessCheck(id)
        return calendarMapper.calendarToCalendarDto(calendar)
    }

    /**
     * Create a single event in a calendar.
     *
     * @param calendarId            The ID of the calendar this event belongs to.
     * @param eventCreationRequest  The request by the client.
     * @return A {@link EventDto}
     */
    fun createEvent(
        calendarId: UUID,
        eventCreationRequest: EventCreationRequestDto,
    ): CalendarSeriesDto {
        // Deny the request if there is anything wrong with the user's request.
        val calendar = getCalendarByIdWithAccessCheck(calendarId)
        logger.debug("Recurrence [{}]", eventCreationRequest.recurrence)

        val entity =
            Event(
                id = UUID.randomUUID().toString(),
                calendar = calendarId,
                title = eventCreationRequest.title,
                description = eventCreationRequest.description,
                timeframe = Range.closed(eventCreationRequest.start, eventCreationRequest.end),
                allDay = eventCreationRequest.allDay,
                place = eventCreationRequest.place,
                // NOTE: No need to handle virtual event overrides since we would do that using
                //       the patch endpoint.
                virtualEventOverride = null,
                repeat = repetitionMapper.toDatabaseRepetitionConfig(eventCreationRequest.recurrence),
            )
        eventRepository.save(entity)
        return eventSeriesMapper.seriesToSeriesDto(entity, calendar.color)
    }

    /**
     * Gets all events associated with a list of calendars.
     *
     * @param request   The request by the client.
     * @param start     The start date of events to query.
     * @param end       The end date of events to query.
     * @param timezone  The timezone to use for the query.
     * @return A {@link ResponseEntity} that may or may not contain the event list.
     */
    fun getEventsForMultipleCalendars(
        request: CalendarEventListingRequestDto,
        start: Long,
        end: Long,
        timezone: String,
    ): List<CalendarEventDto> {
        val zone = ZoneId.of(timezone)
        val viewStart = ZonedDateTime.ofInstant(Instant.ofEpochMilli(start), zone)
        val viewEnd = ZonedDateTime.ofInstant(Instant.ofEpochMilli(end), zone)
        val rawEvents =
            eventRepository
                .findAllByCalenderIdsAndTimeframeOverlapWithTimeframe(
                    userContext.getUser()?.username,
                    request.calendars,
                    Range.closed(viewStart, viewEnd),
                )
        val calendarColors =
            calendarRepository
                .findAllByIds(request.calendars, userContext.getUser()?.username)
                .associate { it.id!! to it.color }

        // Find event overrides.
        val recurringEvents =
            rawEvents
                .filter { it.repeat != null }
                .map { it.id }
        val eventOverrides =
            eventRepository
                .findAllByParentIds(recurringEvents)
                .groupBy { it.virtualEventOverride!!.parentId!! }

        logger.debug("Found [{}] events and [{}] overrides in the database", rawEvents.size, eventOverrides.size)
        val events =
            rawEvents
                .map ret@{
                    if (it.repeat != null) {
                        return@ret virtualEventService.processEvent(
                            it,
                            viewStart,
                            viewEnd,
                            eventOverrides,
                            calendarColors,
                        )
                    } else {
                        return@ret listOf(eventMapper.eventToEventDto(it, calendarColors[it.calendar]!!))
                    }
                }.flatten()

        return events
    }

    /**
     * Deletes a calendar.
     *
     * @param calendarId    The ID of the calendar.
     * @return A {@link ResponseEntity} that only sets the status code.
     */
    @Suppress("ReturnCount")
    fun deleteCalendar(calendarId: UUID) {
        // This endpoint must be authenticated.
        if (userContext.getUser() == null) {
            throw PermissionDeniedException()
        }

        // Only the owner can delete the calendar.
        val calendar = getCalendarByIdWithAccessCheck(calendarId)
        if (calendar.owner != userContext.getUser()!!.username) {
            throw PermissionDeniedException()
        }

        calendarRepository.deleteById(calendarId)
    }

    /**
     * Deletes a single event.
     *
     * @param calendarId    The ID of the calendar.
     * @param eventId       The ID of the event.
     * @return A {@link ResponseEntity} that only sets the status code.
     */
    fun deleteEvent(
        calendarId: UUID,
        eventId: String,
    ) {
        logger.debug("Delete event [{}]", eventId)

        // TODO: No idea why we need a transaction here but not in the other functions
        transactionTemplate.execute {
            // Ignore the return value since we only want to check that the user is allowed to access the calendar.
            getCalendarByIdWithAccessCheck(calendarId)
            if (eventId.contains(";")) {
                // This is a virtual event.
                val parts = eventId.split(";")
                val event = eventRepository.findByCalendarAndId(calendarId, parts[0]) ?: throw NotFoundException()
                entityManager.detach(event)
                event.apply {
                    event.id = eventId
                    event.virtualEventOverride =
                        EventOverride(
                            parts[0],
                            ZonedDateTime.parse(parts[1]),
                            EventOverride.ParentOverrideType.DELETION,
                        )
                }
                eventRepository.save(event)
            }

            eventRepository.deleteByCalendarAndId(calendarId, eventId)
        }
    }

    /**
     * Safe access method to fetch a calendar. Safe in that it checks access permissions of the requesting user.
     *
     * @param calendarId    The ID of the calendar to request.
     * @return A pair of the calendar entity (or null if we cannot find it or the user cannot see it) and the
     *         suggested HTTP status code.
     */
    @Suppress("ReturnCount")
    fun getCalendarByIdWithAccessCheck(calendarId: UUID): Calendar {
        logger.debug("Querying calendar with id {}", calendarId)
        val calendar = calendarRepository.findByIdOrNull(calendarId)
        logger.debug("Found calendar [{}] with public status [{}]", calendarId, calendar?.public)
        val user = userContext.getUser()
        if (calendar == null) {
            if (user == null) {
                throw PermissionDeniedException()
            } else {
                throw NotFoundException()
            }
        }

        if (user != null && !calendar.public) {
            // TODO: Sharing calendars?
            if (calendar.owner == user.username) {
                return calendar
            } else {
                throw NotFoundException()
            }
        }

        // Unauthenticated and calendar does exist
        if (!calendar.public) {
            logger.debug("Returning 403 for non-public calendar")
            throw PermissionDeniedException()
        }
        return calendar
    }

    /**
     * Patches an event in the database.
     *
     * @param calendarId    The UUID of the calendar.
     * @param event         The DTO to use for patching.
     * @return The patched EventDTO, wrapped in a ResponseEntity.
     */
    fun patchEvent(
        calendarId: UUID,
        event: CalendarSeriesDto,
    ): CalendarSeriesDto {
        val calendar = getCalendarByIdWithAccessCheck(calendarId)

        // Safety check: Only allow overwriting if the event is in a calendar that the user
        //               is allowed to access.
        val baseEvent = eventRepository.findByIdOrNull(event.id) ?: throw NotFoundException()
        if (baseEvent.calendar != calendarId || baseEvent.calendar != calendar.id) {
            throw PermissionDeniedException()
        }

        val override =
            when (event.id.contains(";")) {
                true -> {
                    val parts = event.id.split(";")
                    EventOverride(
                        parts[0],
                        ZonedDateTime.parse(parts[1]),
                        EventOverride.ParentOverrideType.OVERRIDE,
                    )
                }

                false -> {
                    null
                }
            }

        val entity =
            Event(
                id = event.id,
                calendar = calendarId,
                title = event.title,
                description = event.description,
                timeframe =
                    Range.closed(
                        event.start,
                        event.end,
                    ),
                allDay = event.allDay,
                place = event.place,
                virtualEventOverride = override,
                repeat = repetitionMapper.toDatabaseRepetitionConfig(event.recurrence),
            )
        eventRepository.save(entity)

        return eventSeriesMapper.seriesToSeriesDto(entity, calendar.color)
    }

    /**
     * Updates a calendar.
     *
     * Note that this does not allow changing the owner.
     *
     * @param calendarId    The UUID of the calendar.
     * @param request       The client request.
     * @returns A {@link ResponseEntity} that contains the patched entity.
     */
    fun patchCalendar(
        calendarId: UUID,
        request: CalendarDto,
    ): CalendarDto {
        // Get the calendar.
        val calendar = getCalendarByIdWithAccessCheck(calendarId)
        val entity =
            Calendar(
                id = calendarId,
                name = request.name,
                description = request.description,
                owner = calendar.owner,
                color = request.color,
                public = request.isPublic,
            )
        calendarRepository.save(entity)

        return calendarMapper.calendarToCalendarDto(entity)
    }

    /**
     * Fetches a single event from the database.
     *
     * @param calendarId The UUID of the calendar.
     * @param eventId The ID of the event.
     * @return The {@link CalendarSeriesDto}.
     */
    fun getEvent(
        calendarId: UUID,
        eventId: String,
    ): CalendarSeriesDto {
        // Fetch the event
        val calendar = getCalendarByIdWithAccessCheck(calendarId)
        val event = eventRepository.findByIdOrNull(eventId) ?: throw NotFoundException()

        return eventSeriesMapper.seriesToSeriesDto(
            event,
            calendar.color,
        )
    }
}
