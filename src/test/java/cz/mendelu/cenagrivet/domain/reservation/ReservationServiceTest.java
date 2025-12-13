package cz.mendelu.cenagrivet.domain.reservation;

import cz.mendelu.cenagrivet.domain.project.Project;
import cz.mendelu.cenagrivet.domain.project.ProjectService;
import cz.mendelu.cenagrivet.domain.reservation.device.Device;
import cz.mendelu.cenagrivet.domain.reservation.device.DeviceRepository;
import cz.mendelu.cenagrivet.domain.users.User;
import cz.mendelu.cenagrivet.domain.users.UserService;
import cz.mendelu.cenagrivet.utils.exceptions.ConflictException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit testy pro ReservationService.
 * Pokryva opakovane rezervace, konflikty a force-create.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("ReservationService")
class ReservationServiceTest {

    @Mock
    private ReservationRepository reservationRepository;
    @Mock
    private DeviceRepository deviceRepository;
    @Mock
    private ProjectService projectService;
    @Mock
    private UserService userService;

    private ReservationService service;

    private static final ZoneId ZONE = ZoneId.of("Europe/Prague");

    @BeforeEach
    void setUp() {
        service = new ReservationService(reservationRepository, deviceRepository, projectService, userService);
    }

    // pomocna metoda pro vytvoreni requestu
    private ReservationRequest createRequest(Long start, Long end, RecurrenceRequest recurrence) {
        ReservationRequest req = new ReservationRequest();
        req.setTitle("Test rezervace");
        req.setStartTime(start);
        req.setEndTime(end);
        req.setProjectId(1L);
        req.setDeviceCode("DLS-1");
        req.setUsername("tester");
        req.setRecurrence(recurrence);
        return req;
    }

    // pomocna metoda pro setup mocku
    private void setupMocks() {
        Project project = new Project();
        project.setId(1L);
        when(projectService.getProjectById(1L)).thenReturn(Optional.of(project));

        Device device = new Device();
        device.setId(1L);
        device.setCode("DLS-1");
        when(deviceRepository.findByCode("DLS-1")).thenReturn(Optional.of(device));

        User user = new User();
        user.setUsername("tester");
        when(userService.findByUsername("tester")).thenReturn(Optional.of(user));
    }

    @Nested
    @DisplayName("createWithRecurrence() - bez opakovani")
    class SingleEventTests {

        @Test
        @DisplayName("bez recurrence vytvori jednu rezervaci")
        void singleEventCreation() {
            setupMocks();
            when(reservationRepository.existsOverlapForDevice(anyString(), anyLong(), anyLong(), isNull()))
                    .thenReturn(false);

            long start = System.currentTimeMillis();
            long end = start + 3600_000; // +1 hodina
            ReservationRequest req = createRequest(start, end, null);

            List<Reservation> result = service.createWithRecurrence(req);

            assertEquals(1, result.size());
            assertNull(result.get(0).getSeriesId(), "single event nema mit seriesId");
            verify(reservationRepository).saveAll(anyList());
        }

        @Test
        @DisplayName("single event ma spravny cas")
        void singleEventHasCorrectTimes() {
            setupMocks();
            when(reservationRepository.existsOverlapForDevice(anyString(), anyLong(), anyLong(), isNull()))
                    .thenReturn(false);

            long start = 1702000000000L;
            long end = 1702003600000L;
            ReservationRequest req = createRequest(start, end, null);

            List<Reservation> result = service.createWithRecurrence(req);

            assertEquals(start, result.get(0).getStartTime());
            assertEquals(end, result.get(0).getEndTime());
        }
    }

    @Nested
    @DisplayName("createWithRecurrence() - s opakovanim")
    class RecurrenceTests {

        @Test
        @DisplayName("DAILY count=5 vytvori 5 rezervaci")
        void dailyRecurrence5Times() {
            setupMocks();
            when(reservationRepository.existsOverlapForDevice(anyString(), anyLong(), anyLong(), isNull()))
                    .thenReturn(false);

            long start = 1702000000000L;
            long end = start + 3600_000;

            RecurrenceRequest recurrence = new RecurrenceRequest();
            recurrence.setRecurrenceType("DAILY");
            recurrence.setCount(5);

            ReservationRequest req = createRequest(start, end, recurrence);
            List<Reservation> result = service.createWithRecurrence(req);

            assertEquals(5, result.size());
            assertNotNull(result.get(0).getSeriesId());
            // vsechny maji stejne seriesId
            String seriesId = result.get(0).getSeriesId();
            assertTrue(result.stream().allMatch(r -> seriesId.equals(r.getSeriesId())));
        }

        @Test
        @DisplayName("WEEKLY count=4 vytvori 4 rezervace po 7 dnech")
        void weeklyRecurrence4Times() {
            setupMocks();
            when(reservationRepository.existsOverlapForDevice(anyString(), anyLong(), anyLong(), isNull()))
                    .thenReturn(false);

            ZonedDateTime startZdt = ZonedDateTime.of(2024, 1, 1, 10, 0, 0, 0, ZONE);
            long start = startZdt.toInstant().toEpochMilli();
            long end = start + 3600_000;

            RecurrenceRequest recurrence = new RecurrenceRequest();
            recurrence.setRecurrenceType("WEEKLY");
            recurrence.setCount(4);

            ReservationRequest req = createRequest(start, end, recurrence);
            List<Reservation> result = service.createWithRecurrence(req);

            assertEquals(4, result.size());

            // overime ze jsou po 7 dnech
            for (int i = 1; i < result.size(); i++) {
                ZonedDateTime prev = Instant.ofEpochMilli(result.get(i - 1).getStartTime()).atZone(ZONE);
                ZonedDateTime curr = Instant.ofEpochMilli(result.get(i).getStartTime()).atZone(ZONE);
                assertEquals(7, java.time.Duration.between(prev, curr).toDays());
            }
        }

