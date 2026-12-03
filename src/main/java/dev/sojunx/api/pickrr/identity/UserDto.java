package dev.sojunx.api.pickrr.identity;

import java.time.Instant;
import java.util.List;

public record UserDto(Long id, String email, List<String> roles, Instant createdAt) {
}
