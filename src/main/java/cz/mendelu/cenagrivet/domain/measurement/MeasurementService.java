package cz.mendelu.cenagrivet.domain.measurement;

import cz.mendelu.cenagrivet.domain.board.boardCard.BoardCardRepository;
import cz.mendelu.cenagrivet.domain.board.boardCard.models.BoardCard;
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

    public MeasurementService(
            MeasurementRepository measurementRepository,
            BoardCardRepository boardCardRepository,
            ProjectService projectService
    ) {
        this.measurementRepository = measurementRepository;
        this.boardCardRepository = boardCardRepository;
        this.projectService = projectService;
    }

    /* --------------------- CREATE --------------------- */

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

        // Normalizace recordIndex (starší data / klient mohou neposlat)
        if (m.getValues() != null) {
            m.getValues().forEach(v -> {
                if (v.getRecordIndex() == null) v.setRecordIndex(1);
                if (v.getOrderIndex() == null) v.setOrderIndex(0);
                v.setMeasurement(m);
            });
            // seřadit hodnoty: nejdřív recordIndex, pak orderIndex
            m.getValues().sort(Comparator
                    .comparing(MeasurementValue::getRecordIndex)
                    .thenComparing(MeasurementValue::getOrderIndex));
            // fallback hlavní m.value z první numerické
            Double firstNumeric = m.getValues().stream()
                    .map(MeasurementValue::getNumberValue)
                    .filter(v -> v != null && !v.isNaN() && !v.isInfinite())
                    .findFirst()
                    .orElse(null);
            if (firstNumeric != null) m.setValue(firstNumeric);
        }

        return measurementRepository.save(m);
    }

    /* --------------------- READ --------------------- */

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

    /* --------------------- DELETE --------------------- */

    public void delete(Long id) {
        Measurement m = measurementRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Measurement not found"));
        measurementRepository.delete(m);
    }

    /* --------------------- UPDATE --------------------- */

    @Transactional
    public Measurement update(Long id, MeasurementUpdateRequest req) {
        Measurement m = measurementRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Measurement not found"));

        if (req.getType() != null) m.setType(req.getType());
        if (req.getUnit() != null) m.setUnit(req.getUnit());
        if (req.getTimestamp() != null) m.setTimestamp(Instant.ofEpochMilli(req.getTimestamp()));
        if (req.getValue() != null) m.setValue(req.getValue());
        if (req.getNote() != null) m.setNote(req.getNote());

        if (req.getValues() != null) {
            // Vyčistit staré hodnoty (orphanRemoval)
            m.getValues().clear();

            for (MeasuredValueRequest v : req.getValues()) {
                MeasurementValue mv = new MeasurementValue();
                mv.setOrderIndex(v.getOrderIndex() != null ? v.getOrderIndex() : 0);
                mv.setRecordIndex(v.getRecordIndex() != null ? v.getRecordIndex() : 1); // NEW
                mv.setName(v.getName());
                mv.setType(v.getType());
                mv.setNumberValue(v.getNumberValue());
                mv.setTextValue(v.getTextValue());
                mv.setBoolValue(v.getBoolValue());
                mv.setDateValue(v.getDateValue());
                mv.setFileUrl(v.getFileUrl());
                mv.setMeasurement(m);
                m.getValues().add(mv);
            }

            // Seřadit hodnoty pro deterministické pořadí
            m.getValues().sort(Comparator
                    .comparing(MeasurementValue::getRecordIndex)
                    .thenComparing(MeasurementValue::getOrderIndex));

            // Hlavní numeric value (první validní číslo)
            Double firstNumeric = m.getValues().stream()
                    .map(MeasurementValue::getNumberValue)
                    .filter(v -> v != null && !v.isNaN() && !v.isInfinite())
                    .findFirst()
                    .orElse(null);
            if (firstNumeric != null) m.setValue(firstNumeric);
        }

        return measurementRepository.save(m);
    }
}