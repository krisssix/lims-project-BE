package cz.mendelu.cenagrivet.utils.exceptions;

public class DuplicateCodeException extends RuntimeException {
    public DuplicateCodeException(String code) {
        super("Device code already exists: " + code);
    }
}