        @Test
        @DisplayName("count > 52 je oriznuto na MAX_OCCURRENCES")
        void maxOccurrencesLimit() {
            setupMocks();
            when(reservationRepository.existsOverlapForDevice(anyString(), anyLong(), anyLong(), isNull()))
                    .thenReturn(false);

            long start = System.currentTimeMillis();
            long end = start + 3600_000;

            RecurrenceRequest recurrence = new RecurrenceRequest();
            recurrence.setRecurrenceType("DAILY");
            recurrence.setCount(100); // vice nez MAX_OCCURRENCES (52)

            ReservationRequest req = createRequest(start, end, recurrence);
            List<Reservation> result = service.createWithRecurrence(req);

            assertEquals(52, result.size(), "melo by byt oriznuto na 52");
        }

        @Test
        @DisplayName("until date zastavi generovani")
        void untilDateStopsGeneration() {
            setupMocks();
            when(reservationRepository.existsOverlapForDevice(anyString(), anyLong(), anyLong(), isNull()))
                    .thenReturn(false);

            ZonedDateTime startZdt = ZonedDateTime.of(2024, 1, 1, 10, 0, 0, 0, ZONE);
            long start = startZdt.toInstant().toEpochMilli();
            long end = start + 3600_000;

            // until je za 10 dny, ale daily by vytvorilo 52
            ZonedDateTime untilZdt = startZdt.plusDays(10);

            RecurrenceRequest recurrence = new RecurrenceRequest();
            recurrence.setRecurrenceType("DAILY");
            recurrence.setUntil(untilZdt.toInstant().toEpochMilli());

            ReservationRequest req = createRequest(start, end, recurrence);
            List<Reservation> result = service.createWithRecurrence(req);

            assertEquals(11, result.size(), "den 0 az den 10 = 11 rezervaci");
        }
    }

    @Nested
    @DisplayName("createWithRecurrence() - konflikty")
    class ConflictTests {

        @Test
        @DisplayName("konflikt vraci ConflictException")
        void conflictThrowsException() {
            setupMocks();
            when(reservationRepository.existsOverlapForDevice(anyString(), anyLong(), anyLong(), isNull()))
                    .thenReturn(true); // konflikt existuje

            long start = System.currentTimeMillis();
            long end = start + 3600_000;
            ReservationRequest req = createRequest(start, end, null);

            ConflictException ex = assertThrows(ConflictException.class,
                    () -> service.createWithRecurrence(req));

            assertTrue(ex.getMessage().contains("Device is already reserved"));
            verify(reservationRepository, never()).saveAll(anyList());
        }

        @Test
        @DisplayName("force=true obchazi konflikt")
        void forceBypassesConflict() {
            setupMocks();
            // Nemusite stubbovat existsOverlapForDevice - s force=true se vubec nevola

            long start = System.currentTimeMillis();
            long end = start + 3600_000;
            ReservationRequest req = createRequest(start, end, null);
            // nastav force
            try {
                var forceField = ReservationRequest.class.getDeclaredField("force");
                forceField.setAccessible(true);
                forceField.set(req, true);
            } catch (Exception e) {
                fail("Nelze nastavit force field");
            }

            List<Reservation> result = service.createWithRecurrence(req);

            assertEquals(1, result.size());
            verify(reservationRepository).saveAll(anyList());
            // overime ze se konflikt check vubec nevolal
            verify(reservationRepository, never()).existsOverlapForDevice(anyString(), anyLong(), anyLong(), any());
        }

        @Test
        @DisplayName("castecny konflikt v serii - nic se neulozi")
        void partialConflictRollsBack() {
            setupMocks();
            // prvni 2 ok, treti konflikt
            when(reservationRepository.existsOverlapForDevice(anyString(), anyLong(), anyLong(), isNull()))
                    .thenReturn(false)
                    .thenReturn(false)
                    .thenReturn(true);

            long start = System.currentTimeMillis();
            long end = start + 3600_000;

            RecurrenceRequest recurrence = new RecurrenceRequest();
            recurrence.setRecurrenceType("DAILY");
            recurrence.setCount(5);

            ReservationRequest req = createRequest(start, end, recurrence);

            assertThrows(ConflictException.class, () -> service.createWithRecurrence(req));
            verify(reservationRepository, never()).saveAll(anyList());
        }
    }

    @Nested
    @DisplayName("deleteSeries()")
    class DeleteSeriesTests {

        @Test
        @DisplayName("smaze vsechny rezervace se stejnym seriesId")
        void deleteSeriesRemovesAll() {
            String seriesId = "test-series-id";
            service.deleteSeries(seriesId);
            verify(reservationRepository).deleteBySeriesId(seriesId);
        }

        @Test
        @DisplayName("null seriesId vyhodi IllegalArgumentException")
        void nullSeriesIdThrows() {
            assertThrows(IllegalArgumentException.class, () -> service.deleteSeries(null));
        }

        @Test
        @DisplayName("prazdny seriesId vyhodi IllegalArgumentException")
        void emptySeriesIdThrows() {
            assertThrows(IllegalArgumentException.class, () -> service.deleteSeries("  "));
        }
    }
}
