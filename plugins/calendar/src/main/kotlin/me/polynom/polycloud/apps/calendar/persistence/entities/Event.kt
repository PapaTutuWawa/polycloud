package me.polynom.polycloud.apps.calendar.persistence.entities

import io.hypersistence.utils.hibernate.type.range.PostgreSQLRangeType
import io.hypersistence.utils.hibernate.type.range.Range
import jakarta.annotation.Nullable
import jakarta.persistence.Column
import jakarta.persistence.Embeddable
import jakarta.persistence.Embedded
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import jakarta.validation.constraints.NotNull
import org.hibernate.annotations.Type
import java.time.ZonedDateTime
import java.util.UUID

@Embeddable
class EventOverride(
    /** The recurring event this one belongs to. */
    @Column(name = "parent_id")
    var parentId: String? = null,
    /** The counter in the sequence that this event replaces. */
    @Column(name = "parent_original_occurence")
    var originalOccurrence: ZonedDateTime,
    @Column(name = "parent_override_type")
    @Enumerated(EnumType.STRING)
    var parentOverrideType: ParentOverrideType,
) {
    enum class ParentOverrideType {
        /** Overrides the attributes of a single event. */
        OVERRIDE,

        /** Marks the event as removed. */
        DELETION,
    }
}

/**
 * Database model for a single event in a calendar.
 *
 * Modeling information: The way an event is supposed to be represented is that
 * the timeframe itself describes the occurrence of the event itself, i.e. if an
 * appointment starts at 11:30 and ends at 12:00, then that's the timeframe. If that
 * appointment repeats daily, then the timeframe is still the same but the information
 * about the repetition is in the repeat config.
 *
 * If an event has a parent, then it is supposed to replace a virtual event in the recurring
 * sequence of the specified parent.
 */
@Entity
@Table(name = "event")
class Event(
    /** The ID of the event. */
    @Id
    var id: String,
    /** The calendar this event belongs to. */
    var calendar: UUID,
    /** Title of the event. */
    @NotNull
    var title: String,
    /** The description of the event. */
    @Nullable
    var description: String?,
    /** Timerange of the event. */
    @NotNull
    @Column(name = "timeframe")
    @Type(PostgreSQLRangeType::class)
    var timeframe: Range<ZonedDateTime>,
    /** Is the event an all-day event? */
    @NotNull
    @Column(name = "all_day")
    var allDay: Boolean,
    /** The place where the event occurs. */
    @Nullable
    var place: String?,
    /** Parent event, if set. Only applicable for repeats. */
    @Nullable
    @Embedded
    var virtualEventOverride: EventOverride?,
    /** Repetition config. */
    @Column(name = "repeat")
    @Embedded
    var repeat: Repetition?,
)
