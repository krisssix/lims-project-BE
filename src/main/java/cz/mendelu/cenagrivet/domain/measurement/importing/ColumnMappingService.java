package cz.mendelu.cenagrivet.domain.measurement.importing;

import cz.mendelu.cenagrivet.domain.measurement.importing.util.HeaderNormalizer;
import cz.mendelu.cenagrivet.domain.measurement.template.MeasurementTemplate;
import cz.mendelu.cenagrivet.domain.measurement.template.MeasurementTemplateRepository;
import cz.mendelu.cenagrivet.utils.exceptions.NotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Service pro správu mapování sloupců a sérií při importu.
 * 
 * <p>
 * Ukládá a načítá mapování mezi názvy sloupců/bloků v importovaných souborech
 * a poli/sériemi v šablonách měření. Díky tomu se systém "učí" z předchozích
 * importů a automaticky navrhuje mapování pro známé struktury.
 * </p>
 * 
 * <h3>Typy mapování:</h3>
 * <ul>
 * <li><b>VALUE</b> - sloupec → pole šablony (MeasurementValue)</li>
 * <li><b>SERIES</b> - blok → typ série (MeasurementSeries)</li>
 * </ul>
 */
@Service
public class ColumnMappingService {

    private static final Logger log = LoggerFactory.getLogger(ColumnMappingService.class);

    private final ColumnMappingProfileRepository repository;
    private final MeasurementTemplateRepository templateRepository;

    public ColumnMappingService(ColumnMappingProfileRepository repository,
            MeasurementTemplateRepository templateRepository) {
        this.repository = repository;
        this.templateRepository = templateRepository;
    }

    // ============ VALUE MAPPINGS ============

    /**
     * Uloží mapování sloupců z úspěšného importu (VALUE typ).
     * 
     * @param templateId ID šablony
     * @param mapping    Mapa: původní název sloupce → název pole v šabloně
     */
    @Transactional
    public void saveMappings(Long templateId, Map<String, String> mapping) {
        saveTypedMappings(templateId, mapping, ColumnMappingProfile.TYPE_VALUE);
    }

    /**
     * Najde uložená VALUE mapování pro dané sloupce.
     */
    @Transactional(readOnly = true)
    public Map<String, String> findMappings(Long templateId, List<String> headers) {
        return findTypedMappings(templateId, headers, ColumnMappingProfile.TYPE_VALUE);
    }

    // ============ SERIES MAPPINGS ============

    /**
     * Uloží mapování bloků na série z úspěšného importu (SERIES typ).
     * 
     * @param templateId    ID šablony
     * @param seriesMapping Mapa: název bloku → typ série (SIZE_DISTRIBUTION,
     *                      X_INTENSITY, ...)
     */
    @Transactional
    public void saveSeriesMappings(Long templateId, Map<String, String> seriesMapping) {
        if (seriesMapping == null || seriesMapping.isEmpty()) {
            return;
        }

        MeasurementTemplate template = templateRepository.findById(templateId)
                .orElseThrow(() -> new NotFoundException("Template not found: " + templateId));

        for (Map.Entry<String, String> entry : seriesMapping.entrySet()) {
            String sourceRaw = entry.getKey();
            String targetSeriesType = entry.getValue();

            if (sourceRaw == null || targetSeriesType == null ||
                    sourceRaw.isBlank() || targetSeriesType.isBlank()) {
                continue;
            }

            String sourceNormalized = HeaderNormalizer.normalize(sourceRaw);

            Optional<ColumnMappingProfile> existing = repository
                    .findByTemplate_IdAndSourceColumnNormalizedAndMappingType(
                            templateId, sourceNormalized, ColumnMappingProfile.TYPE_SERIES);

            if (existing.isPresent()) {
                ColumnMappingProfile profile = existing.get();
                if (targetSeriesType.equals(profile.getTargetSeriesType())) {
                    profile.setUseCount(profile.getUseCount() + 1);
                } else {
                    profile.setTargetSeriesType(targetSeriesType);
                    profile.setUseCount(1);
                    log.info("Series mapping updated: {} → {} (was: {})",
                            sourceNormalized, targetSeriesType, profile.getTargetSeriesType());
                }
                profile.setSourceColumnRaw(sourceRaw);
                repository.save(profile);
            } else {
                ColumnMappingProfile profile = ColumnMappingProfile.createSeriesMapping(
                        template, sourceNormalized, sourceRaw, targetSeriesType);
                repository.save(profile);
                log.info("New series mapping saved: {} → {} for template {}",
                        sourceNormalized, targetSeriesType, templateId);
            }
        }
    }

