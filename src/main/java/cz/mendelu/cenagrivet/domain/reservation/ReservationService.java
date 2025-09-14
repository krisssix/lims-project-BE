package cz.mendelu.cenagrivet.domain.reservation;

import cz.mendelu.cenagrivet.domain.project.ProjectService;
import cz.mendelu.cenagrivet.domain.reservation.device.Device;
import cz.mendelu.cenagrivet.domain.reservation.device.DeviceRepository;
import cz.mendelu.cenagrivet.domain.users.User;
import cz.mendelu.cenagrivet.domain.users.UserService;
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
        Reservation r = new Reservation();
        r.setTitle(title);
        r.setStartTime(start);
        r.setEndTime(end);
        r.setProject(projectService.getProjectById(projectId).orElseThrow(() -> new NotFoundException("Project not found")));
        r.setDevice(deviceRepository.findByCode(deviceCode).orElseThrow(() -> new NotFoundException("Device not found")));
        User owner = userService.findByUsername(username).orElseThrow(() -> new NotFoundException("User not found"));
        r.setOwner(owner);
        r.setNote(note);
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
            return r; // nic k update – lze i vyhodit výjimku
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
        if (req.getStartTime() != null && req.getEndTime() != null && r.getEndTime() <= r.getStartTime()) {
            throw new IllegalArgumentException("endTime must be greater than startTime");
        }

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
            // note může být prázdný string (=> null) nebo text
            String note = req.getNote().trim();
            r.setNote(note.isEmpty() ? null : note);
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