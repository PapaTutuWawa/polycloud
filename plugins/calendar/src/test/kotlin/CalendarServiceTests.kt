import jakarta.persistence.EntityManager
import me.polynom.polycloud.apps.calendar.mappers.CalendarEventMapper
import me.polynom.polycloud.apps.calendar.mappers.CalendarMapper
import me.polynom.polycloud.apps.calendar.mappers.CalendarSeriesMapper
import me.polynom.polycloud.apps.calendar.mappers.RepetitionMapper
import me.polynom.polycloud.apps.calendar.persistence.entities.Calendar
import me.polynom.polycloud.apps.calendar.persistence.repository.CalendarRepository
import me.polynom.polycloud.apps.calendar.persistence.repository.EventRepository
import me.polynom.polycloud.apps.calendar.service.CalendarService
import me.polynom.polycloud.apps.calendar.service.VirtualEventService
import me.polynom.polycloud.plugin.auth.UserContext
import me.polynom.polycloud.plugin.auth.dto.AuthVerificationResult
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNull
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.whenever
import org.springframework.transaction.support.TransactionTemplate
import java.util.Optional
import java.util.UUID
import kotlin.test.assertEquals

@ExtendWith(MockitoExtension::class)
class CalendarServiceTests {
    @Mock
    private lateinit var userContext: UserContext

    @Mock
    private lateinit var calendarRepo: CalendarRepository

    @Mock
    private lateinit var eventRepo: EventRepository

    @Mock
    private lateinit var calendarMapper: CalendarMapper

    @Mock
    private lateinit var calendarEventMapper: CalendarEventMapper

    @Mock
    private lateinit var calendarSeriesMapper: CalendarSeriesMapper

    @Mock
    private lateinit var transactionTemplate: TransactionTemplate

    @Mock
    private lateinit var virtualEventService: VirtualEventService

    @Mock
    private lateinit var repetitionMapper: RepetitionMapper

    @Mock
    private lateinit var entityManager: EntityManager

    private val calendarService: CalendarService
        get() =
            CalendarService(
                calendarRepository = calendarRepo,
                eventRepository = eventRepo,
                userContext = userContext,
                calendarMapper = calendarMapper,
                eventMapper = calendarEventMapper,
                eventSeriesMapper = calendarSeriesMapper,
                transactionTemplate = transactionTemplate,
                virtualEventService = virtualEventService,
                repetitionMapper = repetitionMapper,
                entityManager = entityManager,
            )

    @Test
    fun test_getCalenderByIdWithAccessCheck_unauthenticated_calendarExists_nonPublic() {
        val id = UUID.randomUUID()
        val calendar = createCalendar("", false)
        whenever(userContext.getUser()).thenReturn(null)
        whenever(calendarRepo.findById(id)).thenReturn(Optional.of(calendar))

        val response = calendarService.getCalendarByIdWithAccessCheck(id)
        assertNull(response.first)
        assertEquals(403, response.second)
    }

    @Test
    fun test_getCalenderByIdWithAccessCheck_unauthenticated_calendarExists_public() {
        val id = UUID.randomUUID()
        val calendar = createCalendar("", true)
        whenever(userContext.getUser()).thenReturn(null)
        whenever(calendarRepo.findById(id)).thenReturn(Optional.of(calendar))

        val response = calendarService.getCalendarByIdWithAccessCheck(id)
        assertEquals(calendar, response.first)
        assertEquals(200, response.second)
    }

    @Test
    fun test_getCalenderByIdWithAccessCheck_unauthenticated_calendarDoesNotExist() {
        val id = UUID.randomUUID()
        whenever(userContext.getUser()).thenReturn(null)
        whenever(calendarRepo.findById(id)).thenReturn(Optional.empty())

        val response = calendarService.getCalendarByIdWithAccessCheck(id)
        assertNull(response.first)
        assertEquals(403, response.second)
    }

    @Test
    fun test_getCalenderByIdWithAccessCheck_authenticated_calendarExists_owner() {
        val id = UUID.randomUUID()
        val username = "user"
        val calendar = createCalendar(username, false)
        whenever(userContext.getUser()).thenReturn(
            AuthVerificationResult(username, emptyList()),
        )
        whenever(calendarRepo.findById(id)).thenReturn(Optional.of(calendar))

        val response = calendarService.getCalendarByIdWithAccessCheck(id)
        assertEquals(calendar, response.first)
        assertEquals(200, response.second)
    }

    @Test
    fun test_getCalenderByIdWithAccessCheck_authenticated_calendarExists_notOwner_public() {
        val id = UUID.randomUUID()
        val username = "user"
        val calendar = createCalendar("someone-else", true)
        whenever(userContext.getUser()).thenReturn(
            AuthVerificationResult(username, emptyList()),
        )
        whenever(calendarRepo.findById(id)).thenReturn(Optional.of(calendar))

        val response = calendarService.getCalendarByIdWithAccessCheck(id)
        assertEquals(calendar, response.first)
        assertEquals(200, response.second)
    }

    @Test
    fun test_getCalenderByIdWithAccessCheck_authenticated_calendarExists_notOwner_notPublic() {
        val id = UUID.randomUUID()
        val username = "user"
        val calendar = createCalendar("someone-else", false)
        whenever(userContext.getUser()).thenReturn(
            AuthVerificationResult(username, emptyList()),
        )
        whenever(calendarRepo.findById(id)).thenReturn(Optional.of(calendar))

        val response = calendarService.getCalendarByIdWithAccessCheck(id)
        assertNull(response.first)
        assertEquals(404, response.second)
    }

    @Test
    fun test_getCalenderByIdWithAccessCheck_authenticated_calendarExists_doesNotExist() {
        val id = UUID.randomUUID()
        val username = "user"
        whenever(userContext.getUser()).thenReturn(
            AuthVerificationResult(username, emptyList()),
        )
        whenever(calendarRepo.findById(id)).thenReturn(Optional.empty())

        val response = calendarService.getCalendarByIdWithAccessCheck(id)
        assertNull(response.first)
        assertEquals(404, response.second)
    }

    private fun createCalendar(
        owner: String,
        public: Boolean,
    ): Calendar =
        Calendar(
            id = UUID.randomUUID(),
            owner = owner,
            public = public,
            name = "test calendar",
            description = null,
            color = "#ffffff",
        )
}
