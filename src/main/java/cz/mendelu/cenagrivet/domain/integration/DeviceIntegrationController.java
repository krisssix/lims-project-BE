package cz.mendelu.cenagrivet.domain.integration;

import cz.mendelu.cenagrivet.domain.measurement.Measurement;
import cz.mendelu.cenagrivet.domain.measurement.MeasurementResponse;
import cz.mendelu.cenagrivet.domain.measurement.MeasurementService;
import cz.mendelu.cenagrivet.domain.measurement.series.MeasurementSeries;
import cz.mendelu.cenagrivet.domain.measurement.template.MeasurementTemplate;
import cz.mendelu.cenagrivet.domain.measurement.template.MeasurementTemplateField;
import cz.mendelu.cenagrivet.domain.measurement.template.MeasurementTemplateRepository;
import cz.mendelu.cenagrivet.domain.measurement.value.MeasurementValue;
import cz.mendelu.cenagrivet.domain.reservation.device.Device;
import cz.mendelu.cenagrivet.domain.reservation.device.DeviceRepository;
import cz.mendelu.cenagrivet.utils.exceptions.NotFoundException;
import cz.mendelu.cenagrivet.utils.response.ObjectResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.scheduling.annotation.Async;

/**
 * REST Controller pro příjem dat z laboratorních přístrojů s API.
 * 
 * <p>
 * Tento endpoint slouží jako vstupní bod pro automatizovaný příjem měření
 * z digitálních přístrojů, které podporují zasílání dat přes HTTP/REST API.
 * Přístroj se autentizuje pomocí API klíče a zasílá data ve standardizovaném
 * formátu.
 * </p>
 * 
 * <h3>Podporované scénáře integrace:</h3>
 * <ul>
 * <li><b>Push model:</b> Přístroj aktivně zasílá data po každém měření</li>
 * <li><b>Webhook:</b> Systém třetí strany notifikuje o dostupných datech</li>
 * <li><b>Batch import:</b> Periodické zasílání více měření najednou</li>
 * </ul>
 * 
 * <h3>Autentizace:</h3>
 * <p>
 * Přístroje se autentizují pomocí API klíče v hlavičce X-Device-Api-Key.
 * Klíč je vázán na konkrétní přístroj (Device) a projekt.
 * </p>
 * 
 * <h3>Příklad použití:</h3>
 * 
 * <pre>
 * POST /api/v1/device-integration/ingest
 * Headers:
 *   X-Device-Api-Key: abc123...
 *   Content-Type: application/json
 * Body:
 * {
 *   "deviceCode": "ZETASIZER_01",
 *   "projectId": 1,
 *   "templateId": 5,
 *   "timestamp": 1703318400000,
 *   "values": [
 *     {"name": "Z-Average", "numberValue": 142.5},
 *     {"name": "PDI", "numberValue": 0.15}
 *   ],
 *   "series": [
 *     {"seriesType": "SIZE_DISTRIBUTION", "xValues": [...], "yValues": [...]}
 *   ]
 * }
 * </pre>
 * 
 * @see DeviceIngestRequest
 * @see DeviceApiKeyService
 */
@RestController
@RequestMapping("/api/v1/device-integration")
public class DeviceIntegrationController {

    private static final Logger log = LoggerFactory.getLogger(DeviceIntegrationController.class);

    private final MeasurementService measurementService;
    private final DeviceRepository deviceRepository;
    private final MeasurementTemplateRepository templateRepository;
    private final DeviceApiKeyService apiKeyService;
    private final ObjectMapper objectMapper;

    public DeviceIntegrationController(
            MeasurementService measurementService,
            DeviceRepository deviceRepository,
            MeasurementTemplateRepository templateRepository,
            DeviceApiKeyService apiKeyService,
            ObjectMapper objectMapper) {
        this.measurementService = measurementService;
        this.deviceRepository = deviceRepository;
        this.templateRepository = templateRepository;
        this.apiKeyService = apiKeyService;
        this.objectMapper = objectMapper;
    }

