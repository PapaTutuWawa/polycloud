package me.polynom.polycloud.apps.calendar.mappers

import me.polynom.polycloud.apps.calendar.api.dto.CalendarEventDto
import me.polynom.polycloud.apps.calendar.persistence.entities.Event
import org.mapstruct.Mapper
import org.mapstruct.Mapping
import org.mapstruct.MappingConstants
import org.mapstruct.ReportingPolicy

/**
 * Mapper for calendar events.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.IGNORE)
interface CalendarEventMapper {
    /**
     * Maps an event to an event DTO.
     *
     * @param event The event to map.
     * @param color The calendar's color.
     * @return The {@link CalendarEventDto}.
     */
    @Mapping(target = "start", expression = "java(event.getTimeframe().lower())")
    @Mapping(target = "end", expression = "java(event.getTimeframe().upper())")
    @Mapping(target = "color", expression = "java(color)")
    fun eventToEventDto(
        event: Event,
        color: String,
    ): CalendarEventDto
}
