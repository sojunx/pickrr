package store.pickrr.identity.internal.config;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import store.pickrr.identity.internal.service.RoleService;
import store.pickrr.identity.internal.service.UserService;

/** Configuration edge cases; no Spring context, no database. */
class AdminBootstrapUnitTests {
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final UserService userService = mock(UserService.class);
    private final RoleService roleService = mock(RoleService.class);

    @Test
    void doesNothingWhenNotConfigured() {
        var bootstrap = new AdminBootstrap(new AdminProperties("", null), encoder, userService, roleService);

        bootstrap.run(null);

        verifyNoInteractions(encoder, userService, roleService);
    }

    @Test
    void refusesShortPassword() {
        var bootstrap = new AdminBootstrap(new AdminProperties("admin@pickrr.store", "short"), encoder, userService, roleService);

        assertThatThrownBy(() -> bootstrap.run(null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("at least 8");
        verifyNoInteractions(userService);
    }
}