    /**
     * Přijme měření z přístroje s API.
     * 
     * <p>
     * Endpoint validuje API klíč, ověří existenci přístroje a šablony,
     * transformuje data do interního formátu a uloží měření.
     * </p>
     *
     * @param apiKey  API klíč přístroje (hlavička X-Device-Api-Key)
     * @param request Data měření z přístroje
     * @return Uložené měření
     */
    @PostMapping("/ingest")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public ObjectResponse<MeasurementResponse> ingestMeasurement(
            @RequestHeader("X-Device-Api-Key") String apiKey,
            @Valid @RequestBody DeviceIngestRequest request) {

        log.info("Received device integration request for device: {}", request.getDeviceCode());

        // 1. Validace API klíče
        DeviceApiKey validatedKey = apiKeyService.validateApiKey(apiKey)
                .orElseThrow(() -> new DeviceIntegrationException("Invalid or expired API key"));

        // 2. Ověření, že klíč patří k danému přístroji
        if (!validatedKey.getDeviceCode().equals(request.getDeviceCode())) {
            throw new DeviceIntegrationException("API key does not match device code");
        }

        // 3. Ověření existence přístroje
        Device device = deviceRepository.findByCode(request.getDeviceCode())
                .orElseThrow(() -> new NotFoundException("Device not found: " + request.getDeviceCode()));

        if (!device.getActive()) {
            throw new DeviceIntegrationException("Device is not active: " + request.getDeviceCode());
        }

        // 4. Načtení šablony
        MeasurementTemplate template = null;
        if (request.getTemplateId() != null) {
            template = templateRepository.findById(request.getTemplateId())
                    .orElseThrow(() -> new NotFoundException("Template not found: " + request.getTemplateId()));
        }

        // 5. Transformace a uložení měření
        Measurement measurement = transformToMeasurement(request, device, template);
        Measurement saved = measurementService.save(request.getProjectId(), measurement);

        log.info("Successfully ingested measurement {} from device {}", saved.getId(), request.getDeviceCode());

        return ObjectResponse.of(saved, MeasurementResponse::new);
    }

    // ============ ASYNC PROCESSING ============

    /**
     * In-memory storage pro sledování stavu asynchronních úloh.
     * V produkci by mělo být nahrazeno Redis/DB.
     */
    private static final Map<String, AsyncJobStatus> asyncJobs = new ConcurrentHashMap<>();

    /**
     * Asynchronní příjem měření z přístroje.
     * 
     * <p>
     * Tento endpoint okamžitě vrátí ID úlohy a zpracování probíhá na pozadí.
     * Vhodné pro high-throughput scénáře (real-time příjem dat každou sekundu).
     * </p>
     * 
     * <p>
     * Pro sledování stavu úlohy použijte endpoint GET /ingest-async/{jobId}/status.
     * </p>
     *
     * @param apiKey  API klíč přístroje
     * @param request Data měření
     * @return ID úlohy pro sledování stavu
     */
    @PostMapping("/ingest-async")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Map<String, Object> ingestMeasurementAsync(
            @RequestHeader("X-Device-Api-Key") String apiKey,
            @Valid @RequestBody DeviceIngestRequest request) {

        log.info("Received ASYNC device integration request for device: {}", request.getDeviceCode());

        // Rychlá validace API klíče (synchronně)
        DeviceApiKey validatedKey = apiKeyService.validateApiKey(apiKey)
                .orElseThrow(() -> new DeviceIntegrationException("Invalid or expired API key"));

        if (!validatedKey.getDeviceCode().equals(request.getDeviceCode())) {
            throw new DeviceIntegrationException("API key does not match device code");
        }

        // Generování job ID
        String jobId = UUID.randomUUID().toString();

        // Inicializace stavu úlohy
        asyncJobs.put(jobId, new AsyncJobStatus("PENDING", null, null));

        // Spuštění asynchronního zpracování
        processIngestAsync(jobId, request);

        return Map.of(
                "jobId", jobId,
                "status", "PENDING",
                "message", "Measurement queued for processing",
                "statusUrl", "/api/v1/device-integration/ingest-async/" + jobId + "/status");
    }

    /**
     * Dotaz na stav asynchronní úlohy.
     */
    @GetMapping("/ingest-async/{jobId}/status")
    @ResponseStatus(HttpStatus.OK)
    public Map<String, Object> getAsyncJobStatus(@PathVariable String jobId) {
        AsyncJobStatus status = asyncJobs.get(jobId);

        if (status == null) {
            return Map.of(
                    "jobId", jobId,
                    "status", "NOT_FOUND",
                    "message", "Job not found or expired");
        }

        Map<String, Object> response = new java.util.HashMap<>();
        response.put("jobId", jobId);
        response.put("status", status.status());
        if (status.measurementId() != null) {
            response.put("measurementId", status.measurementId());
        }
        if (status.error() != null) {
            response.put("error", status.error());
        }

        return response;
    }

