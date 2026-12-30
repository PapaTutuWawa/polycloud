package me.polynom.polycloud.apps.calendar.api.validator

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock

class RealEventIdValidatorTests {
    /** System under test. */
    private val validator = RealEventIdConstraintValidator()

    @Test
    fun `test valid real ID`() {
        assertThat(
            validator.isValid(
                "b7d75545-27b6-4101-897d-da725c26eb50",
                mock(),
            ),
        ).isTrue()
    }

    @Test
    fun `test virtual ID`() {
        assertThat(
            validator.isValid(
                "b7d75545-27b6-4101-897d-da725c26eb50;2026-12-31T00:00:00+00:00",
                mock(),
            ),
        ).isFalse()
    }
}
