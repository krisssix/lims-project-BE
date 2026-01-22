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

    private static final int MAX_OCCURRENCES = 1000; // Max occurrences limit
    private static final ZoneId ZONE = ZoneId.of("Europe/Prague"); // Lab timezone
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(ReservationService.class);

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
        if (!req.isForce() && !occurrences.isEmpty()) {
            Long rangeStart = occurrences.get(0)[0];
            Long rangeEnd = occurrences.get(occurrences.size() - 1)[1];

            // Fetch potentially conflicting reservations in bulk (O(1) DB query)
            List<Reservation> existing = reservationRepository.findOverlappingForDevice(
                    device.getCode(), rangeStart, rangeEnd);

            for (Long[] times : occurrences) {
                long s = times[0];
                long e = times[1];
                // In-memory check (fast)
                for (Reservation ex : existing) {
                    if (ex.getEndTime() > s && ex.getStartTime() < e) {
                        LocalDateTime conflictDate = LocalDateTime.ofInstant(Instant.ofEpochMilli(s), ZONE);
                        throw new ConflictException("Device is already reserved on " + conflictDate.toLocalDate());
                    }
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
        deleteSeries(seriesId, null);
    }

    /**
     * Deletes all reservations in a series, optionally starting from a specific
     * time.
     */
    @Transactional
    public void deleteSeries(String seriesId, Long fromTimestamp) {
        if (seriesId == null || seriesId.isBlank()) {
            throw new IllegalArgumentException("seriesId is required");
        }
        log.info("Deleting series {} from timestamp {}", seriesId, fromTimestamp);
        if (fromTimestamp == null) {
            reservationRepository.deleteBySeriesId(seriesId);
        } else {
            List<Reservation> toDelete = reservationRepository.findBySeriesIdAndStartTimeGreaterThanEqual(seriesId,
                    fromTimestamp);
            log.info("Found {} reservations to delete in series {}", toDelete.size(), seriesId);
            reservationRepository.deleteAll(toDelete);
        }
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

        // Handle recurrence: if adding recurrence to a single event, recreate as series
        if (req.getRecurrence() != null) {
            log.info("Updating reservation {} to conform to new recurrence rule", id);
            ReservationRequest createReq = new ReservationRequest();
            createReq.setTitle(req.getTitle() != null ? req.getTitle() : r.getTitle());
            createReq.setDeviceCode(req.getDeviceCode() != null ? req.getDeviceCode() : r.getDevice().getCode());
            createReq.setStartTime(req.getStartTime() != null ? req.getStartTime() : r.getStartTime());
            createReq.setEndTime(req.getEndTime() != null ? req.getEndTime() : r.getEndTime());
            createReq.setProjectId(req.getProjectId() != null ? req.getProjectId() : r.getProject().getId());
            createReq.setUsername(req.getUsername() != null ? req.getUsername() : r.getOwner().getUsername());
            createReq.setNote(req.getNote() != null ? req.getNote() : r.getNote());
            createReq.setRecurrence(req.getRecurrence());
            // Pass force to allow conflicts if requested
            createReq.setForce(Boolean.TRUE.equals(req.getForce()));

            reservationRepository.delete(r);
            // Ensure delete is flushed or at least recognized before creating new ones to
            // avoid self-conflict if times overlap
            reservationRepository.flush();

            List<Reservation> newSeries = createWithRecurrence(createReq);
            return newSeries.isEmpty() ? null : newSeries.get(0);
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

        if (req.getProjectId() != null) {
            r.setProject(projectService.getProjectById(req.getProjectId())
                    .orElseThrow(() -> new NotFoundException("Project not found")));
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
        if (!Boolean.TRUE.equals(req.getForce())) {
            boolean overlap = reservationRepository.existsOverlapForDevice(
                    r.getDevice().getCode(), r.getStartTime(), r.getEndTime(), r.getId());
            if (overlap) {
                throw new ConflictException("Device is already reserved in the selected time range");
            }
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

    @Transactional
    public List<Reservation> updateSeries(Long referenceId, ReservationUpdateRequest req, String scope) {
        log.info("Updating series for referenceId={}, scope={}. Payload: {}", referenceId, scope, req);
        Reservation reference = reservationRepository.findById(referenceId)
                .orElseThrow(() -> new NotFoundException("Reservation not found"));

        if (reference.getSeriesId() == null) {
            return List.of(update(referenceId, req));
        }

        // REGENERATION: If recurrence rule changes, we must regenerate the series (or
        // part of it)
        if (req.getRecurrence() != null) {
            log.info("Regenerating series {} with new recurrence rule", reference.getSeriesId());
            boolean isFollowing = "following".equalsIgnoreCase(scope);
            Long effectiveStart = req.getStartTime() != null ? req.getStartTime() : reference.getStartTime();

            // 1. Delete old events based on scope
            if (isFollowing) {
                // Delete from this event onwards
                deleteSeries(reference.getSeriesId(), reference.getStartTime());
            } else {
                // Delete entire series
                deleteSeries(reference.getSeriesId());
            }
            // Ensure delete is recognized before creating new ones
            reservationRepository.flush();

            // 2. Build Create Request
            ReservationRequest newReq = new ReservationRequest();
            newReq.setTitle(req.getTitle() != null ? req.getTitle() : reference.getTitle());
            newReq.setStartTime(effectiveStart);
            newReq.setEndTime(req.getEndTime() != null ? req.getEndTime() : reference.getEndTime());

            String deviceCode = req.getDeviceCode() != null ? req.getDeviceCode() : reference.getDevice().getCode();
            newReq.setDeviceCode(deviceCode);

            newReq.setProjectId(req.getProjectId() != null ? req.getProjectId() : reference.getProject().getId());

            String username = req.getUsername() != null ? req.getUsername() : reference.getOwner().getUsername();
            newReq.setUsername(username);

            newReq.setNote(req.getNote() != null ? req.getNote() : reference.getNote());
            newReq.setRecurrence(req.getRecurrence());
            newReq.setForce(Boolean.TRUE.equals(req.getForce()));

            // 3. Create new series
            return createWithRecurrence(newReq);
        }

        List<Reservation> targets;
        if ("following".equalsIgnoreCase(scope)) {
            targets = reservationRepository.findBySeriesIdAndStartTimeGreaterThanEqual(reference.getSeriesId(),
                    reference.getStartTime());
            String newSeriesId = UUID.randomUUID().toString();
            log.info("Splitting series {} to new series {} starting from {}", reference.getSeriesId(), newSeriesId,
                    reference.getStartTime());
            for (Reservation t : targets) {
                t.setSeriesId(newSeriesId);
            }
        } else {
            targets = reservationRepository.findBySeriesId(reference.getSeriesId());
        }
        log.info("Found {} targets for update in series {} with scope {}", targets.size(), reference.getSeriesId(),
                scope);

        boolean timeChanged = req.getStartTime() != null || req.getEndTime() != null;
        LocalTime masterTime = null;
        long masterDuration = 0;
        long daysDelta = 0;

        if (timeChanged) {
            Long effStart = req.getStartTime() != null ? req.getStartTime() : reference.getStartTime();
            Long effEnd = req.getEndTime() != null ? req.getEndTime() : reference.getEndTime();

            ZonedDateTime refZdt = Instant.ofEpochMilli(reference.getStartTime()).atZone(ZONE);
            ZonedDateTime masterZdt = Instant.ofEpochMilli(effStart).atZone(ZONE);

            masterTime = masterZdt.toLocalTime();
            masterDuration = effEnd - effStart;
            daysDelta = java.time.temporal.ChronoUnit.DAYS.between(refZdt.toLocalDate(), masterZdt.toLocalDate());
        }

        Device newDevice = null;
        if (req.getDeviceCode() != null) {
            newDevice = deviceRepository.findByCode(req.getDeviceCode())
                    .orElseThrow(() -> new NotFoundException("Device not found"));
        }
        User newOwner = null;
        if (req.getUsername() != null) {
            newOwner = userService.findByUsername(req.getUsername())
                    .orElseThrow(() -> new NotFoundException("User not found"));
        }

        Project newProject = null;
        if (req.getProjectId() != null) {
            newProject = projectService.getProjectById(req.getProjectId())
                    .orElseThrow(() -> new NotFoundException("Project not found"));
        }

        for (Reservation r : targets) {
            if (timeChanged) {
                ZonedDateTime targetZdt = Instant.ofEpochMilli(r.getStartTime()).atZone(ZONE);
                LocalDate newTargetDate = targetZdt.toLocalDate().plusDays(daysDelta);
                ZonedDateTime newTargetStart = newTargetDate.atTime(masterTime).atZone(ZONE);

                r.setStartTime(newTargetStart.toInstant().toEpochMilli());
                r.setEndTime(r.getStartTime() + masterDuration);
            }

            if (req.getTitle() != null && !req.getTitle().isBlank())
                r.setTitle(req.getTitle().trim());
            if (newDevice != null)
                r.setDevice(newDevice);
            if (newOwner != null)
                r.setOwner(newOwner);
            if (newProject != null)
                r.setProject(newProject);
            if (req.getNote() != null)
                r.setNote(req.getNote());

            if (r.getEndTime() <= r.getStartTime()) {
                throw new IllegalArgumentException(
                        "endTime must be greater than startTime (for reservation " + r.getId() + ")");
            }
        }

        if (!Boolean.TRUE.equals(req.getForce())) {
            for (Reservation r : targets) {
                boolean overlap = reservationRepository.existsOverlapForDevice(
                        r.getDevice().getCode(), r.getStartTime(), r.getEndTime(), r.getId());
                if (overlap) {
                    throw new ConflictException("Conflict detected for "
                            + LocalDateTime.ofInstant(Instant.ofEpochMilli(r.getStartTime()), ZONE));
                }
            }
        }

        return (List<Reservation>) reservationRepository.saveAll(targets);
    }

    public RecurrenceRequest inferRecurrence(String seriesId) {
        if (seriesId == null)
            return null;
        List<Reservation> list = reservationRepository.findBySeriesId(seriesId);
        if (list.size() < 2) {
            return null;
        }

        list.sort(java.util.Comparator.comparing(Reservation::getStartTime));

        long diff = list.get(1).getStartTime() - list.get(0).getStartTime();
        long tolerance = 3600_000 * 2; // 2 hours
        long day = 24 * 3600_000L;

        RecurrenceRequest req = new RecurrenceRequest();
        req.setCount(list.size());

        if (Math.abs(diff - day) < tolerance) {
            req.setRecurrenceType("DAILY");
            req.setInterval(1);
        } else if (Math.abs(diff - 7 * day) < tolerance) {
            req.setRecurrenceType("WEEKLY");
            req.setInterval(1);
            ZonedDateTime zdt = Instant.ofEpochMilli(list.get(0).getStartTime()).atZone(ZONE);
            req.setDaysOfWeek(List.of(zdt.getDayOfWeek().getValue()));
        } else if (Math.abs(diff - 365 * day) < 5 * day) {
            req.setRecurrenceType("YEARLY");
            req.setInterval(1);
        } else {
            // Try N days
            long ratio = Math.round((double) diff / day);
            if (ratio > 0 && Math.abs(diff - ratio * day) < tolerance) {
                if (ratio % 7 == 0) {
                    req.setRecurrenceType("WEEKLY");
                    req.setInterval((int) (ratio / 7));
                    ZonedDateTime zdt = Instant.ofEpochMilli(list.get(0).getStartTime()).atZone(ZONE);
                    req.setDaysOfWeek(List.of(zdt.getDayOfWeek().getValue()));
                } else {
                    req.setRecurrenceType("DAILY");
                    req.setInterval((int) ratio);
                }
            } else {
                if (diff > 27 * day && diff < 32 * day) {
                    req.setRecurrenceType("MONTHLY");
                    req.setInterval(1);
                } else {
                    return null;
                }
            }
        }
        return req;
    }
}
