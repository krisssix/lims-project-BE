package cz.mendelu.cenagrivet.domain.reservation;

import cz.mendelu.cenagrivet.domain.project.ProjectService;
import cz.mendelu.cenagrivet.domain.reservation.device.Device;
import cz.mendelu.cenagrivet.domain.reservation.device.DeviceRepository;
import cz.mendelu.cenagrivet.domain.users.User;
import cz.mendelu.cenagrivet.domain.users.UserService;
import cz.mendelu.cenagrivet.utils.exceptions.ConflictException;
import cz.mendelu.cenagrivet.utils.exceptions.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;


@Service
public class ReservationService {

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

    public List<Reservation> list(Long projectId, Long fromTs, Long toTs, List<String> deviceCodes) {
        if (deviceCodes == null || deviceCodes.isEmpty()) {
            return reservationRepository.findOverlappingInProject(projectId, fromTs, toTs);
        }
        return reservationRepository.findOverlappingInProjectFiltered(projectId, fromTs, toTs, deviceCodes);
    }

    public void delete(Long id) {
        reservationRepository.deleteById(id);
    }

    public Reservation buildAndValidate(String title, Long start, Long end, Long projectId, String deviceCode, String username, String note) {
        if (start == null || end == null || end <= start) {
            throw new IllegalArgumentException("endTime must be greater than startTime");
        }
        Reservation r = new Reservation();
        r.setTitle(title);
        r.setStartTime(start);
        r.setEndTime(end);
        r.setProject(projectService.getProjectById(projectId).orElseThrow(() -> new NotFoundException("Project not found")));
        Device device = deviceRepository.findByCode(deviceCode).orElseThrow(() -> new NotFoundException("Device not found"));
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
                r.getDevice().getCode(), r.getStartTime(), r.getEndTime(), r.getId()
        );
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