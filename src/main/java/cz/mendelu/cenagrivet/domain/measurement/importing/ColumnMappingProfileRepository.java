package cz.mendelu.cenagrivet.domain.measurement.importing;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Repository pro přístup k uloženým mapováním sloupců a sérií.
 */
public interface ColumnMappingProfileRepository extends JpaRepository<ColumnMappingProfile, Long> {

        /**
         * Najde mapování pro daný sloupec a šablonu.
         */
        Optional<ColumnMappingProfile> findByTemplate_IdAndSourceColumnNormalized(
                        Long templateId, String sourceColumnNormalized);

        /**
         * Najde mapování pro daný sloupec, šablonu a typ.
         */
        Optional<ColumnMappingProfile> findByTemplate_IdAndSourceColumnNormalizedAndMappingType(
                        Long templateId, String sourceColumnNormalized, String mappingType);

        /**
         * Najde všechna mapování pro šablonu, seřazená podle počtu použití.
         */
        List<ColumnMappingProfile> findByTemplate_IdOrderByUseCountDesc(Long templateId);

        /**
         * Najde všechna VALUE mapování pro šablonu.
         */
        List<ColumnMappingProfile> findByTemplate_IdAndMappingTypeOrderByUseCountDesc(
                        Long templateId, String mappingType);

        /**
         * Najde mapování pro více sloupců najednou (batch lookup).
         */
        @Query("SELECT c FROM ColumnMappingProfile c WHERE c.template.id = :templateId " +
                        "AND c.sourceColumnNormalized IN :columns ORDER BY c.useCount DESC")
        List<ColumnMappingProfile> findByTemplateAndColumns(
                        @Param("templateId") Long templateId,
                        @Param("columns") List<String> columns);

        /**
         * Najde VALUE mapování pro více sloupců.
         */
        @Query("SELECT c FROM ColumnMappingProfile c WHERE c.template.id = :templateId " +
                        "AND c.mappingType = 'VALUE' AND c.sourceColumnNormalized IN :columns " +
                        "ORDER BY c.useCount DESC")
        List<ColumnMappingProfile> findValueMappingsByTemplateAndColumns(
                        @Param("templateId") Long templateId,
                        @Param("columns") List<String> columns);

        /**
         * Najde SERIES mapování pro více bloků.
         */
        @Query("SELECT c FROM ColumnMappingProfile c WHERE c.template.id = :templateId " +
                        "AND c.mappingType = 'SERIES' AND c.sourceColumnNormalized IN :blocks " +
                        "ORDER BY c.useCount DESC")
        List<ColumnMappingProfile> findSeriesMappingsByTemplateAndBlocks(
                        @Param("templateId") Long templateId,
                        @Param("blocks") List<String> blocks);

        /**
         * Smaže všechna mapování pro šablonu.
         */
        void deleteByTemplate_Id(Long templateId);
}
