package me.polynom.polycloud.apps.calendar.api.dto

import com.fasterxml.jackson.annotation.JsonSubTypes
import com.fasterxml.jackson.annotation.JsonTypeInfo
import java.time.DayOfWeek
import java.time.ZonedDateTime
import java.util.Date

/**
 * Base DTO for information on when an event ends.
 */
@JsonTypeInfo(
    use = JsonTypeInfo.Id.NAME,
    include = JsonTypeInfo.As.PROPERTY,
    property = "type",
)
@JsonSubTypes(
    JsonSubTypes.Type(
        name = "NEVER",
        value = RecurrenceEnd.NeverRecurrenceEnd::class,
    ),
    JsonSubTypes.Type(
        name = "COUNT",
        value = RecurrenceEnd.CountRecurrenceEnd::class,
    ),
    JsonSubTypes.Type(
        name = "UNTIL",
        value = RecurrenceEnd.UntilRecurrenceEnd::class,
    ),
)
sealed class RecurrenceEnd {
    /**
     * The event never stops repeating.
     */
    class NeverRecurrenceEnd : RecurrenceEnd()

    /**
     * The event stop repeating after the n-th repetition.
     */
    class CountRecurrenceEnd(
        /** The number of repetitions. */
        val count: Int,
    ) : RecurrenceEnd()

    class UntilRecurrenceEnd(
        /** The end date of the repetition. */
        val until: ZonedDateTime,
    ) : RecurrenceEnd()
}

enum class RecurrenceFrequency {
    DAILY,
    WEEKLY,
    MONTHLY,
    YEARLY,
}

/**
 * Base DTO for information on monthly recurrence information.
 */
@JsonTypeInfo(
    use = JsonTypeInfo.Id.NAME,
    include = JsonTypeInfo.As.PROPERTY,
    property = "type",
)
@JsonSubTypes(
    JsonSubTypes.Type(
        name = "dayOfMonth",
        value = MonthByDayOfMonthRepeatConfig::class,
    ),
    JsonSubTypes.Type(
        name = "dayOfWeek",
        value = MonthByWeekdayRepeatConfig::class,
    ),
)
abstract class BaseMonthRepeatConfig

/**
 * Config for month repetitions where the event repeats on the same date each month.
 */
class MonthByDayOfMonthRepeatConfig : BaseMonthRepeatConfig()

class MonthByWeekdayRepeatConfig : BaseMonthRepeatConfig()

/**
 * DTO for information on recurrence information.
 */
data class RecurrenceDto(
    /** The frequency at which to repeat. */
    val frequency: RecurrenceFrequency,
    /** The interval at which the event repeats, i.e. every n-th day. */
    val interval: Int? = null,
    /** The weekdays on which the event repeats. */
    val byWeekday: List<Int>? = null,
    /** The month repeats. */
    val byMonth: BaseMonthRepeatConfig? = null,
    /** The end of the recurrence. */
    val end: RecurrenceEnd,
)
