package store.pickrr;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;

class ModularityTests {

    private final ApplicationModules modules = ApplicationModules.of(PickrrApplication.class);

    /** Fails the build if a module uses another module's internals, has a cycle, or breaks allowedDependencies. */
    @Test
    void verifiesModuleBoundaries() {
        modules.verify();
    }

    /** Writes module diagrams (PlantUML) and docs to build/spring-modulith-docs. */
    @Test
    void writesDocumentation() {
        new Documenter(modules).writeDocumentation();
    }
}
