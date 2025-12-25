package cz.mendelu.cenagrivet.domain.integration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

/**
 * Služba pro správu API klíčů přístrojů.
 * 
 * <p>
 * Poskytuje metody pro vytvoření, validaci a revokaci API klíčů
 * používaných k autentizaci laboratorních přístrojů při zasílání
 * měření přes REST API.
 * </p>
 * 
 * <h3>Bezpečnostní model:</h3>
 * <ul>
 * <li>Klíče jsou generovány pomocí SecureRandom (32 bajtů)</li>
 * <li>Do databáze se ukládá pouze SHA-256 hash klíče</li>
 * <li>Původní klíč je zobrazen pouze jednou při vytvoření</li>
 * <li>Každá validace aktualizuje lastUsedAt pro audit</li>
 * </ul>
 */
@Service
public class DeviceApiKeyService {

    private static final Logger log = LoggerFactory.getLogger(DeviceApiKeyService.class);
    private static final int KEY_LENGTH_BYTES = 32;

    private final DeviceApiKeyRepository repository;

    public DeviceApiKeyService(DeviceApiKeyRepository repository) {
        this.repository = repository;
    }

    /**
     * Vytvoří nový API klíč pro přístroj.
     *
     * @param deviceCode  Kód přístroje
     * @param projectId   ID projektu
     * @param description Popis klíče
     * @param createdBy   Uživatel vytvářející klíč
     * @param expiresAt   Datum expirace (null = neexpiruje)
     * @return Výsledek obsahující vygenerovaný klíč (zobrazí se pouze jednou!)
     */
    @Transactional
    public ApiKeyCreationResult createApiKey(
            String deviceCode,
            Long projectId,
            String description,
            String createdBy,
            Instant expiresAt) {

        // Generování náhodného klíče
        byte[] keyBytes = new byte[KEY_LENGTH_BYTES];
        new SecureRandom().nextBytes(keyBytes);
        String rawKey = Base64.getUrlEncoder().withoutPadding().encodeToString(keyBytes);

        // Hash klíče pro uložení
        String keyHash = hashKey(rawKey);
        String keyPrefix = rawKey.substring(0, Math.min(8, rawKey.length()));

        DeviceApiKey apiKey = new DeviceApiKey();
        apiKey.setKeyHash(keyHash);
        apiKey.setKeyPrefix(keyPrefix);
        apiKey.setDeviceCode(deviceCode);
        apiKey.setProjectId(projectId);
        apiKey.setDescription(description);
        apiKey.setCreatedBy(createdBy);
        apiKey.setExpiresAt(expiresAt);
        apiKey.setActive(true);

        DeviceApiKey saved = repository.save(apiKey);

        log.info("Created API key {} for device {} in project {}",
                keyPrefix + "...", deviceCode, projectId);

        // Vrací původní klíč - zobrazí se uživateli POUZE JEDNOU
        return new ApiKeyCreationResult(saved.getId(), rawKey, keyPrefix);
    }

    /**
     * Validuje API klíč a vrátí informace o něm.
     * 
     * <p>
     * Pokud je klíč platný, aktualizuje lastUsedAt pro audit.
     * </p>
     *
     * @param rawKey Původní nezašifrovaný klíč
     * @return Informace o klíči, nebo Optional.empty() pokud je neplatný
     */
    @Transactional
    public Optional<DeviceApiKey> validateApiKey(String rawKey) {
        if (rawKey == null || rawKey.isBlank()) {
            return Optional.empty();
        }

        String keyHash = hashKey(rawKey);
        Optional<DeviceApiKey> apiKeyOpt = repository.findByKeyHash(keyHash);

        if (apiKeyOpt.isEmpty()) {
            log.warn("API key validation failed: key not found");
            return Optional.empty();
        }

        DeviceApiKey apiKey = apiKeyOpt.get();

        if (!apiKey.isValid()) {
            log.warn("API key validation failed: key {} is {} (device: {})",
                    apiKey.getKeyPrefix(),
                    !apiKey.getActive() ? "revoked" : "expired",
                    apiKey.getDeviceCode());
            return Optional.empty();
        }

        // Aktualizace last used pro audit
        apiKey.setLastUsedAt(Instant.now());
        repository.save(apiKey);

        log.debug("API key {} validated for device {}",
                apiKey.getKeyPrefix(), apiKey.getDeviceCode());

        return Optional.of(apiKey);
    }

    /**
     * Revokuje (deaktivuje) API klíč.
     *
     * @param keyId ID klíče k revokaci
     */
    @Transactional
    public void revokeApiKey(Long keyId) {
        DeviceApiKey apiKey = repository.findById(keyId)
                .orElseThrow(() -> new IllegalArgumentException("API key not found: " + keyId));

        apiKey.setActive(false);
        repository.save(apiKey);

        log.info("Revoked API key {} for device {}",
                apiKey.getKeyPrefix(), apiKey.getDeviceCode());
    }

    /**
     * Získá všechny API klíče pro daný přístroj.
     */
    @Transactional(readOnly = true)
    public java.util.List<DeviceApiKey> getKeysForDevice(String deviceCode) {
        return repository.findByDeviceCode(deviceCode);
    }

    /**
     * Získá všechny API klíče pro daný projekt.
     */
    @Transactional(readOnly = true)
    public java.util.List<DeviceApiKey> getKeysForProject(Long projectId) {
        return repository.findByProjectId(projectId);
    }

    // ============ HELPER METHODS ============

    private String hashKey(String key) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(key.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 not available", e);
        }
    }

    // ============ RESULT DTOs ============

    /**
     * Výsledek vytvoření API klíče.
     * Obsahuje původní klíč, který se zobrazí uživateli pouze jednou.
     */
    public record ApiKeyCreationResult(Long keyId, String rawKey, String keyPrefix) {
    }
}
