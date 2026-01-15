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

    public List<MeasurementTemplate> getVersions(Long id) {
        MeasurementTemplate t = getOne(id);
        // Find all versions = same name, device, project
        // Note: This includes drafts, active, deprecated...
        List<MeasurementTemplate> family = templateRepository.findByNameAndDevice_IdAndProject_Id(
                t.getName(), t.getDevice().getId(), t.getProject().getId());

        // Sort by version descending (or createdAt)
        // Simple version sort
        family.sort((a, b) -> compareVersions(b.getVersion(), a.getVersion()));
        return family;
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
        t.setChangeDescription(req.getChangeDescription());

        // Validate uniqueness
        List<MeasurementTemplate> existing = templateRepository.findByNameAndDevice_IdAndProject_Id(
                t.getName(), t.getDevice().getId(), t.getProject().getId());

        for (MeasurementTemplate e : existing) {
            String v1 = t.getVersion();
            String v2 = e.getVersion();
            // If creating fresh, v1 is null. But logic should handle it.
            // If duplicates exist with null version, we might want to block?
            // "1.0" vs null?
            if (v1 == null)
                v1 = "1.0"; // default
            if (v2 == null)
                v2 = "1.0";

            if (v1.equals(v2)) {
                throw new IllegalArgumentException(
                        "Template with name '" + t.getName() + "' and version " + v1 + " already exists.");
            }
        }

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

        if (req.getChangeDescription() != null) {
            t.setChangeDescription(req.getChangeDescription());
        }

        // Validate uniqueness (exclude self, check versions)
        List<MeasurementTemplate> existing = templateRepository.findByNameAndDevice_IdAndProject_Id(
                t.getName(), t.getDevice().getId(), t.getProject().getId());

        for (MeasurementTemplate e : existing) {
            if (e.getId().equals(id))
                continue;

            String v1 = t.getVersion();
            String v2 = e.getVersion();
            // Default assumptions
            if (v1 == null)
                v1 = "1.0";
            if (v2 == null)
                v2 = "1.0";

            if (v1.equals(v2)) {
                throw new IllegalArgumentException(
                        "Template with name '" + t.getName() + "' and version " + v1 + " already exists.");
            }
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

    @Transactional
    public MeasurementTemplate publish(Long id) {
        MeasurementTemplate t = templateRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Template not found"));
        // Allow publishing DRAFT or DEPRECATED (for rollback functionality)
        if (t.getStatus() == TemplateStatus.ACTIVE) {
            return t;
        }

        // Auto-deprecate any existing ACTIVE versions of this template family
        List<MeasurementTemplate> activeVersions = templateRepository
                .findByNameAndDevice_IdAndProject_IdAndStatus(
                        t.getName(), t.getDevice().getId(), t.getProject().getId(), TemplateStatus.ACTIVE);
        for (MeasurementTemplate active : activeVersions) {
            active.setStatus(TemplateStatus.DEPRECATED);
            templateRepository.save(active);
        }

        t.setStatus(TemplateStatus.ACTIVE);
        return templateRepository.save(t);
    }

    public List<MeasurementTemplate> findDraftsForTemplateFamily(Long templateId) {
        MeasurementTemplate t = templateRepository.findById(templateId)
                .orElseThrow(() -> new NotFoundException("Template not found"));
        return templateRepository.findByNameAndDevice_IdAndProject_IdAndStatus(
                t.getName(), t.getDevice().getId(), t.getProject().getId(), TemplateStatus.DRAFT);
    }

    @Transactional
    public MeasurementTemplate deprecate(Long id) {
        MeasurementTemplate t = templateRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Template not found"));

        if (t.getStatus() == TemplateStatus.DEPRECATED) {
            return t;
        }

        t.setStatus(TemplateStatus.DEPRECATED);
        return templateRepository.save(t);
    }

    @Transactional
    public MeasurementTemplate setDraft(Long id) {
        MeasurementTemplate t = templateRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Template not found"));

        if (t.getStatus() == TemplateStatus.DRAFT) {
            return t;
        }

        t.setStatus(TemplateStatus.DRAFT);
        return templateRepository.save(t);
    }

    @Transactional
    public BulkStatusUpdateResponse bulkUpdateStatus(BulkStatusUpdateRequest req) {
        if (req.getTemplateIds() == null || req.getTemplateIds().isEmpty()) {
            return new BulkStatusUpdateResponse(0, 0, 0);
        }

        Iterable<MeasurementTemplate> templatesIter = templateRepository.findAllById(req.getTemplateIds());
        List<MeasurementTemplate> templates = new ArrayList<>();
        templatesIter.forEach(templates::add);

        int updatedCount = 0;
        int skippedCount = 0;

        for (MeasurementTemplate t : templates) {
            if (t.getStatus() == req.getTargetStatus()) {
                skippedCount++;
                continue;
            }

            switch (req.getTargetStatus()) {
                case ACTIVE:
                    publish(t.getId());
                    updatedCount++;
                    break;
                case DEPRECATED:
                    deprecate(t.getId());
                    updatedCount++;
                    break;
                case DRAFT:
                    setDraft(t.getId());
                    updatedCount++;
                    break;
            }
        }

        return new BulkStatusUpdateResponse(req.getTemplateIds().size(), updatedCount, skippedCount);
    }

    @Transactional
    public MeasurementTemplate createVersion(Long parentId, boolean isMajor) {
        MeasurementTemplate parent = templateRepository.findById(parentId)
                .orElseThrow(() -> new NotFoundException("Template not found"));

        if (parent.getStatus() != TemplateStatus.ACTIVE) {
            throw new IllegalStateException("Only ACTIVE templates can have new versions");
        }

        // Find highest version among all related templates
        List<MeasurementTemplate> allVersions = templateRepository
                .findByNameAndDevice_IdAndProject_Id(
                        parent.getName(), parent.getDevice().getId(), parent.getProject().getId());
        String highestVersion = "1.0";
        for (MeasurementTemplate existing : allVersions) {
            if (existing.getVersion() != null && compareVersions(existing.getVersion(), highestVersion) > 0) {
                highestVersion = existing.getVersion();
            }
        }
        String newVersion = incrementVersion(highestVersion, isMajor);

        // Create new template as a copy
        MeasurementTemplate newTemplate = new MeasurementTemplate();
        newTemplate.setName(parent.getName());
        newTemplate.setProject(parent.getProject());
        newTemplate.setDevice(parent.getDevice());
        newTemplate.setStatus(TemplateStatus.DRAFT);
        newTemplate.setVersion(newVersion);
        newTemplate.setParentVersionId(parentId);

        // Save first to get ID
        newTemplate = templateRepository.save(newTemplate);

        // Copy blocks and fields
        for (MeasurementTemplateBlock parentBlock : parent.getBlocks()) {
            MeasurementTemplateBlock newBlock = new MeasurementTemplateBlock();
            newBlock.setBlockIndex(parentBlock.getBlockIndex());
            newBlock.setTitle(parentBlock.getTitle());
            newBlock.setTemplate(newTemplate);
            newBlock.setFields(new ArrayList<>());
            newTemplate.getBlocks().add(newBlock);

            for (MeasurementTemplateField parentField : parentBlock.getFields()) {
                MeasurementTemplateField newField = new MeasurementTemplateField();
                newField.setOrderIndex(parentField.getOrderIndex());
                newField.setType(parentField.getType());
                newField.setRequired(parentField.getRequired());
                newField.setName(parentField.getName());
                newField.setTemplate(newTemplate);
                newField.setBlock(newBlock);
                newTemplate.getFields().add(newField);
                newBlock.getFields().add(newField);
            }
        }

        return templateRepository.save(newTemplate);
    }

    private String incrementVersion(String version, boolean isMajor) {
        String[] parts = version.split("\\.");
        int major = parts.length > 0 ? Integer.parseInt(parts[0]) : 1;
        int minor = parts.length > 1 ? Integer.parseInt(parts[1]) : 0;

        if (isMajor) {
            return (major + 1) + ".0";
        } else {
            return major + "." + (minor + 1);
        }
    }

    private int compareVersions(String v1, String v2) {
        String[] parts1 = v1.split("\\.");
        String[] parts2 = v2.split("\\.");
        int major1 = parts1.length > 0 ? Integer.parseInt(parts1[0]) : 0;
        int minor1 = parts1.length > 1 ? Integer.parseInt(parts1[1]) : 0;
        int major2 = parts2.length > 0 ? Integer.parseInt(parts2[0]) : 0;
        int minor2 = parts2.length > 1 ? Integer.parseInt(parts2[1]) : 0;

        if (major1 != major2)
            return Integer.compare(major1, major2);
        return Integer.compare(minor1, minor2);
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