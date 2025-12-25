package cz.mendelu.cenagrivet.domain.integration;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * Request DTO pro příjem dat z laboratorních přístrojů.
 * 
 * <p>Tento formát je navržen tak, aby byl univerzální pro různé typy
 * přístrojů (spektrofotometry, Zetasizer, HPLC, atd.) a zároveň
 * odpovídal struktuře šablon měření v systému.</p>
 * 
 * <h3>Příklad pro Zetasizer:</h3>
 * <pre>
 * {
 *   "deviceCode": "ZETASIZER_01",
 *   "projectId": 1,
 *   "templateId": 5,
 *   "timestamp": 1703318400000,
 *   "measurementType": "DLS",
 *   "measuredBy": "device@lab.local",
 *   "values": [
 *     {"name": "Z-Average", "numberValue": 142.5, "type": "float"},
 *     {"name": "PDI", "numberValue": 0.15, "type": "float"},
 *     {"name": "Sample Name", "textValue": "Sample_001", "type": "text"}
 *   ],
 *   "series": [
 *     {
 *       "seriesType": "SIZE_DISTRIBUTION",
 *       "seriesName": "Size Distribution by Intensity",
 *       "xUnit": "nm",
 *       "yUnit": "%",
 *       "xValues": [0.4, 0.5, 0.6, ...],
 *       "yValues": [0.0, 0.1, 0.5, ...]
 *     }
 *   ],
 *   "note": "Automatic measurement from Zetasizer"
 * }
 * </pre>
 */
@Data
public class DeviceIngestRequest {

    /**
     * Kód přístroje registrovaného v systému.
     * Musí odpovídat Device.code.
     */
    @NotBlank(message = "Device code is required")
    private String deviceCode;

    /**
     * ID projektu, do kterého bude měření uloženo.
     */
    @NotNull(message = "Project ID is required")
    private Long projectId;

    /**
     * ID šablony měření. Pokud není uvedeno, data budou
     * uložena bez vazby na šablonu (volná struktura).
     */
    private Long templateId;

    /**
     * Čas měření v epoch milliseconds.
     * Pokud není uvedeno, použije se aktuální čas serveru.
     */
    private Long timestamp;

    /**
     * Typ měření (např. "DLS", "UV-VIS", "HPLC").
     * Volitelný identifikátor pro kategorizaci.
     */
    private String measurementType;

    /**
     * Uživatelské jméno nebo identifikátor operátora.
     * Pokud není uvedeno, použije se "DEVICE_API".
     */
    private String measuredBy;

    /**
     * Poznámka k měření.
     */
    private String note;

    /**
     * Seznam naměřených hodnot.
     * Struktura odpovídá polím definovaným v šabloně.
     */
    private List<IngestValue> values;

    /**
     * Datové série (např. distribuční křivky, spektra).
     */
    private List<IngestSeries> series;

    /**
     * Metadata specifická pro přístroj (volitelné).
     * Může obsahovat dodatečné informace jako verze firmware,
     * sériové číslo měření, teplota komory atd.
     */
    private java.util.Map<String, Object> deviceMetadata;

    /**
     * Reprezentuje jednu naměřenou hodnotu.
     */
    @Data
    public static class IngestValue {
        /**
         * Název pole (musí odpovídat poli v šabloně).
         */
        @NotBlank(message = "Value name is required")
        private String name;

        /**
         * Datový typ: "float", "int", "text", "bool", "date".
         * Pokud není uvedeno, odvozuje se z hodnoty.
         */
        private String type;

        /**
         * Číselná hodnota (pro float/int typy).
         */
        private Double numberValue;

        /**
         * Textová hodnota.
         */
        private String textValue;

        /**
         * Booleovská hodnota.
         */
        private Boolean boolValue;

        /**
         * Datum jako epoch milliseconds.
         */
        private Long dateValue;

        /**
         * Index záznamu (pro repeating groups).
         * Výchozí hodnota: 1
         */
        private Integer recordIndex;

        /**
         * Index bloku/sekce v šabloně.
         * Výchozí hodnota: 1
         */
        private Integer blockIndex;
    }

    /**
     * Reprezentuje datovou sérii (křivku).
     */
    @Data
    public static class IngestSeries {
        /**
         * Typ série (např. "SIZE_DISTRIBUTION", "SPECTRUM", "CHROMATOGRAM").
         */
        @NotBlank(message = "Series type is required")
        private String seriesType;

        /**
         * Název série (volitelný).
         */
        private String seriesName;

        /**
         * Jednotka osy X.
         */
        private String xUnit;

        /**
         * Jednotka osy Y.
         */
        private String yUnit;

        /**
         * Hodnoty osy X.
         */
        private List<Double> xValues;

        /**
         * Hodnoty osy Y.
         */
        private List<Double> yValues;
    }
}
