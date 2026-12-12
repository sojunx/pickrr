package store.pickrr.identity.internal.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("application.admin")
public record AdminProperties(String email, String password) {}
