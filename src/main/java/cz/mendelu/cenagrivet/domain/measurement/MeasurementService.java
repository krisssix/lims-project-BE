package cz.mendelu.cenagrivet.domain.measurement;

import cz.mendelu.cenagrivet.domain.board.boardCard.BoardCardRepository;
import cz.mendelu.cenagrivet.domain.board.boardCard.models.BoardCard;
import cz.mendelu.cenagrivet.domain.project.Project;
import cz.mendelu.cenagrivet.domain.project.ProjectService;
import cz.mendelu.cenagrivet.utils.exceptions.NotFoundException;
import org.springframework.stereotype.Service;

import java.time.Instant;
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
        this.measurementRepository  = measurementRepository;
        this.boardCardRepository    = boardCardRepository;
        this.projectService         = projectService;
    }

    public Measurement save(Long projectId, Measurement m) {
        // 1) vždy načteme projekt a přiřadíme
        Project project = projectService.getProjectById(projectId)
                .orElseThrow(NotFoundException::new);
        m.setProject(project);

        // 2) pokud cardId zadána, ověříme kartu
        if (m.getBoardCard() != null && m.getBoardCard().getId() != null) {
            BoardCard card = boardCardRepository.findById(m.getBoardCard().getId())
                    .orElseThrow(NotFoundException::new);
            // ověříme, že karta patří do projektu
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
        return measurementRepository.save(m);
    }

    public List<Measurement> listAll(Long projectId) {
        return measurementRepository
                .findByProject_IdOrderByTimestampAsc(projectId);
    }

    public List<Measurement> listByCard(Long projectId, Long cardId) {
        // validace karty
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
}
