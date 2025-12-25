package cz.mendelu.cenagrivet.domain.measurement;

import cz.mendelu.cenagrivet.domain.board.boardCard.BoardCardRepository;
import cz.mendelu.cenagrivet.domain.board.boardCard.models.BoardCard;
import cz.mendelu.cenagrivet.domain.board.boardList.BoardList;
import cz.mendelu.cenagrivet.domain.measurement.value.MeasurementValue;
import cz.mendelu.cenagrivet.domain.project.Project;
import cz.mendelu.cenagrivet.domain.project.ProjectService;
import cz.mendelu.cenagrivet.utils.exceptions.NotFoundException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit testy pro MeasurementService.
 * Pokryva ukladani, validaci a aktualizaci mereni.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("MeasurementService")
class MeasurementServiceTest {

    @Mock
    private MeasurementRepository measurementRepository;
    @Mock
    private BoardCardRepository boardCardRepository;
    @Mock
    private ProjectService projectService;
    @Mock
    private cz.mendelu.cenagrivet.domain.file.FileObjectRepository fileObjectRepository;

    private MeasurementService service;

    @BeforeEach
    void setUp() {
        service = new MeasurementService(measurementRepository, boardCardRepository, projectService,
                new ObjectMapper(), fileObjectRepository);
    }

    private Project createProject(Long id) {
        Project p = new Project();
        p.setId(id);
        return p;
    }

    @Nested
    @DisplayName("save() - ukladani mereni")
    class SaveTests {

        @Test
        @DisplayName("ulozi mereni s platnym projektem")
        void savesWithValidProject() {
            Project project = createProject(1L);
            when(projectService.getProjectById(1L)).thenReturn(Optional.of(project));
            when(measurementRepository.save(any())).thenAnswer(i -> i.getArgument(0));

            Measurement m = new Measurement();
            m.setValue(42.0);
            m.setType("test");

            Measurement result = service.save(1L, m);

            assertNotNull(result);
            assertEquals(project, result.getProject());
            verify(measurementRepository).save(m);
        }

        @Test
        @DisplayName("neexistujici projekt vyhodi NotFoundException")
        void throwsOnInvalidProject() {
            when(projectService.getProjectById(999L)).thenReturn(Optional.empty());

            Measurement m = new Measurement();

            assertThrows(NotFoundException.class, () -> service.save(999L, m));
            verify(measurementRepository, never()).save(any());
        }

        @Test
        @DisplayName("nastavi timestamp pokud je null")
        void setsTimestampIfNull() {
            Project project = createProject(1L);
            when(projectService.getProjectById(1L)).thenReturn(Optional.of(project));
            when(measurementRepository.save(any())).thenAnswer(i -> i.getArgument(0));

            Measurement m = new Measurement();
            m.setTimestamp(null);

            Measurement result = service.save(1L, m);

            assertNotNull(result.getTimestamp());
        }

        @Test
        @DisplayName("zachova existujici timestamp")
        void preservesExistingTimestamp() {
            Project project = createProject(1L);
            when(projectService.getProjectById(1L)).thenReturn(Optional.of(project));
            when(measurementRepository.save(any())).thenAnswer(i -> i.getArgument(0));

            Instant originalTime = Instant.parse("2024-01-01T10:00:00Z");
            Measurement m = new Measurement();
            m.setTimestamp(originalTime);

            Measurement result = service.save(1L, m);

            assertEquals(originalTime, result.getTimestamp());
        }

        @Test
        @DisplayName("nastavi value z prvni numericke hodnoty")
        void setsValueFromFirstNumeric() {
            Project project = createProject(1L);
            when(projectService.getProjectById(1L)).thenReturn(Optional.of(project));
            when(measurementRepository.save(any())).thenAnswer(i -> i.getArgument(0));

            Measurement m = new Measurement();
            m.setValue(null);

            List<MeasurementValue> values = new ArrayList<>();
            MeasurementValue v1 = new MeasurementValue();
            v1.setName("Z-Average");
            v1.setNumberValue(96.8);
            v1.setRecordIndex(1);
            v1.setOrderIndex(0);
            v1.setBlockIndex(1);
            values.add(v1);

            MeasurementValue v2 = new MeasurementValue();
            v2.setName("PdI");
            v2.setNumberValue(0.105);
            v2.setRecordIndex(1);
            v2.setOrderIndex(1);
            v2.setBlockIndex(1);
            values.add(v2);

            m.setValues(values);

            Measurement result = service.save(1L, m);

            assertEquals(96.8, result.getValue());
        }

