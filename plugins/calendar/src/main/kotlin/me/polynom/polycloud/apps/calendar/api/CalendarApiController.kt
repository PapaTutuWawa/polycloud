package me.polynom.polycloud.apps.calendar.api

import io.swagger.v3.oas.annotations.Operation
import me.polynom.polycloud.apps.calendar.api.dto.CalendarCreationRequestDto
import me.polynom.polycloud.apps.calendar.api.dto.CalendarDto
import me.polynom.polycloud.apps.calendar.api.dto.CalendarEventDto
import me.polynom.polycloud.apps.calendar.api.dto.CalendarEventListingRequestDto
import me.polynom.polycloud.apps.calendar.api.dto.CalendarSeriesDto
import me.polynom.polycloud.apps.calendar.api.dto.EventCreationRequestDto
import me.polynom.polycloud.apps.calendar.api.validator.RealEventId
import me.polynom.polycloud.apps.calendar.exceptions.ErrorCodes
import me.polynom.polycloud.apps.calendar.exceptions.NotFoundException
import me.polynom.polycloud.apps.calendar.exceptions.PermissionDeniedException
import me.polynom.polycloud.apps.calendar.service.CalendarService
import me.polynom.polycloud.plugin.dto.ErrorDto
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.CrossOrigin
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

/**
 * Rest controller for the main API.
 */
@RestController
@RequestMapping("/api/apps/calendar")
@CrossOrigin
class CalendarApiController(
    /** The logic implementation of the API. */
    private val service: CalendarService,
) {
    /**
     * Exception handler for {@link PermissionDeniedException} exceptions.
     *
     * @param exc The raised exception.
     * @return An error DTO with an appropriate status code.
     */
    @ExceptionHandler(PermissionDeniedException::class)
    fun permissionDeniedHandler(exc: PermissionDeniedException): ResponseEntity<ErrorDto> =
        ResponseEntity
            .status(HttpStatus.FORBIDDEN)
            .body(
                ErrorDto(
                    "me.polynom.calendar",
                    errorCode = ErrorCodes.PERMISSION_DENIED.value,
                ),
            )

    /**
     * Exception handler for {@link NotFoundException} exceptions.
     *
     * @param exc The raised exception.
     * @return An error DTO with an appropriate status code.
     */
    @ExceptionHandler(NotFoundException::class)
    fun notFoundHandler(exc: NotFoundException): ResponseEntity<ErrorDto> =
        ResponseEntity
            .status(HttpStatus.NOT_FOUND)
            .body(
                ErrorDto(
                    "me.polynom.calendar",
                    errorCode = ErrorCodes.NOT_FOUND.value,
                ),
            )

    @Operation(summary = "Returns a list of all calendars that this user owns.")
    @GetMapping("/calendars", produces = [MediaType.APPLICATION_JSON_VALUE])
    fun getCalendars(): List<CalendarDto> = service.getCalendars()

    @Operation(summary = "Creates a calendar.")
    @PostMapping("/calendar")
    @ResponseStatus(HttpStatus.CREATED)
    fun postCalendar(
        @RequestBody calendar: CalendarCreationRequestDto,
    ): CalendarDto = service.createCalendar(calendar)

    @Operation(summary = "Gets a calendar by its ID.")
    @GetMapping("/calendar/{id}")
    @ResponseStatus(HttpStatus.OK)
    fun getCalendarById(
        @PathVariable id: UUID,
    ): CalendarDto = service.getCalendarById(id)

    @Operation(summary = "Deletes a calendar.")
    @DeleteMapping("/calendar/{calendarId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deleteCalendar(
        @PathVariable calendarId: UUID,
    ) = service.deleteCalendar(calendarId)

    @Operation(summary = "Patches a calendar.")
    @PatchMapping("/calendar/{calendarId}")
    @ResponseStatus(HttpStatus.OK)
    fun patchCalendar(
        @PathVariable calendarId: UUID,
        @RequestBody calendar: CalendarDto,
    ): CalendarDto = service.patchCalendar(calendarId, calendar)

    @Operation(summary = "Creates an event.")
    @PostMapping("/calendar/{calendarId}/event")
    @ResponseStatus(HttpStatus.CREATED)
    fun createEvent(
        @PathVariable calendarId: UUID,
        @RequestBody request: EventCreationRequestDto,
    ): CalendarSeriesDto = service.createEvent(calendarId, request)

    @Operation(summary = "Updates an event.")
    @PatchMapping("/calendar/{calendarId}/event")
    @ResponseStatus(HttpStatus.OK)
    fun patchEvent(
        @PathVariable calendarId: UUID,
        @RequestBody event: CalendarSeriesDto,
    ): CalendarSeriesDto = service.patchEvent(calendarId, event)

    @Operation(summary = "Deletes an event.")
    @DeleteMapping("/calendar/{calendarId}/event/{eventId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deleteEvent(
        @PathVariable calendarId: UUID,
        @PathVariable eventId: String,
    ) = service.deleteEvent(calendarId, eventId)

    @Operation(summary = "Retrieves a single series event.")
    @GetMapping("/calendar/{calendarId}/event/{eventId}")
    @ResponseStatus(HttpStatus.OK)
    fun getEvent(
        @PathVariable calendarId: UUID,
        @PathVariable @RealEventId eventId: String,
    ): CalendarSeriesDto = service.getEvent(calendarId, eventId)

    @Operation(summary = "Lists events in multiple calendars.")
    @PostMapping("/calendar/events")
    @ResponseStatus(HttpStatus.OK)
    fun getEventsForMultipleCalendars(
        @RequestBody request: CalendarEventListingRequestDto,
        @RequestParam("start") start: Long,
        @RequestParam("end") end: Long,
        @RequestParam("tz") timezone: String,
    ): List<CalendarEventDto> = service.getEventsForMultipleCalendars(request, start, end, timezone)
}
