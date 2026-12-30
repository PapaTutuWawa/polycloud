package me.polynom.polycloud.apps.calendar.api.validator

import jakarta.validation.Constraint
import jakarta.validation.ConstraintValidator
import jakarta.validation.ConstraintValidatorContext
import jakarta.validation.Payload
import kotlin.reflect.KClass

/**
 * Validation annotation that ensures that a provided ID string is a real event ID, i.e. does
 * not contain a semicolon, which would indicate a virtual event ID.
 */
@MustBeDocumented
@Constraint(validatedBy = [RealEventIdConstraintValidator::class])
@Target(AnnotationTarget.VALUE_PARAMETER)
@Retention(AnnotationRetention.RUNTIME)
annotation class RealEventId(
    val message: String = "lol",
    val groups: Array<KClass<*>> = [],
    val payload: Array<KClass<out Payload>> = [],
)

/**
 * MVC validator for event IDs that mus be real events.
 */
class RealEventIdConstraintValidator : ConstraintValidator<RealEventId, String> {
    override fun isValid(
        value: String,
        context: ConstraintValidatorContext,
    ): Boolean = !value.contains(";")
}
