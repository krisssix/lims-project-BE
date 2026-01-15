package cz.mendelu.cenagrivet.domain.reservation.device;

import cz.mendelu.cenagrivet.utils.response.ArrayResponse;
import cz.mendelu.cenagrivet.utils.response.ObjectResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/devices")
@CrossOrigin(origins = "http://localhost:3000")
public class DeviceController {

    private final DeviceRepository repo;

    public DeviceController(DeviceRepository repo) {
        this.repo = repo;
    }

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public ArrayResponse<DeviceResponse> listActive() {
        List<DeviceResponse> items = repo.findByActiveTrueOrderByNameAsc()
                .stream().map(DeviceResponse::new).toList();
        return new ArrayResponse<>(items, items.size());
    }

    @GetMapping("/all")
    @ResponseStatus(HttpStatus.OK)
    public ArrayResponse<DeviceResponse> listAll() {
        List<DeviceResponse> items = repo.findAllByOrderByNameAsc()
                .stream().map(DeviceResponse::new).toList();
        return new ArrayResponse<>(items, items.size());
    }

    @GetMapping("/code/{code}")
    @ResponseStatus(HttpStatus.OK)
    public ObjectResponse<DeviceResponse> getByCode(@PathVariable String code) {
        Device d = repo.findByCode(code.trim().toUpperCase())
                .orElseThrow();
        return ObjectResponse.of(d, DeviceResponse::new);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ObjectResponse<DeviceResponse> create(@Valid @RequestBody DeviceCreateRequest req) {
        Device d = new Device();
        d.setCode(req.getCode().trim().toUpperCase().replaceAll("[^A-Z0-9_]", "_"));
        d.setName(req.getName().trim());
        d.setColor(req.getColor());
        d.setActive(Boolean.TRUE);
        repo.save(d);
        return ObjectResponse.of(d, DeviceResponse::new);
    }

    @PatchMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public ObjectResponse<DeviceResponse> update(@PathVariable Long id,
                                                 @Valid @RequestBody DeviceUpdateRequest req) {
        Device d = repo.findById(id).orElseThrow();
        if (req.getName() != null && !req.getName().trim().isEmpty()) {
            d.setName(req.getName().trim());
        }
        if (req.getColor() != null) {
            d.setColor(req.getColor());
        }
        if (req.getActive() != null) {
            d.setActive(req.getActive());
        }
        repo.save(d);
        return ObjectResponse.of(d, DeviceResponse::new);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivate(@PathVariable Long id) {
        Device d = repo.findById(id).orElseThrow();
        d.setActive(false);
        repo.save(d);
    }

    @PostMapping("/{id}/reactivate")
    @ResponseStatus(HttpStatus.OK)
    public ObjectResponse<DeviceResponse> reactivate(@PathVariable Long id) {
        Device d = repo.findById(id).orElseThrow();
        d.setActive(true);
        repo.save(d);
        return ObjectResponse.of(d, DeviceResponse::new);
    }

    @PostMapping("/bulk-deactivate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivateBulk(@RequestBody List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        Iterable<Device> devices = repo.findAllById(ids);
        devices.forEach(d -> d.setActive(false));
        repo.saveAll(devices);
    }

    @PostMapping("/bulk-reactivate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reactivateBulk(@RequestBody List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        Iterable<Device> devices = repo.findAllById(ids);
        devices.forEach(d -> d.setActive(true));
        repo.saveAll(devices);
    }
}
