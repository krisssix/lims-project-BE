package cz.mendelu.cenagrivet.domain.reservation;

import cz.mendelu.cenagrivet.domain.project.Project;
import cz.mendelu.cenagrivet.domain.project.ProjectService;
import cz.mendelu.cenagrivet.domain.reservation.device.Device;
import cz.mendelu.cenagrivet.domain.reservation.device.DeviceRepository;
import cz.mendelu.cenagrivet.domain.users.User;
import cz.mendelu.cenagrivet.domain.users.UserService;
import cz.mendelu.cenagrivet.utils.exceptions.ConflictException;
import cz.mendelu.cenagrivet.utils.exceptions.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class ReservationService {

    private static final int MAX_OCCURRENCES = 52; // Max weekly for a year
    private static final ZoneId ZONE = ZoneId.of("Europe/Prague"); // Lab timezone

    private final ReservationRepository reservationRepository;
    private final DeviceRepository deviceRepository;
    private final ProjectService projectService;
    private final UserService userService;

    public ReservationService(ReservationRepository reservationRepository,
            DeviceRepository deviceRepository,
            ProjectService projectService,
            UserService userService) {
        this.reservationRepository = reservationRepository;
        this.deviceRepository = deviceRepository;
        this.projectService = projectService;
        this.userService = userService;
    }

    public Reservation create(Reservation r) {
        return reservationRepository.save(r);
    }

    /**
     * Creates reservations with optional recurrence.
     * If recurrence is null, creates a single reservation.
     * If recurrence is set, generates all occurrences and saves them atomically.
     */
    @Transactional
    public List<Reservation> createWithRecurrence(ReservationRequest req) {
        // Validate dependencies
        Project project = projectService.getProjectById(req.getProjectId())
                .orElseThrow(() -> new NotFoundException("Project not found"));
        Device device = deviceRepository.findByCode(req.getDeviceCode())
                .orElseThrow(() -> new NotFoundException("Device not found"));
        User owner = userService.findByUsername(req.getUsername())
                .orElseThrow(() -> new NotFoundException("User not found"));

        if (req.getStartTime() == null || req.getEndTime() == null || req.getEndTime() <= req.getStartTime()) {
            throw new IllegalArgumentException("endTime must be greater than startTime");
        }

        long durationMs = req.getEndTime() - req.getStartTime();

        // Generate occurrences
        List<Long[]> occurrences = generateOccurrences(req.getStartTime(), durationMs, req.getRecurrence());

        // Check all for conflicts BEFORE saving any - but skip if force=true
        if (!req.isForce()) {
            for (Long[] times : occurrences) {
                boolean overlap = reservationRepository.existsOverlapForDevice(device.getCode(), times[0], times[1],
                        null);
                if (overlap) {
                    LocalDateTime conflictDate = LocalDateTime.ofInstant(Instant.ofEpochMilli(times[0]), ZONE);
                    throw new ConflictException("Device is already reserved on " + conflictDate.toLocalDate());
                }
            }
        }

        // All clear (or force=true), create reservations
        String seriesId = occurrences.size() > 1 ? UUID.randomUUID().toString() : null;
        List<Reservation> created = new ArrayList<>();

        for (Long[] times : occurrences) {
            Reservation r = new Reservation();
            r.setTitle(req.getTitle());
            r.setStartTime(times[0]);
            r.setEndTime(times[1]);
            r.setProject(project);
            r.setDevice(device);
            r.setOwner(owner);
            r.setNote(req.getNote());
            r.setSeriesId(seriesId);
            created.add(r);
        }

        reservationRepository.saveAll(created);
        return created;
    }

    /**
     * Generates start/end times for all occurrences based on recurrence rule.
     */
    private List<Long[]> generateOccurrences(Long startTimeMs, long durationMs, RecurrenceRequest recurrence) {
        List<Long[]> occurrences = new ArrayList<>();

        // No recurrence = single event
        if (recurrence == null || recurrence.getRecurrenceType() == null) {
            occurrences.add(new Long[] { startTimeMs, startTimeMs + durationMs });
            return occurrences;
        }

        ZonedDateTime startZdt = Instant.ofEpochMilli(startTimeMs).atZone(ZONE);
        int interval = recurrence.getInterval() != null ? recurrence.getInterval() : 1;
        int maxCount = recurrence.getCount() != null ? Math.min(recurrence.getCount(), MAX_OCCURRENCES)
                : MAX_OCCURRENCES;
        Long untilMs = recurrence.getUntil();

        ZonedDateTime current = startZdt;
        int count = 0;

        while (count < maxCount) {
            long currentStartMs = current.toInstant().toEpochMilli();
            long currentEndMs = currentStartMs + durationMs;

            // Check if we passed the 'until' date
            if (untilMs != null && currentStartMs > untilMs) {
                break;
            }

            occurrences.add(new Long[] { currentStartMs, currentEndMs });
            count++;

            // Move to next occurrence
            current = switch (recurrence.getRecurrenceType().toUpperCase()) {
                case "DAILY" -> current.plusDays(interval);
                case "WEEKLY" -> current.plusWeeks(interval);
                case "MONTHLY" -> current.plusMonths(interval);
                case "YEARLY" -> current.plusYears(interval);
                default -> current.plusWeeks(interval); // Default to weekly
            };
        }

        return occurrences;
    }

    public List<Reservation> list(Long projectId, Long fromTs, Long toTs, List<String> deviceCodes) {
        if (deviceCodes == null || deviceCodes.isEmpty()) {
            return reservationRepository.findOverlappingInProject(projectId, fromTs, toTs);
        }
        return reservationRepository.findOverlappingInProjectFiltered(projectId, fromTs, toTs, deviceCodes);
    }

    public void delete(Long id) {
        reservationRepository.deleteById(id);
    }

    @Transactional
    public void deleteAll(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        reservationRepository.deleteAllById(ids);
    }

    /**
     * Deletes all reservations in a series.
     */
    @Transactional
    public void deleteSeries(String seriesId) {
        if (seriesId == null || seriesId.isBlank()) {
            throw new IllegalArgumentException("seriesId is required");
        }
        reservationRepository.deleteBySeriesId(seriesId);
    }

    public Reservation buildAndValidate(String title, Long start, Long end, Long projectId, String deviceCode,
            String username, String note) {
        if (start == null || end == null || end <= start) {
            throw new IllegalArgumentException("endTime must be greater than startTime");
        }
        Reservation r = new Reservation();
        r.setTitle(title);
        r.setStartTime(start);
        r.setEndTime(end);
        r.setProject(
                projectService.getProjectById(projectId).orElseThrow(() -> new NotFoundException("Project not found")));
        Device device = deviceRepository.findByCode(deviceCode)
                .orElseThrow(() -> new NotFoundException("Device not found"));
        r.setDevice(device);
        User owner = userService.findByUsername(username).orElseThrow(() -> new NotFoundException("User not found"));
        r.setOwner(owner);
        r.setNote(note);

        // Kolize na zařízení (napříč projekty)
        boolean overlap = reservationRepository.existsOverlapForDevice(device.getCode(), start, end, null);
        if (overlap) {
            throw new ConflictException("Device is already reserved in the selected time range");
        }

        return r;
    }

    public List<Device> listDevices() {
        return deviceRepository.findAllByOrderByNameAsc();
    }

    @Transactional
    public Reservation update(Long id, ReservationUpdateRequest req) {
        Reservation r = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Reservation not found"));

        if (req.isEmpty()) {
            return r;
        }

        if (req.getTitle() != null && !req.getTitle().isBlank()) {
            r.setTitle(req.getTitle().trim());
        }

        if (req.getStartTime() != null) {
            r.setStartTime(req.getStartTime());
        }
        if (req.getEndTime() != null) {
            r.setEndTime(req.getEndTime());
        }

        // Pokud se mění device
        if (req.getDeviceCode() != null) {
            Device device = deviceRepository.findByCode(req.getDeviceCode())
                    .orElseThrow(() -> new NotFoundException("Device not found"));
            r.setDevice(device);
        }

        if (req.getUsername() != null) {
            User owner = userService.findByUsername(req.getUsername())
                    .orElseThrow(() -> new NotFoundException("User not found"));
            r.setOwner(owner);
        }

        if (req.getNote() != null) {
            String note = req.getNote().trim();
            r.setNote(note.isEmpty() ? null : note);
        }

        // Po aplikaci změn: validace času
        if (r.getEndTime() == null || r.getStartTime() == null || r.getEndTime() <= r.getStartTime()) {
            throw new IllegalArgumentException("endTime must be greater than startTime");
        }

        // Kolize na zařízení (vyloučit aktuální ID)
        boolean overlap = reservationRepository.existsOverlapForDevice(
                r.getDevice().getCode(), r.getStartTime(), r.getEndTime(), r.getId());
        if (overlap) {
            throw new ConflictException("Device is already reserved in the selected time range");
        }

        return reservationRepository.save(r);
    }

    @Transactional
    public Reservation updateNote(Long id, String note) {
        Reservation r = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Reservation not found"));
        r.setNote(note);
        return reservationRepository.save(r);
    }
}