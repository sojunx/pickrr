package store.pickrr.identity.internal.service;

import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import store.pickrr.identity.UserRegistered;
import store.pickrr.identity.internal.dto.CreateUserRequest;
import store.pickrr.identity.internal.dto.SigninRequest;
import store.pickrr.identity.internal.dto.TokenResponse;
import store.pickrr.identity.internal.dto.UserDto;
import store.pickrr.identity.internal.entity.Role;
import store.pickrr.identity.internal.entity.User;
import store.pickrr.shared.error.BadRequestException;
import store.pickrr.shared.error.ConflictException;

import java.util.Objects;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserService userService;
    private final RoleService roleService;
    private final TokenService tokenService;
    private final PasswordEncoder encoder;
    private final ApplicationEventPublisher publisher;

    @Transactional(readOnly = true)
    public TokenResponse signin(SigninRequest body) {
        User user = userService.findUserByEmail(body.email())
                .filter(u -> encoder.matches(body.password(), u.getPasswordHashed()))
                .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));

        return tokenService.issue(UserDto.from(user));
    }

    @Transactional
    public void signup(CreateUserRequest body) {
        if (!Objects.equals(body.password(), body.confirmPassword()))
            throw new BadRequestException("USER_PASSWORD_MISMATCH", "Passwords do not match");

        if (userService.existsByEmail(body.email()))
            throw new ConflictException("USER_EMAIL_TAKEN", "Email already registered");

        Role role = roleService.findByName("USER");
        String hashed = encoder.encode(body.password());
        var saved = userService.insert(User.register(body.email(), hashed, body.firstName(), body.lastName(), role));

        publisher.publishEvent(new UserRegistered(saved.id(), saved.email()));
    }
}
