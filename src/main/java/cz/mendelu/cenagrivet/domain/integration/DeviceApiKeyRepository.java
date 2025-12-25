package cz.mendelu.cenagrivet.domain.integration;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository pro správu API klíčů přístrojů.
 */
@Repository
public interface DeviceApiKeyRepository extends JpaRepository<DeviceApiKey, Long> {

    /**
     * Najde API klíč podle jeho hashe.
     */
    Optional<DeviceApiKey> findByKeyHash(String keyHash);

    /**
     * Najde všechny klíče pro daný přístroj.
     */
    List<DeviceApiKey> findByDeviceCode(String deviceCode);

    /**
     * Najde všechny klíče pro daný projekt.
     */
    List<DeviceApiKey> findByProjectId(Long projectId);

    /**
     * Najde aktivní klíče pro přístroj.
     */
    List<DeviceApiKey> findByDeviceCodeAndActiveTrue(String deviceCode);
}
