package cz.mendelu.cenagrivet.domain.measurement.importing;

import cz.mendelu.cenagrivet.domain.measurement.template.MeasurementTemplate;
import cz.mendelu.cenagrivet.domain.measurement.template.MeasurementTemplateRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit testy pro ColumnMappingService.
 * Testuje ukládání a načítání mapování sloupců a sérií.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("ColumnMappingService")
class ColumnMappingServiceTest {

    @Mock
    private ColumnMappingProfileRepository repository;
    @Mock
    private MeasurementTemplateRepository templateRepository;

    private ColumnMappingService service;

    @BeforeEach
    void setUp() {
        service = new ColumnMappingService(repository, templateRepository);
    }

    private MeasurementTemplate createTemplate(Long id) {
        MeasurementTemplate t = new MeasurementTemplate();
        t.setId(id);
        t.setName("Test Template");
        return t;
    }

    @Nested
    @DisplayName("saveMappings() - VALUE")
    class SaveMappingsTests {

        @Test
        @DisplayName("uloží nové VALUE mapování")
        void savesNewMapping() {
            MeasurementTemplate template = createTemplate(1L);
            when(templateRepository.findById(1L)).thenReturn(Optional.of(template));
            when(repository.findByTemplate_IdAndSourceColumnNormalizedAndMappingType(
                    eq(1L), anyString(), eq(ColumnMappingProfile.TYPE_VALUE)))
                    .thenReturn(Optional.empty());
            when(repository.save(any())).thenAnswer(i -> i.getArgument(0));

            Map<String, String> mapping = Map.of("Teplota [°C]", "temperature");
            service.saveMappings(1L, mapping);

            ArgumentCaptor<ColumnMappingProfile> captor = ArgumentCaptor.forClass(ColumnMappingProfile.class);
            verify(repository).save(captor.capture());

            ColumnMappingProfile saved = captor.getValue();
            assertEquals("temperature", saved.getTargetFieldName());
            assertEquals(ColumnMappingProfile.TYPE_VALUE, saved.getMappingType());
            assertEquals(1, saved.getUseCount());
        }

        @Test
        @DisplayName("zvýší počítadlo pro existující mapování")
        void incrementsCountForExisting() {
            MeasurementTemplate template = createTemplate(1L);
            when(templateRepository.findById(1L)).thenReturn(Optional.of(template));

            ColumnMappingProfile existing = new ColumnMappingProfile();
            existing.setId(10L);
            existing.setTemplate(template);
            existing.setMappingType(ColumnMappingProfile.TYPE_VALUE);
            existing.setSourceColumnNormalized("teplota_c_");
            existing.setTargetFieldName("temperature");
            existing.setUseCount(5);

            when(repository.findByTemplate_IdAndSourceColumnNormalizedAndMappingType(
                    eq(1L), eq("teplota_c_"), eq(ColumnMappingProfile.TYPE_VALUE)))
                    .thenReturn(Optional.of(existing));
            when(repository.save(any())).thenAnswer(i -> i.getArgument(0));

            Map<String, String> mapping = Map.of("Teplota [°C]", "temperature");
            service.saveMappings(1L, mapping);

            verify(repository).save(existing);
            assertEquals(6, existing.getUseCount());
        }

        @Test
        @DisplayName("přepíše mapování pokud se změní cílové pole")
        void overwritesIfTargetChanges() {
            MeasurementTemplate template = createTemplate(1L);
            when(templateRepository.findById(1L)).thenReturn(Optional.of(template));

            ColumnMappingProfile existing = new ColumnMappingProfile();
            existing.setTemplate(template);
            existing.setMappingType(ColumnMappingProfile.TYPE_VALUE);
            existing.setSourceColumnNormalized("teplota_c_");
            existing.setTargetFieldName("old_field");
            existing.setUseCount(10);

            when(repository.findByTemplate_IdAndSourceColumnNormalizedAndMappingType(
                    eq(1L), eq("teplota_c_"), eq(ColumnMappingProfile.TYPE_VALUE)))
                    .thenReturn(Optional.of(existing));
            when(repository.save(any())).thenAnswer(i -> i.getArgument(0));

            Map<String, String> mapping = Map.of("Teplota [°C]", "new_field");
            service.saveMappings(1L, mapping);

            assertEquals("new_field", existing.getTargetFieldName());
            assertEquals(1, existing.getUseCount()); // Reset
        }
    }