    /**
     * Asynchronní zpracování měření.
     * Běží ve vlastním thread poolu 'deviceIntegrationExecutor'.
     */
    @Async("deviceIntegrationExecutor")
    protected void processIngestAsync(String jobId, DeviceIngestRequest request) {
        try {
            log.debug("Processing async job {} for device {}", jobId, request.getDeviceCode());

            // Načtení přístroje
            Device device = deviceRepository.findByCode(request.getDeviceCode())
                    .orElseThrow(() -> new NotFoundException("Device not found: " + request.getDeviceCode()));

            if (!device.getActive()) {
                throw new DeviceIntegrationException("Device is not active");
            }

            // Načtení šablony
            MeasurementTemplate template = null;
            if (request.getTemplateId() != null) {
                template = templateRepository.findById(request.getTemplateId()).orElse(null);
            }

            // Transformace a uložení
            Measurement measurement = transformToMeasurement(request, device, template);
            Measurement saved = measurementService.save(request.getProjectId(), measurement);

            // Aktualizace stavu
            asyncJobs.put(jobId, new AsyncJobStatus("COMPLETED", saved.getId(), null));

            log.info("Async job {} completed, measurement ID: {}", jobId, saved.getId());

        } catch (Exception e) {
            log.error("Async job {} failed: {}", jobId, e.getMessage());
            asyncJobs.put(jobId, new AsyncJobStatus("FAILED", null, e.getMessage()));
        }
    }

    /**
     * Záznam o stavu asynchronní úlohy.
     */
    public record AsyncJobStatus(String status, Long measurementId, String error) {
    }

    /**
     * Batch import více měření z přístroje.
     * 
     * <p>
     * Vhodné pro přístroje, které generují více měření najednou
     * (např. automatický sampler, destičkový reader).
     * </p>
     */
    @PostMapping("/ingest-batch")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public ObjectResponse<BatchIngestResponse> ingestBatch(
            @RequestHeader("X-Device-Api-Key") String apiKey,
            @Valid @RequestBody BatchIngestRequest request) {

        log.info("Received batch ingest request with {} measurements", request.getMeasurements().size());

        DeviceApiKey validatedKey = apiKeyService.validateApiKey(apiKey)
                .orElseThrow(() -> new DeviceIntegrationException("Invalid or expired API key"));

        int successCount = 0;
        int failCount = 0;
        List<String> errors = new ArrayList<>();

        for (DeviceIngestRequest measurementReq : request.getMeasurements()) {
            try {
                // Validace a uložení
                if (!validatedKey.getDeviceCode().equals(measurementReq.getDeviceCode())) {
                    throw new DeviceIntegrationException(
                            "API key mismatch for device: " + measurementReq.getDeviceCode());
                }
                Device device = deviceRepository.findByCode(measurementReq.getDeviceCode())
                        .orElseThrow(() -> new NotFoundException("Device not found"));
                MeasurementTemplate template = measurementReq.getTemplateId() != null
                        ? templateRepository.findById(measurementReq.getTemplateId()).orElse(null)
                        : null;
                Measurement m = transformToMeasurement(measurementReq, device, template);
                measurementService.save(measurementReq.getProjectId(), m);
                successCount++;
            } catch (Exception e) {
                failCount++;
                errors.add(e.getMessage());
                log.warn("Failed to ingest measurement: {}", e.getMessage());
            }
        }

        return new ObjectResponse<>(new BatchIngestResponse(successCount, failCount, errors), 1);
    }

    /**
     * Health check endpoint pro přístroje.
     * 
     * <p>
     * Přístroj může použít tento endpoint k ověření dostupnosti
     * integračního rozhraní a validity svého API klíče.
     * </p>
     */
    @GetMapping("/health")
    @ResponseStatus(HttpStatus.OK)
    public Map<String, Object> healthCheck(
            @RequestHeader(value = "X-Device-Api-Key", required = false) String apiKey) {

        boolean apiKeyValid = apiKey != null && apiKeyService.validateApiKey(apiKey).isPresent();

        return Map.of(
                "status", "UP",
                "timestamp", Instant.now().toEpochMilli(),
                "apiKeyValid", apiKeyValid,
                "version", "1.0.0");
    }