    /**
     * Najde uložená SERIES mapování pro dané bloky.
     * 
     * @return Mapa: normalizovaný název bloku → typ série
     */
    @Transactional(readOnly = true)
    public Map<String, String> findSeriesMappings(Long templateId, List<String> blockNames) {
        if (blockNames == null || blockNames.isEmpty()) {
            return Map.of();
        }

        List<String> normalizedBlocks = blockNames.stream()
                .map(HeaderNormalizer::normalize)
                .filter(h -> !h.isBlank())
                .collect(Collectors.toList());

        if (normalizedBlocks.isEmpty()) {
            return Map.of();
        }

        List<ColumnMappingProfile> profiles = repository
                .findSeriesMappingsByTemplateAndBlocks(templateId, normalizedBlocks);

        Map<String, String> result = new LinkedHashMap<>();
        for (ColumnMappingProfile profile : profiles) {
            result.putIfAbsent(profile.getSourceColumnNormalized(), profile.getTargetSeriesType());
        }

        log.debug("Found {} series mappings for template {} from {} blocks",
                result.size(), templateId, blockNames.size());

        return result;
    }

    /**
     * Navrhne mapování bloků na typy sérií.
     */
    @Transactional(readOnly = true)
    public Map<String, SuggestedSeriesMapping> suggestSeriesMappings(
            Long templateId,
            List<String> blockNames,
            List<String> availableSeriesTypes) {

        Map<String, SuggestedSeriesMapping> result = new LinkedHashMap<>();

        // Načti uložená mapování
        Map<String, String> savedMappings = findSeriesMappings(templateId, blockNames);
        Set<String> usedTypes = new HashSet<>();

        for (String blockName : blockNames) {
            String normalized = HeaderNormalizer.normalize(blockName);

            // Priorita 1: Uložené mapování
            if (savedMappings.containsKey(normalized)) {
                String targetType = savedMappings.get(normalized);
                if (!usedTypes.contains(targetType)) {
                    result.put(blockName, new SuggestedSeriesMapping(targetType, "LEARNED", 0.95));
                    usedTypes.add(targetType);
                    continue;
                }
            }

            // Priorita 2: Heuristika podle názvu bloku
            for (String seriesType : availableSeriesTypes) {
                String normalizedType = HeaderNormalizer.normalize(seriesType);
                if ((normalized.contains(normalizedType) || normalizedType.contains(normalized))
                        && !usedTypes.contains(seriesType)) {
                    result.put(blockName, new SuggestedSeriesMapping(seriesType, "HEURISTIC", 0.7));
                    usedTypes.add(seriesType);
                    break;
                }
            }
        }

        return result;
    }

    // ============ COMMON SUGGEST METHOD ============

    /**
     * Vytvoří návrh mapování kombinací uložených mapování a heuristik (pro VALUE).
     */
    @Transactional(readOnly = true)
    public Map<String, SuggestedMapping> suggestMappings(
            Long templateId,
            List<String> headers,
            List<String> templateFieldNames) {

        Map<String, SuggestedMapping> result = new LinkedHashMap<>();
        Map<String, String> savedMappings = findMappings(templateId, headers);
        Set<String> usedFields = new HashSet<>();

        for (String header : headers) {
            String normalized = HeaderNormalizer.normalize(header);

            // Priorita 1: Uložené mapování
            if (savedMappings.containsKey(normalized)) {
                String targetField = savedMappings.get(normalized);
                if (!usedFields.contains(targetField)) {
                    result.put(header, new SuggestedMapping(targetField, "LEARNED", 0.95));
                    usedFields.add(targetField);
                    continue;
                }
            }

            // Priorita 2: Přesná shoda názvu pole
            for (String fieldName : templateFieldNames) {
                String normalizedField = HeaderNormalizer.normalize(fieldName);
                if (normalized.equals(normalizedField) && !usedFields.contains(fieldName)) {
                    result.put(header, new SuggestedMapping(fieldName, "EXACT_MATCH", 0.9));
                    usedFields.add(fieldName);
                    break;
                }
            }

            // Priorita 3: Částečná shoda (obsahuje)
            if (!result.containsKey(header)) {
                for (String fieldName : templateFieldNames) {
                    String normalizedField = HeaderNormalizer.normalize(fieldName);
                    if ((normalized.contains(normalizedField) || normalizedField.contains(normalized))
                            && !usedFields.contains(fieldName)) {
                        result.put(header, new SuggestedMapping(fieldName, "PARTIAL_MATCH", 0.7));
                        usedFields.add(fieldName);
                        break;
                    }
                }
            }
        }

        return result;
    }

    // ============ PRIVATE HELPERS ============

