package cz.mendelu.cenagrivet.domain.measurement;

import com.fasterxml.jackson.databind.ObjectMapper;
import cz.mendelu.cenagrivet.domain.file.FileObject;
import cz.mendelu.cenagrivet.domain.file.FileObjectRepository;
import cz.mendelu.cenagrivet.domain.file.FileStorageService;
import cz.mendelu.cenagrivet.domain.file.FileUploadResponse;
import cz.mendelu.cenagrivet.domain.measurement.series.MeasurementSeries;
import cz.mendelu.cenagrivet.domain.measurement.series.MeasurementSeriesRequest;
import cz.mendelu.cenagrivet.domain.measurement.value.MeasuredValueRequest;
import cz.mendelu.cenagrivet.domain.measurement.value.MeasurementValue;
import cz.mendelu.cenagrivet.utils.exceptions.NotFoundException;
import cz.mendelu.cenagrivet.utils.response.ArrayResponse;
import cz.mendelu.cenagrivet.utils.response.ObjectResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/measurements")
@CrossOrigin(origins = "http://localhost:3000")
public class MeasurementController {

    private final MeasurementService service;
    private final ObjectMapper objectMapper;
    private final FileObjectRepository fileObjectRepository;
    private final FileStorageService fileStorageService;

    public MeasurementController(MeasurementService service, ObjectMapper objectMapper,
            FileObjectRepository fileObjectRepository, FileStorageService fileStorageService) {
        this.service = service;
        this.objectMapper = objectMapper;
        this.fileObjectRepository = fileObjectRepository;
        this.fileStorageService = fileStorageService;
    }

    @PostMapping("/project/{projectId}")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public ObjectResponse<MeasurementResponse> create(
            @PathVariable Long projectId,
            @Valid @RequestBody MeasurementRequest req,
            @AuthenticationPrincipal Jwt jwt) {

        // DEBUG - přidej na začátek
        System.out.println("=== CONTROLLER RECEIVE DEBUG ===");
        if (req.getSeries() != null) {
            for (MeasurementSeriesRequest sr : req.getSeries()) {
                System.out.println("seriesType: " + sr.getSeriesType());
                System.out.println("xValues: " + sr.getXValues());
                System.out.println("yValues: " + sr.getYValues());
                System.out.println("xValues size: " + (sr.getXValues() != null ? sr.getXValues().size() : "null"));
            }
        } else {
            System.out.println("req.getSeries() is NULL");
        }
        System.out.println("================================");
        Measurement m = new Measurement();
        m.setValue(req.getValue());
        m.setType(req.getType());
        m.setUnit(req.getUnit() != null ? req.getUnit().trim().toUpperCase().replaceAll("[^A-Z0-9_]", "_") : null);
        m.setTimestamp(Instant.ofEpochMilli(req.getTimestamp()));
        m.setNote(req.getNote());
        m.setMeasuredByUsername(req.getMeasuredByUsername());

        if (jwt != null) {
            String username = jwt.getClaim("preferred_username");
            if (username != null && !username.isBlank()) {
                m.setMeasuredByUsername(username);
            }
        }

        if (req.getBoardCardId() != null) {
            cz.mendelu.cenagrivet.domain.board.boardCard.models.BoardCard bc = new cz.mendelu.cenagrivet.domain.board.boardCard.models.BoardCard();
            bc.setId(req.getBoardCardId());
            m.setBoardCard(bc);
        }

        if (req.getTemplateId() != null) {
            cz.mendelu.cenagrivet.domain.measurement.template.MeasurementTemplate mt = new cz.mendelu.cenagrivet.domain.measurement.template.MeasurementTemplate();
            mt.setId(req.getTemplateId());
            m.setTemplate(mt);
        }
        m.setGroupId(req.getGroupId());
        // Set status - default to PUBLISHED if not specified
        m.setStatus(req.getStatus() != null ? req.getStatus() : "PUBLISHED");

        if (req.getValues() != null && !req.getValues().isEmpty()) {
            List<MeasurementValue> values = new ArrayList<>();
            for (MeasuredValueRequest v : req.getValues()) {
                MeasurementValue mv = new MeasurementValue();
                mv.setOrderIndex(v.getOrderIndex() != null ? v.getOrderIndex() : 0);
                mv.setRecordIndex(v.getRecordIndex() != null ? v.getRecordIndex() : 1);
                mv.setBlockIndex(v.getBlockIndex() != null ? v.getBlockIndex() : 1);
                mv.setName(v.getName());
                mv.setType(v.getType());
                mv.setNumberValue(v.getNumberValue());
                mv.setTextValue(v.getTextValue());
                mv.setBoolValue(v.getBoolValue());
                mv.setDateValue(v.getDateValue());
                mv.setFileUrl(v.getFileUrl());
                // Handle file reference
                if (v.getFileId() != null) {
                    FileObject file = fileObjectRepository.findById(v.getFileId())
                            .orElseThrow(() -> new NotFoundException("File not found: " + v.getFileId()));
                    mv.setFile(file);
                }
                mv.setMeasurement(m);
                values.add(mv);
            }
            m.setValues(values);

            Double firstNumeric = values.stream()
                    .map(MeasurementValue::getNumberValue)
                    .filter(v -> v != null && !v.isNaN() && !v.isInfinite())
                    .findFirst()
                    .orElse(null);
            if (firstNumeric != null) {
                m.setValue(firstNumeric);
            }
        }

        // Handle series data
        if (req.getSeries() != null && !req.getSeries().isEmpty()) {
            List<MeasurementSeries> seriesList = new ArrayList<>();
            for (MeasurementSeriesRequest sr : req.getSeries()) {
                MeasurementSeries s = new MeasurementSeries();
                s.setSeriesType(sr.getSeriesType());
                s.setSeriesName(sr.getSeriesName());
                s.setLinkedRecordIndex(sr.getLinkedRecordIndex());
                s.setLinkedRecordDescription(sr.getLinkedRecordDescription());
                s.setXUnit(sr.getXUnit());
                s.setYUnit(sr.getYUnit());
                try {
                    s.setXValuesJson(objectMapper.writeValueAsString(sr.getXValues()));
                    s.setYValuesJson(objectMapper.writeValueAsString(sr.getYValues()));
                } catch (Exception e) {
                    s.setXValuesJson("[]");
                    s.setYValuesJson("[]");
                }
                s.setMeasurement(m);
                seriesList.add(s);
            }
            m.setSeries(seriesList);
        }

        Measurement saved = service.save(projectId, m);
        return ObjectResponse.of(saved, MeasurementResponse::new);
    }

