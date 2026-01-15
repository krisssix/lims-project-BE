package cz.mendelu.cenagrivet.domain.integration;

import cz.mendelu.cenagrivet.domain.measurement.Measurement;
import cz.mendelu.cenagrivet.domain.measurement.MeasurementService;
import cz.mendelu.cenagrivet.domain.measurement.template.MeasurementTemplateRepository;
import cz.mendelu.cenagrivet.domain.reservation.device.Device;
import cz.mendelu.cenagrivet.domain.reservation.device.DeviceRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integrační testy pro DeviceIntegrationController.
 * Testuje push model pro příjem dat z laboratorních přístrojů.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("DeviceIntegrationController")
class DeviceIntegrationControllerTest {

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @Mock
    private MeasurementService measurementService;
    @Mock
    private DeviceRepository deviceRepository;
    @Mock
    private MeasurementTemplateRepository templateRepository;
    @Mock
    private DeviceApiKeyService apiKeyService;

    private DeviceIntegrationController controller;

    private static final String VALID_API_KEY = "test-api-key-12345";
    private static final String DEVICE_CODE = "ZETASIZER_01";

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        controller = new DeviceIntegrationController(
                measurementService,
                deviceRepository,
                templateRepository,
                apiKeyService,
                objectMapper);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    private Device createActiveDevice() {
        Device d = new Device();
        d.setId(1L);
        d.setCode(DEVICE_CODE);
        d.setName("Zetasizer Nano ZS");
        d.setActive(true);
        return d;
    }

    private DeviceApiKey createValidApiKey() {
        DeviceApiKey key = new DeviceApiKey();
        key.setDeviceCode(DEVICE_CODE);
        key.setActive(true);
        key.setExpiresAt(Instant.now().plusSeconds(3600));
        return key;
    }

    private Measurement createSavedMeasurement() {
        Measurement m = new Measurement();
        m.setId(42L);
        m.setTimestamp(Instant.now());
        m.setValue(22.5);
        return m;
    }

    @Nested
    @DisplayName("POST /ingest - synchronní příjem")
    class IngestTests {

        @Test
        @DisplayName("úspěšně uloží měření s platným API klíčem")
        void successfulIngest() throws Exception {
            // Arrange
            when(apiKeyService.validateApiKey(VALID_API_KEY))
                    .thenReturn(Optional.of(createValidApiKey()));
            when(deviceRepository.findByCode(DEVICE_CODE))
                    .thenReturn(Optional.of(createActiveDevice()));
            when(measurementService.save(eq(1L), any(Measurement.class)))
                    .thenReturn(createSavedMeasurement());

            String requestBody = """
                    {
                        "deviceCode": "ZETASIZER_01",
                        "projectId": 1,
                        "timestamp": 1703318400000,
                        "values": [
                            {"name": "Teplota", "type": "float", "numberValue": 22.5},
                            {"name": "pH", "type": "float", "numberValue": 7.1}
                        ]
                    }
                    """;

            // Act & Assert
            mockMvc.perform(post("/api/v1/device-integration/ingest")
                    .header("X-Device-Api-Key", VALID_API_KEY)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(requestBody))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.content.id").value(42));

            verify(measurementService).save(eq(1L), any(Measurement.class));
        }

        @Test
        @DisplayName("odmítne neplatný API klíč")
        void rejectsInvalidApiKey() throws Exception {
            when(apiKeyService.validateApiKey("invalid-key"))
                    .thenReturn(Optional.empty());

            String requestBody = """
                    {
                        "deviceCode": "ZETASIZER_01",
                        "projectId": 1,
                        "values": []
                    }
                    """;

            mockMvc.perform(post("/api/v1/device-integration/ingest")
                    .header("X-Device-Api-Key", "invalid-key")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(requestBody))
                    .andExpect(status().is4xxClientError());

            verify(measurementService, never()).save(any(), any());
        }

