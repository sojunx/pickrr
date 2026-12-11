package store.pickrr.shared.error;

/**
 * Conflicts with the current state (already exists, out of stock...). Returns HTTP 409.
 */
public class ConflictException extends BusinessException {

    public ConflictException(String code, String message) {super(code, message);}
}
