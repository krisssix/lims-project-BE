package cz.mendelu.cenagrivet.domain.measurement.template;

import cz.mendelu.cenagrivet.domain.project.Project;
import cz.mendelu.cenagrivet.domain.project.ProjectService;
import cz.mendelu.cenagrivet.domain.reservation.device.Device;
import cz.mendelu.cenagrivet.domain.reservation.device.DeviceRepository;
import cz.mendelu.cenagrivet.utils.exceptions.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit testy pro MeasurementTemplateService.
 * Pokrývá CRUD operace nad šablonami měření a validaci bloků/polí.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("MeasurementTemplateService")
class MeasurementTemplateServiceTest {

    @Mock
    private MeasurementTemplateRepository templateRepository;
    @Mock
    private ProjectService projectService;
    @Mock
    private DeviceRepository deviceRepository;

    private MeasurementTemplateService service;

    @BeforeEach
    void setUp() {
        service = new MeasurementTemplateService(templateRepository, projectService, deviceRepository);
    }

    private Project createProject(Long id) {
        Project p = new Project();
        p.setId(id);
        return p;
    }

    private Device createDevice(String code) {
        Device d = new Device();
        d.setId(1L);
        d.setCode(code);
        d.setName("Test Device");
        return d;
    }

    private MeasurementTemplateRequest createValidRequest() {
        MeasurementTemplateRequest req = new MeasurementTemplateRequest();
        req.setName("Test Template");
        req.setDeviceCode("DLS-1");

        TemplateFieldRequest field = new TemplateFieldRequest();
        field.setOrderIndex(1);
        field.setType("float");
        field.setRequired(true);
        field.setName("Z-Average");

        TemplateBlockRequest block = new TemplateBlockRequest();
        block.setBlockIndex(1);
        block.setTitle("Hlavní hodnoty");
        block.setFields(List.of(field));

        req.setBlocks(List.of(block));
        return req;
    }

    @Nested
    @DisplayName("create() - vytvoření šablony")
    class CreateTests {

        @Test
        @DisplayName("vytvoří šablonu s platným projektem a zařízením")
        void createsWithValidProjectAndDevice() {
            Project project = createProject(1L);
            Device device = createDevice("DLS-1");

            when(projectService.getProjectById(1L)).thenReturn(Optional.of(project));
            when(deviceRepository.findByCode("DLS-1")).thenReturn(Optional.of(device));
            when(templateRepository.save(any())).thenAnswer(i -> i.getArgument(0));

            MeasurementTemplateRequest req = createValidRequest();
            MeasurementTemplate result = service.create(1L, req);

            assertNotNull(result);
            assertEquals("Test Template", result.getName());
            assertEquals(project, result.getProject());
            assertEquals(device, result.getDevice());
            assertFalse(result.getBlocks().isEmpty());
            assertFalse(result.getFields().isEmpty());
            verify(templateRepository).save(any());
        }

        @Test
        @DisplayName("neexistující projekt vyhodí NotFoundException")
        void throwsOnInvalidProject() {
            when(projectService.getProjectById(999L)).thenReturn(Optional.empty());

            MeasurementTemplateRequest req = createValidRequest();

            assertThrows(NotFoundException.class, () -> service.create(999L, req));
            verify(templateRepository, never()).save(any());
        }

        @Test
        @DisplayName("neexistující zařízení vyhodí NotFoundException")
        void throwsOnInvalidDevice() {
            Project project = createProject(1L);
            when(projectService.getProjectById(1L)).thenReturn(Optional.of(project));
            when(deviceRepository.findByCode(anyString())).thenReturn(Optional.empty());

            MeasurementTemplateRequest req = createValidRequest();

            assertThrows(NotFoundException.class, () -> service.create(1L, req));
            verify(templateRepository, never()).save(any());
        }

        @Test
        @DisplayName("prázdné bloky vyhodí IllegalArgumentException")
        void throwsOnEmptyBlocks() {
            Project project = createProject(1L);
            Device device = createDevice("DLS-1");

            when(projectService.getProjectById(1L)).thenReturn(Optional.of(project));
            when(deviceRepository.findByCode("DLS-1")).thenReturn(Optional.of(device));

            MeasurementTemplateRequest req = new MeasurementTemplateRequest();
            req.setName("Test");
            req.setDeviceCode("DLS-1");
            req.setBlocks(new ArrayList<>());

            assertThrows(IllegalArgumentException.class, () -> service.create(1L, req));
            verify(templateRepository, never()).save(any());
        }

        @Test
        @DisplayName("blok bez polí vyhodí IllegalArgumentException")
        void throwsOnBlockWithoutFields() {
            Project project = createProject(1L);
            Device device = createDevice("DLS-1");

            when(projectService.getProjectById(1L)).thenReturn(Optional.of(project));
            when(deviceRepository.findByCode("DLS-1")).thenReturn(Optional.of(device));

            TemplateBlockRequest block = new TemplateBlockRequest();
            block.setBlockIndex(1);
            block.setTitle("Empty Block");
            block.setFields(new ArrayList<>());

            MeasurementTemplateRequest req = new MeasurementTemplateRequest();
            req.setName("Test");
            req.setDeviceCode("DLS-1");
            req.setBlocks(List.of(block));

            assertThrows(IllegalArgumentException.class, () -> service.create(1L, req));
        }

