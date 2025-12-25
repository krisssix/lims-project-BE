package cz.mendelu.cenagrivet.domain.measurement;

import com.fasterxml.jackson.databind.ObjectMapper;
import cz.mendelu.cenagrivet.domain.board.boardCard.BoardCardRepository;
import cz.mendelu.cenagrivet.domain.board.boardCard.models.BoardCard;
import cz.mendelu.cenagrivet.domain.file.FileObject;
import cz.mendelu.cenagrivet.domain.file.FileObjectRepository;
import cz.mendelu.cenagrivet.domain.measurement.series.MeasurementSeries;
import cz.mendelu.cenagrivet.domain.measurement.series.MeasurementSeriesRequest;
import cz.mendelu.cenagrivet.domain.measurement.value.MeasuredValueRequest;
import cz.mendelu.cenagrivet.domain.measurement.value.MeasurementValue;
import cz.mendelu.cenagrivet.domain.project.Project;
import cz.mendelu.cenagrivet.domain.project.ProjectService;
import cz.mendelu.cenagrivet.utils.exceptions.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
public class MeasurementService {

    private final MeasurementRepository measurementRepository;
    private final BoardCardRepository boardCardRepository;
    private final ProjectService projectService;
    private final ObjectMapper objectMapper;
    private final FileObjectRepository fileObjectRepository;

    public MeasurementService(
            MeasurementRepository measurementRepository,
            BoardCardRepository boardCardRepository,
            ProjectService projectService,
            ObjectMapper objectMapper,
            FileObjectRepository fileObjectRepository) {
        this.measurementRepository = measurementRepository;
        this.boardCardRepository = boardCardRepository;
        this.projectService = projectService;
        this.objectMapper = objectMapper;
        this.fileObjectRepository = fileObjectRepository;
    }

    public Measurement save(Long projectId, Measurement m) {
        Project project = projectService.getProjectById(projectId)
                .orElseThrow(NotFoundException::new);
        m.setProject(project);

        if (m.getBoardCard() != null && m.getBoardCard().getId() != null) {
            BoardCard card = boardCardRepository.findById(m.getBoardCard().getId())
                    .orElseThrow(NotFoundException::new);
            if (!card.getBoardList().getProject().getId().equals(projectId)) {
                throw new NotFoundException();
            }
            m.setBoardCard(card);
        } else {
            m.setBoardCard(null);
        }

        if (m.getTimestamp() == null) {
            m.setTimestamp(Instant.now());
        }

        if (m.getValues() != null) {
            m.getValues().forEach(v -> {
                if (v.getRecordIndex() == null)
                    v.setRecordIndex(1);
                if (v.getOrderIndex() == null)
                    v.setOrderIndex(0);
                if (v.getBlockIndex() == null)
                    v.setBlockIndex(1);
                v.setMeasurement(m);
            });
            m.getValues().sort(Comparator
                    .comparing(MeasurementValue::getBlockIndex)
                    .thenComparing(MeasurementValue::getRecordIndex)
                    .thenComparing(MeasurementValue::getOrderIndex));
            Double firstNumeric = m.getValues().stream()
                    .map(MeasurementValue::getNumberValue)
                    .filter(v -> v != null && !v.isNaN() && !v.isInfinite())
                    .findFirst()
                    .orElse(null);
            if (firstNumeric != null)
                m.setValue(firstNumeric);
        }

        return measurementRepository.save(m);
    }

    public List<Measurement> listAll(Long projectId) {
        return measurementRepository.findByProject_IdOrderByTimestampAsc(projectId);
    }

    public List<Measurement> listByCard(Long projectId, Long cardId) {
        BoardCard card = boardCardRepository.findById(cardId)
                .orElseThrow(NotFoundException::new);
        if (!card.getBoardList().getProject().getId().equals(projectId)) {
            throw new NotFoundException();
        }
        return measurementRepository.findByBoardCard_IdOrderByTimestampAsc(cardId);
    }

    public Optional<Measurement> getOne(Long projectId, Long measId) {
        return measurementRepository.findById(measId)
                .filter(m -> m.getProject().getId().equals(projectId));
    }

    public void delete(Long id) {
        Measurement m = measurementRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Measurement not found"));
        measurementRepository.delete(m);
    }

    @Transactional
    public void deleteAll(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        measurementRepository.deleteAllById(ids);
    }

    @Transactional
    public Measurement update(Long id, MeasurementUpdateRequest req) {
        Measurement m = measurementRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Measurement not found"));

        if (req.getType() != null)
            m.setType(req.getType());
        if (req.getUnit() != null)
            m.setUnit(req.getUnit());
        if (req.getTimestamp() != null)
            m.setTimestamp(Instant.ofEpochMilli(req.getTimestamp()));
        if (req.getValue() != null)
            m.setValue(req.getValue());
        if (req.getNote() != null)
            m.setNote(req.getNote());
        if (req.getMeasuredByUsername() != null)
            m.setMeasuredByUsername(req.getMeasuredByUsername());
        if (req.getStatus() != null)
            m.setStatus(req.getStatus());
        if (req.getZenodoRecordId() != null)
            m.setZenodoRecordId(req.getZenodoRecordId());
        if (req.getZenodoDoi() != null)
            m.setZenodoDoi(req.getZenodoDoi());

        if (req.getValues() != null) {
            m.getValues().clear();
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
                m.getValues().add(mv);
            }
            m.getValues().sort(Comparator
                    .comparing(MeasurementValue::getBlockIndex)
                    .thenComparing(MeasurementValue::getRecordIndex)
                    .thenComparing(MeasurementValue::getOrderIndex));
            Double firstNumeric = m.getValues().stream()
                    .map(MeasurementValue::getNumberValue)
                    .filter(v -> v != null && !v.isNaN() && !v.isInfinite())
                    .findFirst()
                    .orElse(null);
            if (firstNumeric != null)
                m.setValue(firstNumeric);
        }

        // Handle series data
        if (req.getSeries() != null) {
            m.getSeries().clear();
            for (MeasurementSeriesRequest sr : req.getSeries()) {
                MeasurementSeries s = new MeasurementSeries();
                s.setSeriesType(sr.getSeriesType());
                s.setSeriesName(sr.getSeriesName());
                s.setSeriesScope(sr.getSeriesScope() != null ? sr.getSeriesScope() : "record");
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
                m.getSeries().add(s);
            }
        }

        return measurementRepository.save(m);
    }
}