        @Test
        @DisplayName("karticka z jineho projektu vyhodi NotFoundException")
        void cardFromDifferentProjectThrows() {
            Project project = createProject(1L);
            when(projectService.getProjectById(1L)).thenReturn(Optional.of(project));

            // karta patri projektu 2
            Project otherProject = createProject(2L);
            BoardList list = new BoardList();
            list.setProject(otherProject);
            BoardCard card = new BoardCard();
            card.setId(10L);
            card.setBoardList(list);
            when(boardCardRepository.findById(10L)).thenReturn(Optional.of(card));

            Measurement m = new Measurement();
            BoardCard refCard = new BoardCard();
            refCard.setId(10L);
            m.setBoardCard(refCard);

            assertThrows(NotFoundException.class, () -> service.save(1L, m));
        }
    }

    @Nested
    @DisplayName("delete()")
    class DeleteTests {

        @Test
        @DisplayName("smaze existujici mereni")
        void deletesExisting() {
            Measurement m = new Measurement();
            m.setId(1L);
            when(measurementRepository.findById(1L)).thenReturn(Optional.of(m));

            service.delete(1L);

            verify(measurementRepository).delete(m);
        }

        @Test
        @DisplayName("neexistujici mereni vyhodi NotFoundException")
        void throwsOnNotFound() {
            when(measurementRepository.findById(999L)).thenReturn(Optional.empty());

            assertThrows(NotFoundException.class, () -> service.delete(999L));
        }
    }

    @Nested
    @DisplayName("getOne()")
    class GetOneTests {

        @Test
        @DisplayName("vrati mereni pokud patri projektu")
        void returnsIfProjectMatches() {
            Project project = createProject(1L);
            Measurement m = new Measurement();
            m.setId(5L);
            m.setProject(project);
            when(measurementRepository.findById(5L)).thenReturn(Optional.of(m));

            Optional<Measurement> result = service.getOne(1L, 5L);

            assertTrue(result.isPresent());
            assertEquals(5L, result.get().getId());
        }

        @Test
        @DisplayName("vrati empty pokud mereni patri jinemu projektu")
        void returnsEmptyIfProjectMismatch() {
            Project project = createProject(2L);
            Measurement m = new Measurement();
            m.setId(5L);
            m.setProject(project);
            when(measurementRepository.findById(5L)).thenReturn(Optional.of(m));

            Optional<Measurement> result = service.getOne(1L, 5L); // chceme projekt 1

            assertTrue(result.isEmpty());
        }
    }

    @Nested
    @DisplayName("listByCard()")
    class ListByCardTests {

        @Test
        @DisplayName("vrati mereni pro kartu v projektu")
        void returnsForValidCard() {
            Project project = createProject(1L);
            BoardList list = new BoardList();
            list.setProject(project);
            BoardCard card = new BoardCard();
            card.setId(10L);
            card.setBoardList(list);
            when(boardCardRepository.findById(10L)).thenReturn(Optional.of(card));
            when(measurementRepository.findByBoardCard_IdOrderByTimestampAsc(10L)).thenReturn(List.of());

            List<Measurement> result = service.listByCard(1L, 10L);

            assertNotNull(result);
            verify(measurementRepository).findByBoardCard_IdOrderByTimestampAsc(10L);
        }

        @Test
        @DisplayName("vyhodi NotFoundException pro kartu z jineho projektu")
        void throwsForCardFromOtherProject() {
            Project otherProject = createProject(2L);
            BoardList list = new BoardList();
            list.setProject(otherProject);
            BoardCard card = new BoardCard();
            card.setId(10L);
            card.setBoardList(list);
            when(boardCardRepository.findById(10L)).thenReturn(Optional.of(card));

            assertThrows(NotFoundException.class, () -> service.listByCard(1L, 10L));
        }
    }
}