        @Test
        @DisplayName("správně nastaví vazby mezi blokem a poli")
        void setsCorrectBlockFieldRelations() {
            Project project = createProject(1L);
            Device device = createDevice("DLS-1");

            when(projectService.getProjectById(1L)).thenReturn(Optional.of(project));
            when(deviceRepository.findByCode("DLS-1")).thenReturn(Optional.of(device));
            when(templateRepository.save(any())).thenAnswer(i -> i.getArgument(0));

            MeasurementTemplateRequest req = createValidRequest();
            MeasurementTemplate result = service.create(1L, req);

            MeasurementTemplateBlock block = result.getBlocks().get(0);
            MeasurementTemplateField field = result.getFields().get(0);

            assertEquals(result, block.getTemplate());
            assertEquals(result, field.getTemplate());
            assertEquals(block, field.getBlock());
        }
    }

    @Nested
    @DisplayName("getOne() - načtení šablony")
    class GetOneTests {

        @Test
        @DisplayName("vrátí existující šablonu")
        void returnsExistingTemplate() {
            MeasurementTemplate template = new MeasurementTemplate();
            template.setId(1L);
            template.setName("Test");

            when(templateRepository.findById(1L)).thenReturn(Optional.of(template));

            MeasurementTemplate result = service.getOne(1L);

            assertNotNull(result);
            assertEquals(1L, result.getId());
        }

        @Test
        @DisplayName("neexistující šablona vyhodí NotFoundException")
        void throwsOnNotFound() {
            when(templateRepository.findById(999L)).thenReturn(Optional.empty());

            assertThrows(NotFoundException.class, () -> service.getOne(999L));
        }
    }

    @Nested
    @DisplayName("update() - aktualizace šablony")
    class UpdateTests {

        @Test
        @DisplayName("aktualizuje název šablony")
        void updatesName() {
            MeasurementTemplate existing = new MeasurementTemplate();
            existing.setId(1L);
            existing.setName("Old Name");
            existing.setBlocks(new ArrayList<>());
            existing.setFields(new ArrayList<>());

            when(templateRepository.findById(1L)).thenReturn(Optional.of(existing));
            when(templateRepository.save(any())).thenAnswer(i -> i.getArgument(0));

            MeasurementTemplateRequest req = new MeasurementTemplateRequest();
            req.setName("New Name");

            MeasurementTemplate result = service.update(1L, req);

            assertEquals("New Name", result.getName());
        }

        @Test
        @DisplayName("aktualizuje zařízení šablony")
        void updatesDevice() {
            Device newDevice = createDevice("NEW-DEVICE");
            MeasurementTemplate existing = new MeasurementTemplate();
            existing.setId(1L);
            existing.setName("Test");
            existing.setBlocks(new ArrayList<>());
            existing.setFields(new ArrayList<>());

            when(templateRepository.findById(1L)).thenReturn(Optional.of(existing));
            when(deviceRepository.findByCode("NEW-DEVICE")).thenReturn(Optional.of(newDevice));
            when(templateRepository.save(any())).thenAnswer(i -> i.getArgument(0));

            MeasurementTemplateRequest req = new MeasurementTemplateRequest();
            req.setDeviceCode("new-device"); // lowercase - should be normalized

            MeasurementTemplate result = service.update(1L, req);

            assertEquals(newDevice, result.getDevice());
        }
    }

    @Nested
    @DisplayName("delete() - smazání šablony")
    class DeleteTests {

        @Test
        @DisplayName("smaže existující šablonu")
        void deletesExisting() {
            MeasurementTemplate template = new MeasurementTemplate();
            template.setId(1L);

            when(templateRepository.findById(1L)).thenReturn(Optional.of(template));

            service.delete(1L);

            verify(templateRepository).delete(template);
        }

        @Test
        @DisplayName("neexistující šablona vyhodí NotFoundException")
        void throwsOnNotFound() {
            when(templateRepository.findById(999L)).thenReturn(Optional.empty());

            assertThrows(NotFoundException.class, () -> service.delete(999L));
        }
    }

    @Nested
    @DisplayName("deleteAll() - hromadné smazání")
    class DeleteAllTests {

        @Test
        @DisplayName("smaže více šablon najednou")
        void deletesMultiple() {
            List<Long> ids = List.of(1L, 2L, 3L);

            service.deleteAll(ids);

            verify(templateRepository).deleteAllById(ids);
        }

        @Test
        @DisplayName("prázdný seznam nevolá repository")
        void emptyListSkipsRepository() {
            service.deleteAll(new ArrayList<>());

            verify(templateRepository, never()).deleteAllById(anyList());
        }

        @Test
        @DisplayName("null seznam nevolá repository")
        void nullListSkipsRepository() {
            service.deleteAll(null);

            verify(templateRepository, never()).deleteAllById(anyList());
        }
    }

    @Nested
    @DisplayName("listByProject() - seznam šablon")
    class ListByProjectTests {

        @Test
        @DisplayName("vrátí šablony projektu")
        void returnsProjectTemplates() {
            MeasurementTemplate t1 = new MeasurementTemplate();
            t1.setId(1L);
            t1.setName("Template A");

            MeasurementTemplate t2 = new MeasurementTemplate();
            t2.setId(2L);
            t2.setName("Template B");

            when(templateRepository.findByProject_IdOrderByNameAsc(1L))
                    .thenReturn(List.of(t1, t2));

            List<MeasurementTemplate> result = service.listByProject(1L);

            assertEquals(2, result.size());
            assertEquals("Template A", result.get(0).getName());
        }

        @Test
        @DisplayName("prázdný projekt vrátí prázdný seznam")
        void emptyProjectReturnsEmptyList() {
            when(templateRepository.findByProject_IdOrderByNameAsc(1L))
                    .thenReturn(new ArrayList<>());

            List<MeasurementTemplate> result = service.listByProject(1L);

            assertTrue(result.isEmpty());
        }
    }
}
