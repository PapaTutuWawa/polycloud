package me.polynom.polycloud.apps.calendar.api.validator

import me.polynom.polycloud.apps.calendar.api.dto.MonthByDayOfMonthRepeatConfig
import me.polynom.polycloud.apps.calendar.api.dto.RecurrenceDto
import me.polynom.polycloud.apps.calendar.api.dto.RecurrenceEnd
import me.polynom.polycloud.apps.calendar.api.dto.RecurrenceFrequency
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class RecurrenceValidatorTests {
    /** System under test. */
    private val validator: RecurrenceConstraintValidator = RecurrenceConstraintValidator()

    @Test
    fun `daily should accept valid daily configs interval`() {
        val obj =
            RecurrenceDto(
                RecurrenceFrequency.DAILY,
                interval = 1,
                byWeekday = null,
                byMonth = null,
                end = RecurrenceEnd.NeverRecurrenceEnd(),
            )
        assertThat(validator.isValid(obj, null)).isTrue()
    }

    @Test
    fun `daily should accept valid daily configs byWeekday`() {
        val obj =
            RecurrenceDto(
                RecurrenceFrequency.DAILY,
                byWeekday = listOf(1),
                interval = 1,
                byMonth = null,
                end = RecurrenceEnd.NeverRecurrenceEnd(),
            )
        assertThat(validator.isValid(obj, null)).isTrue()
    }

    @Test
    fun `daily should reject empty daily object`() {
        val obj =
            RecurrenceDto(
                RecurrenceFrequency.DAILY,
                interval = 0,
                byWeekday = null,
                byMonth = null,
                end = RecurrenceEnd.NeverRecurrenceEnd(),
            )
        assertThat(validator.isValid(obj, null)).isFalse()
    }

    @Test
    fun `weekly should accept valid weekly configs interval`() {
        val obj =
            RecurrenceDto(
                RecurrenceFrequency.WEEKLY,
                interval = 1,
                byWeekday = listOf(1),
                byMonth = null,
                end = RecurrenceEnd.NeverRecurrenceEnd(),
            )
        assertThat(validator.isValid(obj, null)).isTrue()
    }

    @Test
    fun `weekly should reject empty weekly object`() {
        val obj =
            RecurrenceDto(
                RecurrenceFrequency.WEEKLY,
                interval = null,
                byWeekday = null,
                byMonth = null,
                end = RecurrenceEnd.NeverRecurrenceEnd(),
            )
        assertThat(validator.isValid(obj, null)).isFalse()
    }

    @Test
    fun `monthly should accept valid monthly configs interval`() {
        val obj =
            RecurrenceDto(
                RecurrenceFrequency.MONTHLY,
                interval = 1,
                byWeekday = null,
                byMonth = null,
                end = RecurrenceEnd.NeverRecurrenceEnd(),
            )
        assertThat(validator.isValid(obj, null)).isTrue()
    }

    @Test
    fun `monthly should accept valid monthly configs byMonth`() {
        val obj =
            RecurrenceDto(
                RecurrenceFrequency.MONTHLY,
                byMonth = MonthByDayOfMonthRepeatConfig(),
                interval = null,
                byWeekday = null,
                end = RecurrenceEnd.NeverRecurrenceEnd(),
            )
        assertThat(validator.isValid(obj, null)).isTrue()
    }

    @Test
    fun `monthly should reject empty monthly object`() {
        val obj =
            RecurrenceDto(
                RecurrenceFrequency.MONTHLY,
                interval = null,
                byWeekday = null,
                byMonth = null,
                end = RecurrenceEnd.NeverRecurrenceEnd(),
            )
        assertThat(validator.isValid(obj, null)).isFalse()
    }

    @Test
    fun `yearly should accept valid yearly configs interval`() {
        val obj =
            RecurrenceDto(
                RecurrenceFrequency.YEARLY,
                interval = 1,
                byWeekday = null,
                byMonth = null,
                end = RecurrenceEnd.NeverRecurrenceEnd(),
            )
        assertThat(validator.isValid(obj, null)).isTrue()
    }

    @Test
    fun `yearly should reject empty yearly object`() {
        val obj =
            RecurrenceDto(
                RecurrenceFrequency.YEARLY,
                interval = null,
                byWeekday = null,
                byMonth = null,
                end = RecurrenceEnd.NeverRecurrenceEnd(),
            )
        assertThat(validator.isValid(obj, null)).isFalse()
    }
}