    /**
     * Získání dostupných šablon pro přístroj.
     * 
     * <p>
     * Přístroj může dotazem získat seznam šablon dostupných pro jeho
     * typ, včetně struktury polí. To umožňuje dynamickou konfiguraci
     * mapování dat na straně přístroje.
     * </p>
     */
    @GetMapping("/templates/{deviceCode}")
    @ResponseStatus(HttpStatus.OK)
    @Transactional(readOnly = true)
    public ObjectResponse<List<TemplateInfoResponse>> getTemplatesForDevice(
            @RequestHeader("X-Device-Api-Key") String apiKey,
            @PathVariable String deviceCode) {

        apiKeyService.validateApiKey(apiKey)
                .orElseThrow(() -> new DeviceIntegrationException("Invalid API key"));

        Device device = deviceRepository.findByCode(deviceCode)
                .orElseThrow(() -> new NotFoundException("Device not found"));

        // Fetch templates from device's associated project
        List<TemplateInfoResponse> response = List.of();
        if (device.getProject() != null) {
            List<MeasurementTemplate> templates = templateRepository
                    .findByProject_IdOrderByNameAsc(device.getProject().getId());
            response = templates.stream()
                    .map(t -> new TemplateInfoResponse(
                            t.getId(),
                            t.getName(),
                            t.getFields().stream()
                                    .map(f -> new TemplateFieldInfo(f.getName(), f.getType(), f.getRequired()))
                                    .toList()))
                    .toList();
        }

        return new ObjectResponse<>(response, response.size());
    }

    // ============ HELPER METHODS ============

    private Measurement transformToMeasurement(
            DeviceIngestRequest request,
            Device device,
            MeasurementTemplate template) {

        Measurement m = new Measurement();
        m.setUnit(device.getCode());
        m.setType(request.getMeasurementType() != null ? request.getMeasurementType() : "DEVICE_API");
        m.setTimestamp(request.getTimestamp() != null
                ? Instant.ofEpochMilli(request.getTimestamp())
                : Instant.now());
        m.setNote(request.getNote());
        m.setMeasuredByUsername(request.getMeasuredBy() != null ? request.getMeasuredBy() : "DEVICE_API");
        // Status field removed - measurements don't have status

        if (template != null) {
            m.setTemplate(template);
        }

        // Transform values
        if (request.getValues() != null && !request.getValues().isEmpty()) {
            List<MeasurementValue> values = new ArrayList<>();
            int orderIndex = 0;
            for (DeviceIngestRequest.IngestValue v : request.getValues()) {
                MeasurementValue mv = new MeasurementValue();
                mv.setName(v.getName());
                mv.setOrderIndex(orderIndex++);
                mv.setRecordIndex(v.getRecordIndex() != null ? v.getRecordIndex() : 1);
                mv.setBlockIndex(v.getBlockIndex() != null ? v.getBlockIndex() : 1);
                mv.setType(v.getType() != null ? v.getType() : "float");
                mv.setNumberValue(v.getNumberValue());
                mv.setTextValue(v.getTextValue());
                mv.setBoolValue(v.getBoolValue());
                mv.setDateValue(v.getDateValue());
                mv.setMeasurement(m);
                values.add(mv);
            }
            m.setValues(values);

            // Set primary value to first numeric
            values.stream()
                    .map(MeasurementValue::getNumberValue)
                    .filter(v -> v != null && !v.isNaN())
                    .findFirst()
                    .ifPresent(m::setValue);
        }

        // Transform series data (e.g., distribution curves)
        if (request.getSeries() != null && !request.getSeries().isEmpty()) {
            List<MeasurementSeries> seriesList = new ArrayList<>();
            for (DeviceIngestRequest.IngestSeries s : request.getSeries()) {
                MeasurementSeries ms = new MeasurementSeries();
                ms.setSeriesType(s.getSeriesType());
                ms.setSeriesName(s.getSeriesName());
                ms.setXUnit(s.getXUnit());
                ms.setYUnit(s.getYUnit());
                try {
                    ms.setXValuesJson(objectMapper.writeValueAsString(s.getXValues()));
                    ms.setYValuesJson(objectMapper.writeValueAsString(s.getYValues()));
                } catch (Exception e) {
                    ms.setXValuesJson("[]");
                    ms.setYValuesJson("[]");
                }
                ms.setMeasurement(m);
                seriesList.add(ms);
            }
            m.setSeries(seriesList);
        }

        return m;
    }

    // ============ RESPONSE DTOs ============

    public record BatchIngestResponse(int successCount, int failCount, List<String> errors) {
    }

    public record TemplateInfoResponse(Long id, String name, List<TemplateFieldInfo> fields) {
    }

    public record TemplateFieldInfo(String name, String type, Boolean required) {
    }
}
