package store.pickrr.shared.error;

/**
 * Resource not found. Returns HTTP 404.
 */
public class NotFoundException extends BusinessException {

    public NotFoundException(String code, String message) {super(code, message);}
}
