package cz.mendelu.cenagrivet.domain.measurement.template;

import cz.mendelu.cenagrivet.domain.project.Project;
import cz.mendelu.cenagrivet.domain.project.ProjectService;
import cz.mendelu.cenagrivet.domain.reservation.device.Device;
import cz.mendelu.cenagrivet.domain.reservation.device.DeviceRepository;
import cz.mendelu.cenagrivet.utils.exceptions.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class MeasurementTemplateService {

    private final MeasurementTemplateRepository templateRepository;
    private final ProjectService projectService;
    private final DeviceRepository deviceRepository;

    public MeasurementTemplateService(MeasurementTemplateRepository templateRepository,
            ProjectService projectService,
            DeviceRepository deviceRepository) {
        this.templateRepository = templateRepository;
        this.projectService = projectService;
        this.deviceRepository = deviceRepository;
    }

    public List<MeasurementTemplate> listByProject(Long projectId) {
        return templateRepository.findByProject_IdOrderByNameAsc(projectId);
    }

    public MeasurementTemplate getOne(Long id) {
        return templateRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Template not found"));
    }

    @Transactional
    public MeasurementTemplate create(Long projectId, MeasurementTemplateRequest req) {
        Project project = projectService.getProjectById(projectId)
                .orElseThrow(NotFoundException::new);

        Device device = deviceRepository.findByCode(req.getDeviceCode().trim().toUpperCase())
                .orElseThrow(() -> new NotFoundException("Device not found"));

        if (req.getBlocks() == null || req.getBlocks().isEmpty()) {
            throw new IllegalArgumentException("Šablona musí obsahovat alespoň jeden blok.");
        }

        MeasurementTemplate t = new MeasurementTemplate();
        t.setName(req.getName().trim());
        t.setProject(project);
        t.setDevice(device);
        t.setFields(new ArrayList<>());
        t.setBlocks(new ArrayList<>());

        buildBlocksAndFields(t, req.getBlocks());

        return templateRepository.save(t);
    }

    @Transactional
    public MeasurementTemplate update(Long id, MeasurementTemplateRequest req) {
        MeasurementTemplate t = templateRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Template not found"));

        if (req.getName() != null && !req.getName().isBlank()) {
            t.setName(req.getName().trim());
        }

        if (req.getDeviceCode() != null && !req.getDeviceCode().isBlank()) {
            Device device = deviceRepository.findByCode(req.getDeviceCode().trim().toUpperCase())
                    .orElseThrow(() -> new NotFoundException("Device not found"));
            t.setDevice(device);
        }

        if (req.getBlocks() != null && !req.getBlocks().isEmpty()) {
            t.getBlocks().clear();
            t.getFields().clear();
            buildBlocksAndFields(t, req.getBlocks());
        }

        return templateRepository.save(t);
    }

    @Transactional
    public void delete(Long id) {
        MeasurementTemplate t = templateRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Template not found"));
        templateRepository.delete(t);
    }

    @Transactional
    public void deleteAll(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        templateRepository.deleteAllById(ids);
    }

    private void buildBlocksAndFields(MeasurementTemplate template, List<TemplateBlockRequest> blockRequests) {
        List<TemplateBlockRequest> sortedBlocks = new ArrayList<>(blockRequests);
        sortedBlocks.sort(Comparator.comparing(TemplateBlockRequest::getBlockIndex));

        int globalFieldOrder = 1;

        for (TemplateBlockRequest br : sortedBlocks) {
            // 1. Vytvořit blok
            MeasurementTemplateBlock block = new MeasurementTemplateBlock();
            block.setBlockIndex(br.getBlockIndex());
            block.setTitle(br.getTitle() != null ? br.getTitle().trim() : "Blok " + br.getBlockIndex());
            block.setTemplate(template);
            block.setFields(new ArrayList<>());

            // 2. PŘIDAT BLOK DO ŠABLONY
            template.getBlocks().add(block);

            if (br.getFields() == null || br.getFields().isEmpty()) {
                throw new IllegalArgumentException("Blok " + br.getBlockIndex() + " nemá žádná pole.");
            }

            List<TemplateFieldRequest> sortedFields = new ArrayList<>(br.getFields());
            sortedFields.sort(Comparator.comparing(TemplateFieldRequest::getOrderIndex));

            for (TemplateFieldRequest fr : sortedFields) {
                MeasurementTemplateField field = new MeasurementTemplateField();
                field.setOrderIndex(globalFieldOrder++);
                field.setType(fr.getType());
                field.setRequired(fr.getRequired());
                field.setName(fr.getName());
                field.setTemplate(template);
                field.setBlock(block); // VAZBA NA BLOK

                template.getFields().add(field);
                block.getFields().add(field);
            }
        }
    }
}