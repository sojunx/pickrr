/**
 * Shared infrastructure for all modules: error handling, security, OpenAPI.
 * <p>
 * OPEN module: other modules may use all of its sub-packages. Technical code only, no business logic.
 */
@ApplicationModule(type = ApplicationModule.Type.OPEN)
package store.pickrr.shared;

import org.springframework.modulith.ApplicationModule;
