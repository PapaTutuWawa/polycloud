package me.polynom.polycloud.apps.calendar.service

import me.polynom.polycloud.apps.calendar.api.dto.CalendarEventDto
import me.polynom.polycloud.apps.calendar.api.dto.SeriesInfoDto
import me.polynom.polycloud.apps.calendar.dates.DailyRecurrence
import me.polynom.polycloud.apps.calendar.dates.MonthlyRecurrence
import me.polynom.polycloud.apps.calendar.dates.WeeklyRecurrence
import me.polynom.polycloud.apps.calendar.dates.YearlyRecurrence
import me.polynom.polycloud.apps.calendar.persistence.entities.Event
import me.polynom.polycloud.apps.calendar.persistence.entities.EventOverride
import me.polynom.polycloud.apps.calendar.persistence.entities.MonthlyRepetitionConfig
import me.polynom.polycloud.apps.calendar.persistence.entities.RepeatMode
import me.polynom.polycloud.apps.calendar.persistence.entities.WeeklyRepetitionConfig
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.time.DayOfWeek
import java.time.ZonedDateTime
import java.util.UUID

/**
 * Service that processes virtual events.
 */
@Service
class VirtualEventService {
    /** Logging. */
    private val logger: Logger = LoggerFactory.getLogger(this.javaClass)

    /**
     * Processes an event that has repetitions by computing the virtual events
     * and populating them with the base event's metadata, while also resolving
     * overrides.
     *
     * @param event The event to process.
     * @param viewStart The start of the requested range of events.
     * @param viewEnd The end of the requested range of events.
     * @param overrides A mapping of calendar IDs to virtual event IDs that have an override.
     * @param calendarColors A mapping of calendar IDs to their colors.
     * @return A list of virtual events for the given base event.
     */
    @Suppress("LongMethod")
    fun processEvent(
        event: Event,
        viewStart: ZonedDateTime,
        viewEnd: ZonedDateTime,
        overrides: Map<String, List<Event>>,
        calendarColors: Map<UUID, String>,
    ): List<CalendarEventDto> {
        val recurrence =
            when (event.repeat!!.repeatMode) {
                RepeatMode.YEARLY -> {
                    YearlyRecurrence(
                        event.timeframe.lower(),
                        viewStart,
                        viewEnd,
                        event.repeat!!.repeatUntil,
                        event.repeat!!.repeatTimes,
                    )
                }

                RepeatMode.MONTHLY -> {
                    MonthlyRecurrence(
                        event.timeframe.lower(),
                        viewStart,
                        viewEnd,
                        event.repeat!!.repeatUntil,
                        event.repeat!!.repeatTimes,
                        if ((event.repeat!!.repeatConfig as MonthlyRepetitionConfig?)?.sameDay
                            ?: true
                        ) {
                            MonthlyRecurrence.MonthlyRecurrenceMode.DAY_OF_THE_MONTH
                        } else {
                            MonthlyRecurrence.MonthlyRecurrenceMode.NTH_DAY_OF_THE_MONTH
                        },
                    )
                }

                RepeatMode.WEEKLY -> {
                    WeeklyRecurrence(
                        event.timeframe.lower(),
                        viewStart,
                        viewEnd,
                        event.repeat!!.repeatUntil,
                        event.repeat!!.repeatTimes,
                        (
                            (event.repeat!!.repeatConfig as WeeklyRepetitionConfig?)?.weekdays
                                ?: listOf(
                                    event.timeframe
                                        .lower()
                                        .dayOfWeek.value,
                                )
                        ).map { DayOfWeek.of(it) },
                    )
                }

                RepeatMode.DAILY -> {
                    DailyRecurrence(
                        event.timeframe.lower(),
                        viewStart,
                        viewEnd,
                        event.repeat!!.repeatUntil,
                        event.repeat!!.repeatTimes,
                    )
                }
            }

        logger.debug(
            "Using parameters for recurrence: [{}] [{}] [{}] [{}] [{}]",
            event.timeframe.lower(),
            viewStart,
            viewEnd,
            event.repeat!!.repeatUntil,
            event.repeat!!.repeatTimes,
        )

        val events = mutableListOf<CalendarEventDto>()
        var count = 0
        val hasOverride = overrides.containsKey(event.id)
        while (recurrence.hasNext()) {
            val (_, recurringEvent) = recurrence.next()
            val start =
                recurringEvent
                    .withHour(event.timeframe.lower().hour)
                    .withMinute(event.timeframe.lower().minute)
            val end =
                recurringEvent
                    .withHour(event.timeframe.upper().hour)
                    .withMinute(event.timeframe.upper().minute)

            // Check if there is an override.
            if (hasOverride) {
                val override =
                    overrides[event.id]?.firstOrNull {
                        it.virtualEventOverride!!.originalOccurrence.isEqual(recurringEvent)
                    }
                if (override != null) {
                    // Skip processing if the event was marked as deleted.
                    if (override.virtualEventOverride!!.parentOverrideType == EventOverride.ParentOverrideType.DELETION) {
                        continue
                    }

                    events.addLast(
                        CalendarEventDto(
                            "${event.id};$recurringEvent",
                            override.title,
                            override.description,
                            override.timeframe.lower(),
                            override.timeframe.upper(),
                            override.allDay,
                            override.place,
                            override.calendar,
                            calendarColors[event.calendar]!!,
                            SeriesInfoDto(
                                event.id,
                                true,
                            ),
                        ),
                    )
                    continue
                }
            }

            events.addLast(
                CalendarEventDto(
                    "${event.id};$recurringEvent",
                    event.title,
                    event.description,
                    start,
                    end,
                    event.allDay,
                    event.place,
                    event.calendar,
                    calendarColors[event.calendar]!!,
                    SeriesInfoDto(
                        event.id,
                        false,
                    ),
                ),
            )
            count++
        }
        logger.debug("Generated [{}] events", count)
        return events
    }
}
