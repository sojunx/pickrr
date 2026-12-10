package store.pickrr.shared.error;

/** Không tìm thấy tài nguyên. Trả về HTTP 404. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) { super(message); }
}