    @Nested
    @DisplayName("findMappings() - VALUE")
    class FindMappingsTests {

        @Test
        @DisplayName("najde uložená VALUE mapování")
        void findsSavedMappings() {
            ColumnMappingProfile p1 = new ColumnMappingProfile();
            p1.setSourceColumnNormalized("teplota");
            p1.setTargetFieldName("temperature");
            p1.setMappingType(ColumnMappingProfile.TYPE_VALUE);
            p1.setUseCount(5);

            ColumnMappingProfile p2 = new ColumnMappingProfile();
            p2.setSourceColumnNormalized("ph");
            p2.setTargetFieldName("ph_value");
            p2.setMappingType(ColumnMappingProfile.TYPE_VALUE);
            p2.setUseCount(3);

            when(repository.findValueMappingsByTemplateAndColumns(eq(1L), anyList()))
                    .thenReturn(List.of(p1, p2));

            Map<String, String> result = service.findMappings(1L, List.of("Teplota", "pH"));

            assertEquals(2, result.size());
            assertEquals("temperature", result.get("teplota"));
            assertEquals("ph_value", result.get("ph"));
        }

        @Test
        @DisplayName("vrátí prázdnou mapu pro prázdné headers")
        void returnsEmptyForEmptyHeaders() {
            Map<String, String> result = service.findMappings(1L, List.of());
            assertTrue(result.isEmpty());
        }
    }

    @Nested
    @DisplayName("saveSeriesMappings() - SERIES")
    class SaveSeriesMappingsTests {

        @Test
        @DisplayName("uloží nové SERIES mapování")
        void savesNewSeriesMapping() {
            MeasurementTemplate template = createTemplate(1L);
            when(templateRepository.findById(1L)).thenReturn(Optional.of(template));
            when(repository.findByTemplate_IdAndSourceColumnNormalizedAndMappingType(
                    eq(1L), anyString(), eq(ColumnMappingProfile.TYPE_SERIES)))
                    .thenReturn(Optional.empty());
            when(repository.save(any())).thenAnswer(i -> i.getArgument(0));

            Map<String, String> mapping = Map.of("Size Distribution", "SIZE_DISTRIBUTION");
            service.saveSeriesMappings(1L, mapping);

            ArgumentCaptor<ColumnMappingProfile> captor = ArgumentCaptor.forClass(ColumnMappingProfile.class);
            verify(repository).save(captor.capture());

            ColumnMappingProfile saved = captor.getValue();
            assertEquals("SIZE_DISTRIBUTION", saved.getTargetSeriesType());
            assertEquals(ColumnMappingProfile.TYPE_SERIES, saved.getMappingType());
        }
    }

    @Nested
    @DisplayName("suggestMappings() - VALUE")
    class SuggestMappingsTests {

        @Test
        @DisplayName("preferuje naučená mapování")
        void prefersLearnedMappings() {
            ColumnMappingProfile learned = new ColumnMappingProfile();
            learned.setSourceColumnNormalized("teplota");
            learned.setTargetFieldName("temp_field");
            learned.setMappingType(ColumnMappingProfile.TYPE_VALUE);
            learned.setUseCount(10);

            when(repository.findValueMappingsByTemplateAndColumns(eq(1L), anyList()))
                    .thenReturn(List.of(learned));

            Map<String, ColumnMappingService.SuggestedMapping> result = service.suggestMappings(
                    1L,
                    List.of("Teplota"),
                    List.of("temp_field", "other_field"));

            assertEquals(1, result.size());
            ColumnMappingService.SuggestedMapping suggestion = result.get("Teplota");
            assertNotNull(suggestion);
            assertEquals("temp_field", suggestion.targetFieldName());
            assertEquals("LEARNED", suggestion.matchType());
            assertEquals(0.95, suggestion.confidence());
        }

        @Test
        @DisplayName("najde přesnou shodu názvu")
        void findsExactMatch() {
            when(repository.findValueMappingsByTemplateAndColumns(eq(1L), anyList()))
                    .thenReturn(List.of());

            Map<String, ColumnMappingService.SuggestedMapping> result = service.suggestMappings(
                    1L,
                    List.of("temperature"),
                    List.of("temperature", "ph"));

            ColumnMappingService.SuggestedMapping suggestion = result.get("temperature");
            assertNotNull(suggestion);
            assertEquals("temperature", suggestion.targetFieldName());
            assertEquals("EXACT_MATCH", suggestion.matchType());
        }
    }
}
