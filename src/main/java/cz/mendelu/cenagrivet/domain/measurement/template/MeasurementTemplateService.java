package cz.mendelu.cenagrivet.domain.measurement.template;

import cz.mendelu.cenagrivet.domain.project.Project;
import cz.mendelu.cenagrivet.domain.project.ProjectService;
import cz.mendelu.cenagrivet.domain.reservation.device.Device;
import cz.mendelu.cenagrivet.domain.reservation.device.DeviceRepository;
import cz.mendelu.cenagrivet.utils.exceptions.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MeasurementTemplateService {

    private final MeasurementTemplateRepository repo;
    private final ProjectService projectService;
    private final DeviceRepository deviceRepository;

    public MeasurementTemplateService(MeasurementTemplateRepository repo,
                                      ProjectService projectService,
                                      DeviceRepository deviceRepository) {
        this.repo = repo;
        this.projectService = projectService;
        this.deviceRepository = deviceRepository;
    }

    public List<MeasurementTemplate> listByProject(Long projectId) {
        return repo.findByProject_IdOrderByNameAsc(projectId);
    }

    public MeasurementTemplate getOne(Long id) {
        return repo.findById(id).orElseThrow(NotFoundException::new);
    }

    @Transactional
    public MeasurementTemplate create(Long projectId, MeasurementTemplateRequest req) {
        Project project = projectService.getProjectById(projectId).orElseThrow(NotFoundException::new);
        Device device = resolveDevice(req);

        MeasurementTemplate t = new MeasurementTemplate();
        t.setName(req.getName());
        t.setProject(project);
        t.setDevice(device);

        t.setFields(buildFields(t, req.getFields()));
        return repo.save(t);
    }

    @Transactional
    public MeasurementTemplate update(Long id, MeasurementTemplateRequest req) {
        MeasurementTemplate t = getOne(id);
        t.setName(req.getName());

        if (req.getDeviceCode() != null || req.getDeviceId() != null) {
            Device device = resolveDevice(req);
            t.setDevice(device);
        }

        // Replace fields (simpler & safe using orphanRemoval)
        t.getFields().clear();
        t.getFields().addAll(buildFields(t, req.getFields()));

        return repo.save(t);
    }

    @Transactional
    public void delete(Long id) {
        repo.deleteById(id);
    }

    private Device resolveDevice(MeasurementTemplateRequest req) {
        if (req.getDeviceCode() != null && !req.getDeviceCode().isBlank()) {
            return deviceRepository.findByCode(req.getDeviceCode())
                    .orElseThrow(() -> new NotFoundException("Device not found by code"));
        } else if (req.getDeviceId() != null) {
            return deviceRepository.findById(req.getDeviceId())
                    .orElseThrow(() -> new NotFoundException("Device not found by id"));
        }
        throw new NotFoundException("Device not specified");
    }

    private List<MeasurementTemplateField> buildFields(MeasurementTemplate owner, List<TemplateFieldRequest> reqFields) {
        return reqFields.stream().map(f -> {
            MeasurementTemplateField field = new MeasurementTemplateField();
            field.setOrderIndex(f.getOrderIndex());
            field.setType(f.getType());
            field.setRequired(Boolean.TRUE.equals(f.getRequired()));
            field.setName(f.getName());
            field.setTemplate(owner);
            return field;
        }).toList();
    }
}