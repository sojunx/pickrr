package store.pickrr.shared.security;

import java.time.Duration;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * JWT settings (prefix {@code pickrr.jwt}).
 *
 * @param secret HS256 signing key, at least 32 characters (env JWT_SECRET)
 * @param ttl    access token lifetime
 */
@Validated
@ConfigurationProperties("pickrr.jwt")
public record JwtProperties(@NotNull @Size(min = 32) String secret, @NotNull Duration ttl) {}
