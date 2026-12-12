package store.pickrr.identity.internal.dto;

import store.pickrr.identity.internal.entity.Role;
import store.pickrr.identity.internal.entity.User;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public record UserDto(
        UUID id,
        String email,
        String firstName,
        String lastName,
        Set<String> roles,
        Instant createdAt
) {
    public static UserDto from(User u) {
        return new UserDto(
                u.getId(),
                u.getEmail(),
                u.getFirstName(),
                u.getLastName(),
                u.getRoles().stream().map(Role::getName).collect(Collectors.toSet()),
                u.getCreatedAt()
        );
    }
}