        @Test
        @DisplayName("odmítne neaktivní přístroj")
        void rejectsInactiveDevice() throws Exception {
            Device inactiveDevice = createActiveDevice();
            inactiveDevice.setActive(false);

            when(apiKeyService.validateApiKey(VALID_API_KEY))
                    .thenReturn(Optional.of(createValidApiKey()));
            when(deviceRepository.findByCode(DEVICE_CODE))
                    .thenReturn(Optional.of(inactiveDevice));

            String requestBody = """
                    {
                        "deviceCode": "ZETASIZER_01",
                        "projectId": 1,
                        "values": []
                    }
                    """;

            mockMvc.perform(post("/api/v1/device-integration/ingest")
                    .header("X-Device-Api-Key", VALID_API_KEY)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(requestBody))
                    .andExpect(status().is4xxClientError());
        }
    }

    @Nested
    @DisplayName("POST /ingest-async - asynchronní příjem")
    class AsyncIngestTests {

        @Test
        @DisplayName("okamžitě vrátí job ID")
        void returnsJobIdImmediately() throws Exception {
            when(apiKeyService.validateApiKey(VALID_API_KEY))
                    .thenReturn(Optional.of(createValidApiKey()));

            String requestBody = """
                    {
                        "deviceCode": "ZETASIZER_01",
                        "projectId": 1,
                        "values": [
                            {"name": "Teplota", "type": "float", "numberValue": 22.5}
                        ]
                    }
                    """;

            mockMvc.perform(post("/api/v1/device-integration/ingest-async")
                    .header("X-Device-Api-Key", VALID_API_KEY)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(requestBody))
                    .andExpect(status().isAccepted())
                    .andExpect(jsonPath("$.jobId").exists())
                    .andExpect(jsonPath("$.status").value("PENDING"))
                    .andExpect(jsonPath("$.statusUrl").exists());
        }
    }

    @Nested
    @DisplayName("GET /health - health check")
    class HealthTests {

        @Test
        @DisplayName("vrátí UP status bez API klíče")
        void returnsUpWithoutApiKey() throws Exception {
            mockMvc.perform(get("/api/v1/device-integration/health"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("UP"))
                    .andExpect(jsonPath("$.apiKeyValid").value(false));
        }

        @Test
        @DisplayName("vrátí apiKeyValid=true pro platný klíč")
        void returnsApiKeyValidTrue() throws Exception {
            when(apiKeyService.validateApiKey(VALID_API_KEY))
                    .thenReturn(Optional.of(createValidApiKey()));

            mockMvc.perform(get("/api/v1/device-integration/health")
                    .header("X-Device-Api-Key", VALID_API_KEY))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("UP"))
                    .andExpect(jsonPath("$.apiKeyValid").value(true));
        }
    }

    @Nested
    @DisplayName("POST /ingest-batch - batch import")
    class BatchIngestTests {

        @Test
        @DisplayName("zpracuje více měření najednou")
        void processesBatchMeasurements() throws Exception {
            when(apiKeyService.validateApiKey(VALID_API_KEY))
                    .thenReturn(Optional.of(createValidApiKey()));
            when(deviceRepository.findByCode(DEVICE_CODE))
                    .thenReturn(Optional.of(createActiveDevice()));
            when(measurementService.save(eq(1L), any(Measurement.class)))
                    .thenReturn(createSavedMeasurement());

            String requestBody = """
                    {
                        "measurements": [
                            {
                                "deviceCode": "ZETASIZER_01",
                                "projectId": 1,
                                "values": [{"name": "Teplota", "numberValue": 22.0}]
                            },
                            {
                                "deviceCode": "ZETASIZER_01",
                                "projectId": 1,
                                "values": [{"name": "Teplota", "numberValue": 23.0}]
                            }
                        ]
                    }
                    """;

            mockMvc.perform(post("/api/v1/device-integration/ingest-batch")
                    .header("X-Device-Api-Key", VALID_API_KEY)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(requestBody))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.content.successCount").value(2))
                    .andExpect(jsonPath("$.content.failCount").value(0));

            verify(measurementService, times(2)).save(eq(1L), any(Measurement.class));
        }
    }
}
