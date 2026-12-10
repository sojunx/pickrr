package store.pickrr;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;

class ModularityTests {

    private final ApplicationModules modules = ApplicationModules.of(PickrrApplication.class);

    /** Build fail nếu module dùng phần internal của module khác, có vòng phụ thuộc, hoặc vi phạm allowedDependencies. */
    @Test
    void verifiesModuleBoundaries() {
        modules.verify();
    }

    /** Sinh sơ đồ module (PlantUML) và tài liệu vào build/spring-modulith-docs. */
    @Test
    void writesDocumentation() {
        new Documenter(modules).writeDocumentation();
    }
}
