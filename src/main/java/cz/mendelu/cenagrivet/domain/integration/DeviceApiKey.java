package cz.mendelu.cenagrivet.domain.integration;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Entita reprezentující API klíč pro autentizaci přístrojů.
 * 
 * <p>
 * Každý přístroj s API má přidělen unikátní klíč, který se
 * používá k autentizaci při zasílání měření. Klíč je vázán
 * na konkrétní přístroj a projekt.
 * </p>
 * 
 * <h3>Bezpečnostní doporučení:</h3>
 * <ul>
 * <li>Klíče jsou ukládány jako SHA-256 hash</li>
 * <li>Platnost klíče je časově omezena</li>
 * <li>Klíč lze kdykoliv revokovat</li>
 * <li>Každé použití klíče se loguje</li>
 * </ul>
 */
@Entity
@Data
@NoArgsConstructor
@Table(name = "device_api_key")
public class DeviceApiKey {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Hash API klíče (SHA-256).
     * Původní klíč se nikdy neukládá.
     */
    @NotBlank
    @Column(name = "key_hash", nullable = false, unique = true, length = 64)
    private String keyHash;

    /**
     * Prefix klíče pro identifikaci (prvních 8 znaků).
     * Usnadňuje rozpoznání klíče bez odhalení celého hashe.
     */
    @Column(name = "key_prefix", length = 8)
    private String keyPrefix;

    /**
     * Kód přístroje, ke kterému klíč patří.
     */
    @NotBlank
    @Column(name = "device_code", nullable = false, length = 64)
    private String deviceCode;

    /**
     * ID projektu, pro který je klíč platný.
     * Pokud není uvedeno, klíč může být použit pro zasílání dat do libovolného
     * projektu
     * (projekt se specifikuje v DeviceIngestRequest).
     */
    @Column(name = "project_id")
    private Long projectId;

    /**
     * Popis/název klíče pro administraci.
     */
    @Column(name = "description", length = 255)
    private String description;

    /**
     * Datum vytvoření klíče.
     */
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    /**
     * Datum expirace klíče (null = neexpiruje).
     */
    @Column(name = "expires_at")
    private Instant expiresAt;

    /**
     * Datum poslední aktivity (použití klíče).
     */
    @Column(name = "last_used_at")
    private Instant lastUsedAt;

    /**
     * Zda je klíč aktivní (false = revokován).
     */
    @Column(name = "active", nullable = false)
    private Boolean active = Boolean.TRUE;

    /**
     * Uživatel, který klíč vytvořil.
     */
    @Column(name = "created_by", length = 255)
    private String createdBy;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }

    /**
     * Zkontroluje, zda klíč není expirován.
     */
    public boolean isExpired() {
        if (expiresAt == null)
            return false;
        return Instant.now().isAfter(expiresAt);
    }

    /**
     * Zkontroluje, zda je klíč platný (aktivní a neexpirovaný).
     */
    public boolean isValid() {
        return Boolean.TRUE.equals(active) && !isExpired();
    }
}
