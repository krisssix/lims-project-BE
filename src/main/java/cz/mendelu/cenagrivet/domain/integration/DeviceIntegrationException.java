package cz.mendelu.cenagrivet.domain.integration;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Výjimka pro chyby při integraci s přístroji.
 */
@ResponseStatus(HttpStatus.BAD_REQUEST)
public class DeviceIntegrationException extends RuntimeException {

    public DeviceIntegrationException(String message) {
        super(message);
    }

    public DeviceIntegrationException(String message, Throwable cause) {
        super(message, cause);
    }
}
