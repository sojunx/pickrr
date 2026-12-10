/**
 * Hạ tầng dùng chung cho mọi module: xử lý lỗi, security, OpenAPI.
 * <p>
 * Module OPEN: các module khác được dùng mọi package con. Chỉ đặt ở đây code kỹ thuật, không đặt nghiệp vụ.
 */
@ApplicationModule(type = ApplicationModule.Type.OPEN)
package store.pickrr.shared;

import org.springframework.modulith.ApplicationModule;
