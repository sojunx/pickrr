package store.pickrr.shared.error;

/** Xung đột với trạng thái hiện tại (đã tồn tại, hết hàng...). Trả về HTTP 409. */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) { super(message); }
}
