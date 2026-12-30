package me.polynom.polycloud.apps.calendar.mappers

import me.polynom.polycloud.apps.calendar.api.dto.MonthByDayOfMonthRepeatConfig
import me.polynom.polycloud.apps.calendar.api.dto.MonthByWeekdayRepeatConfig
import me.polynom.polycloud.apps.calendar.api.dto.RecurrenceDto
import me.polynom.polycloud.apps.calendar.api.dto.RecurrenceEnd
import me.polynom.polycloud.apps.calendar.api.dto.RecurrenceFrequency
import me.polynom.polycloud.apps.calendar.persistence.entities.MonthlyRepetitionConfig
import me.polynom.polycloud.apps.calendar.persistence.entities.RepeatMode
import me.polynom.polycloud.apps.calendar.persistence.entities.Repetition
import me.polynom.polycloud.apps.calendar.persistence.entities.WeeklyRepetitionConfig
import org.springframework.stereotype.Component

/**
 * A mapper for the transition between the API DTO repetition config and
 * the database entity repetition config.
 */
@Component
class RepetitionMapper {
    /**
     * Maps the recurrence DTO to the entity model.
     *
     * @param config The nullable recurrence request.
     * @return The database entity or null, if config was null.
     */
    @Suppress("CyclomaticComplexMethod")
    fun toDatabaseRepetitionConfig(config: RecurrenceDto?): Repetition? {
        if (config == null) {
            return null
        }

        val repeatMode =
            when (config.frequency) {
                RecurrenceFrequency.DAILY -> RepeatMode.DAILY
                RecurrenceFrequency.WEEKLY -> RepeatMode.WEEKLY
                RecurrenceFrequency.MONTHLY -> RepeatMode.MONTHLY
                RecurrenceFrequency.YEARLY -> RepeatMode.YEARLY
            }

        val repeatUntil =
            when (config.end) {
                is RecurrenceEnd.NeverRecurrenceEnd -> null
                is RecurrenceEnd.UntilRecurrenceEnd -> config.end.until
                is RecurrenceEnd.CountRecurrenceEnd -> null
            }
        val repeatTimes =
            when (config.end) {
                is RecurrenceEnd.NeverRecurrenceEnd -> null
                is RecurrenceEnd.UntilRecurrenceEnd -> null
                is RecurrenceEnd.CountRecurrenceEnd -> config.end.count
            }
        val repeatConfig =
            when (config.frequency) {
                RecurrenceFrequency.WEEKLY -> {
                    WeeklyRepetitionConfig(
                        config.byWeekday!!,
                    )
                }

                RecurrenceFrequency.MONTHLY -> {
                    MonthlyRepetitionConfig(
                        config.byMonth is MonthByDayOfMonthRepeatConfig,
                    )
                }

                else -> {
                    null
                }
            }

        return Repetition(
            repeatMode,
            repeatTimes,
            repeatUntil,
            null,
            repeatConfig,
        )
    }

    /**
     * Maps a database repetition entity to the recurrence DTO.
     *
     * @param repetition The database entity.
     * @return The recurrence DTO or null, if repetition was null.
     */
    fun fromDatabaseRepetition(repetition: Repetition?): RecurrenceDto? {
        if (repetition == null) {
            return null
        }

        val frequency =
            when (repetition.repeatMode) {
                RepeatMode.DAILY -> RecurrenceFrequency.DAILY
                RepeatMode.WEEKLY -> RecurrenceFrequency.WEEKLY
                RepeatMode.MONTHLY -> RecurrenceFrequency.MONTHLY
                RepeatMode.YEARLY -> RecurrenceFrequency.YEARLY
            }

        val byWeekday =
            when (repetition.repeatMode) {
                RepeatMode.WEEKLY -> (repetition.repeatConfig!! as WeeklyRepetitionConfig).weekdays
                else -> null
            }
        val byMonth =
            when (repetition.repeatMode) {
                RepeatMode.MONTHLY -> {
                    when ((repetition.repeatConfig as MonthlyRepetitionConfig?)?.sameDay) {
                        true -> MonthByDayOfMonthRepeatConfig()
                        false, null -> MonthByWeekdayRepeatConfig()
                    }
                }

                else -> {
                    null
                }
            }

        val end =
            if (repetition.repeatTimes != null) {
                RecurrenceEnd.CountRecurrenceEnd(repetition.repeatTimes!!)
            } else if (repetition.repeatUntil != null) {
                RecurrenceEnd.UntilRecurrenceEnd(repetition.repeatUntil!!)
            } else {
                RecurrenceEnd.NeverRecurrenceEnd()
            }

        return RecurrenceDto(
            frequency,
            1,
            byWeekday,
            byMonth,
            end,
        )
    }
}
