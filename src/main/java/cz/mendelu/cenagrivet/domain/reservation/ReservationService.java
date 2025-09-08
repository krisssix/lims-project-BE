package cz.mendelu.cenagrivet.domain.reservation;

import cz.mendelu.cenagrivet.domain.project.ProjectService;
import cz.mendelu.cenagrivet.domain.reservation.device.Device;
import cz.mendelu.cenagrivet.domain.reservation.device.DeviceRepository;
import cz.mendelu.cenagrivet.domain.users.User;
import cz.mendelu.cenagrivet.domain.users.UserService;
import cz.mendelu.cenagrivet.utils.exceptions.NotFoundException;
import org.springframework.stereotype.Service;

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

    // NOVÉ: změna času/zařízení – pokud tento endpoint v projektu máte, ponechte
    public Reservation update(Long id, Long startTime, Long endTime, String deviceCode) {
        Reservation r = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Reservation not found"));
        r.setStartTime(startTime);
        r.setEndTime(endTime);
        r.setDevice(deviceRepository.findByCode(deviceCode)
                .orElseThrow(() -> new NotFoundException("Device not found")));
        return reservationRepository.save(r);
    }

    public Reservation updateNote(Long id, String note) {
        Reservation r = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Reservation not found"));
        r.setNote(note);
        return reservationRepository.save(r);
    }
}