    private void saveTypedMappings(Long templateId, Map<String, String> mapping, String mappingType) {
        if (mapping == null || mapping.isEmpty()) {
            return;
        }

        MeasurementTemplate template = templateRepository.findById(templateId)
                .orElseThrow(() -> new NotFoundException("Template not found: " + templateId));

        for (Map.Entry<String, String> entry : mapping.entrySet()) {
            String sourceRaw = entry.getKey();
            String targetFieldName = entry.getValue();

            if (sourceRaw == null || targetFieldName == null ||
                    sourceRaw.isBlank() || targetFieldName.isBlank()) {
                continue;
            }

            String sourceNormalized = HeaderNormalizer.normalize(sourceRaw);

            Optional<ColumnMappingProfile> existing = repository
                    .findByTemplate_IdAndSourceColumnNormalizedAndMappingType(
                            templateId, sourceNormalized, mappingType);

            if (existing.isPresent()) {
                ColumnMappingProfile profile = existing.get();
                if (targetFieldName.equals(profile.getTargetFieldName())) {
                    profile.setUseCount(profile.getUseCount() + 1);
                } else {
                    profile.setTargetFieldName(targetFieldName);
                    profile.setUseCount(1);
                    log.info("Mapping updated: {} → {} (was: {})",
                            sourceNormalized, targetFieldName, profile.getTargetFieldName());
                }
                profile.setSourceColumnRaw(sourceRaw);
                repository.save(profile);
            } else {
                ColumnMappingProfile profile = ColumnMappingProfile.createValueMapping(
                        template, sourceNormalized, sourceRaw, targetFieldName);
                repository.save(profile);
                log.info("New mapping saved: {} → {} for template {}",
                        sourceNormalized, targetFieldName, templateId);
            }
        }
    }

    private Map<String, String> findTypedMappings(Long templateId, List<String> headers, String mappingType) {
        if (headers == null || headers.isEmpty()) {
            return Map.of();
        }

        List<String> normalizedHeaders = headers.stream()
                .map(HeaderNormalizer::normalize)
                .filter(h -> !h.isBlank())
                .collect(Collectors.toList());

        if (normalizedHeaders.isEmpty()) {
            return Map.of();
        }

        List<ColumnMappingProfile> profiles = ColumnMappingProfile.TYPE_VALUE.equals(mappingType)
                ? repository.findValueMappingsByTemplateAndColumns(templateId, normalizedHeaders)
                : repository.findSeriesMappingsByTemplateAndBlocks(templateId, normalizedHeaders);

        Map<String, String> result = new LinkedHashMap<>();
        for (ColumnMappingProfile profile : profiles) {
            String target = ColumnMappingProfile.TYPE_VALUE.equals(mappingType)
                    ? profile.getTargetFieldName()
                    : profile.getTargetSeriesType();
            result.putIfAbsent(profile.getSourceColumnNormalized(), target);
        }

        return result;
    }

    // ============ RESULT DTOs ============

    /**
     * Záznam o navrženém mapování pro hodnoty.
     */
    public record SuggestedMapping(
            String targetFieldName,
            String matchType, // LEARNED, EXACT_MATCH, PARTIAL_MATCH
            double confidence // 0.0 - 1.0
    ) {
    }

    /**
     * Záznam o navrženém mapování pro série.
     */
    public record SuggestedSeriesMapping(
            String targetSeriesType,
            String matchType, // LEARNED, HEURISTIC
            double confidence) {
    }

    /**
     * DTO pro seznam naučených mapování (pro správu).
     */
    public record LearnedMappingDTO(
            Long id,
            String sourceColumnRaw,
            String targetFieldName, // or targetSeriesType
            String mappingType, // VALUE or SERIES
            long useCount,
            Long lastUsed) {
    }

    /**
     * Získá všechna naučená mapování pro danou šablonu.
     */
    @Transactional(readOnly = true)
    public List<LearnedMappingDTO> getAllMappings(Long templateId) {
        return repository.findByTemplate_IdOrderByUseCountDesc(templateId).stream()
                .map(p -> new LearnedMappingDTO(
                        p.getId(),
                        p.getSourceColumnRaw(),
                        ColumnMappingProfile.TYPE_VALUE.equals(p.getMappingType())
                                ? p.getTargetFieldName()
                                : p.getTargetSeriesType(),
                        p.getMappingType(),
                        p.getUseCount(),
                        p.getLastUsedAt()))
                .collect(Collectors.toList());
    }

    /**
     * Smaže konkrétní mapování podle ID.
     */
    @Transactional
    public void deleteMapping(Long mappingId) {
        repository.deleteById(mappingId);
        log.info("Deleted mapping with ID: {}", mappingId);
    }
}