    @PatchMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    @Transactional
    public ObjectResponse<MeasurementResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody MeasurementUpdateRequest req) {
        Measurement updated = service.update(id, req);
        return ObjectResponse.of(updated, MeasurementResponse::new);
    }

    @GetMapping("/project/{projectId}")
    @ResponseStatus(HttpStatus.OK)
    @Transactional(readOnly = true)
    public ArrayResponse<MeasurementResponse> listAll(@PathVariable Long projectId) {
        List<MeasurementResponse> resp = service.listAll(projectId).stream()
                .map(MeasurementResponse::new)
                .toList();
        return new ArrayResponse<>(resp, resp.size());
    }

    @GetMapping("/project/{projectId}/card/{cardId}")
    @ResponseStatus(HttpStatus.OK)
    @Transactional(readOnly = true)
    public ArrayResponse<MeasurementResponse> listByCard(
            @PathVariable Long projectId,
            @PathVariable Long cardId) {
        List<MeasurementResponse> resp = service.listByCard(projectId, cardId).stream()
                .map(MeasurementResponse::new)
                .collect(Collectors.toList());
        return new ArrayResponse<>(resp, resp.size());
    }

    @GetMapping("/project/{projectId}/{measurementId}")
    @ResponseStatus(HttpStatus.OK)
    @Transactional(readOnly = true)
    public ObjectResponse<MeasurementResponse> getOne(
            @PathVariable Long projectId,
            @PathVariable Long measurementId) {
        Measurement m = service.getOne(projectId, measurementId)
                .orElseThrow(NotFoundException::new);
        return ObjectResponse.of(m, MeasurementResponse::new);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @PostMapping("/bulk-delete")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBulk(@RequestBody List<Long> ids) {
        service.deleteAll(ids);
    }

    // --- Attachment endpoints ---

    @PostMapping(value = "/{id}/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ObjectResponse<FileUploadResponse> uploadAttachment(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal Jwt jwt) {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("File cannot be empty");
        }
        String username = null;
        if (jwt != null) {
            username = jwt.getClaim("preferred_username");
        }
        try {
            FileObject saved = fileStorageService.storeForMeasurement(file, id, username);
            FileUploadResponse response = new FileUploadResponse(saved);
            return ObjectResponse.of(response, r -> r);
        } catch (Exception e) {
            throw new RuntimeException("Failed to upload attachment: " + e.getMessage(), e);
        }
    }

    @GetMapping("/{id}/attachments")
    @ResponseStatus(HttpStatus.OK)
    public ArrayResponse<FileUploadResponse> listAttachments(@PathVariable Long id) {
        List<FileUploadResponse> items = fileStorageService.getByMeasurementId(id).stream()
                .map(FileUploadResponse::new)
                .collect(Collectors.toList());
        return new ArrayResponse<>(items, items.size());
    }
}