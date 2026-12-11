package store.pickrr.shared.error;

import lombok.Getter;

@Getter
public abstract class BusinessException extends RuntimeException {
    private final String code;

    public BusinessException(String code, String message) {
        super(message);
        this.code = code;
    }
}
