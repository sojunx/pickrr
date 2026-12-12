package store.pickrr.shared.error;

public class BadRequestException extends BusinessException {
    public BadRequestException(String code, String message) {
        super(code, message);
    }
}
