package store.pickrr.identity.internal.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Locale;

public record CreateUserRequest(
        @NotBlank @Email String email,
        @NotBlank @Size(min = 8, max = 72) String password,
        @NotBlank @Size(min = 8, max = 72) String confirmPassword,
        @NotBlank String firstName,
        @NotBlank String lastName
) {
    // Normalize before validation so " A@x.com " and "a@x.com" are the same account
    public CreateUserRequest {email = email == null ? null : email.trim().toLowerCase(Locale.ROOT);}
}
