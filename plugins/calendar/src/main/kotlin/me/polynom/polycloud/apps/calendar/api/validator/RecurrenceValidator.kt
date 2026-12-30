package me.polynom.polycloud.apps.calendar.api.validator

import jakarta.validation.Constraint
import jakarta.validation.ConstraintValidator
import jakarta.validation.ConstraintValidatorContext
import me.polynom.polycloud.apps.calendar.api.dto.RecurrenceDto
import me.polynom.polycloud.apps.calendar.api.dto.RecurrenceFrequency
import org.springframework.validation.Errors
import org.springframework.validation.Validator

@Constraint(validatedBy = [RecurrenceConstraintValidator::class])
@Target(AnnotationTarget.FIELD)
@Retention(AnnotationRetention.RUNTIME)
annotation class RecurrenceConstraint

/**
 * MVC validator for recurrence DTO.
 */
class RecurrenceConstraintValidator : ConstraintValidator<RecurrenceConstraint, RecurrenceDto> {
    @Suppress("CyclomaticComplexMethod")
    override fun isValid(
        dto: RecurrenceDto,
        context: ConstraintValidatorContext?,
    ): Boolean {
        // Check that everything is set for the recurrence types.
        when (dto.frequency) {
            RecurrenceFrequency.DAILY -> {
                // byWeekday or interval must be set
                if (dto.byWeekday == null && dto.interval == null) {
                    return false
                }

                // interval must be larger than 1.
                if (dto.interval != null && dto.interval < 1) {
                    return false
                }
            }

            RecurrenceFrequency.WEEKLY -> {
                // interval must be set.
                if (dto.interval == null) {
                    return false
                }

                // interval must be larger than 1.
                if (dto.interval < 1) {
                    return false
                }
            }

            RecurrenceFrequency.MONTHLY -> {
                if (dto.byMonth == null && dto.interval == null) {
                    return false
                } else if (dto.byMonth != null && dto.interval != null) {
                    return false
                }
            }

            RecurrenceFrequency.YEARLY -> {
                if (dto.interval == null) {
                    return false
                }
            }
        }

        return true
    }
}
