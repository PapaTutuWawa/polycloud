package me.polynom.polycloud.apps.calendar.mappers

import me.polynom.polycloud.apps.calendar.api.dto.CalendarSeriesDto
import me.polynom.polycloud.apps.calendar.persistence.entities.Event
import org.mapstruct.Mapper
import org.mapstruct.Mapping
import org.mapstruct.MappingConstants
import org.springframework.beans.factory.annotation.Autowired

/**
 * Mapper for series.
 */
@Mapper(
    componentModel = MappingConstants.ComponentModel.SPRING,
    uses = [RepetitionMapper::class],
)
abstract class CalendarSeriesMapper {
    /** The mapper component for the recurrence config. */
    @Autowired protected lateinit var repetitionMapper: RepetitionMapper

    /**
     * Maps an event to a series DTO.
     *
     * @param event The event to map.
     * @param color The calendar's color.
     * @return The {@link CalendarSeriesDto}.
     */
    @Mapping(target = "start", expression = "java(event.getTimeframe().lower())")
    @Mapping(target = "end", expression = "java(event.getTimeframe().upper())")
    @Mapping(target = "color", expression = "java(color)")
    @Mapping(target = "recurrence", expression = "java(repetitionMapper.fromDatabaseRepetition(event.getRepeat()))")
    abstract fun seriesToSeriesDto(
        event: Event,
        color: String,
    ): CalendarSeriesDto
}
