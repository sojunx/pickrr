package store.pickrr.identity.internal.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import store.pickrr.identity.internal.dto.CreateUserRequest;
import store.pickrr.identity.internal.dto.SigninRequest;
import store.pickrr.identity.internal.dto.TokenResponse;
import store.pickrr.identity.internal.service.AuthService;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService service;

    @SecurityRequirements
    @PostMapping("/signin")
    TokenResponse signin(@Valid @RequestBody SigninRequest body) {
        return service.signin(body);
    }

    @SecurityRequirements
    @PostMapping("/signup")
    ResponseEntity<Void> signup(@Valid @RequestBody CreateUserRequest body) {
        service.signup(body);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }
}
