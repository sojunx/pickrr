package store.pickrr.shared.security;

import java.time.Duration;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Cấu hình JWT (prefix {@code pickrr.jwt}).
 *
 * @param secret khoá ký HS256, ít nhất 32 ký tự (biến môi trường JWT_SECRET)
 * @param ttl thời gian sống của access token
 */
@Validated
@ConfigurationProperties("pickrr.jwt")
public record JwtProperties(@NotNull @Size(min = 32) String secret, @NotNull Duration ttl) {}
