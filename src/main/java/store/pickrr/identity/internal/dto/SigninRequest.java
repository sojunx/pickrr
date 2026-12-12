package store.pickrr.identity.internal.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import java.util.Locale;

public record SigninRequest(@NotBlank @Email String email, @NotBlank String password) {
    // Normalize before validation so " A@x.com " and "a@x.com" are the same account
    public SigninRequest {email = email == null ? null : email.trim().toLowerCase(Locale.ROOT);}
}
