package store.pickrr.identity;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import store.pickrr.identity.internal.controller.AuthController;
import store.pickrr.identity.internal.dto.TokenResponse;
import store.pickrr.identity.internal.service.AuthService;
import store.pickrr.shared.error.ConflictException;
import store.pickrr.shared.security.SecurityConfig;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;

@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
public class AuthControllerTests {
    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    AuthService service;

    @Test
    void signinReturnsToken() {
        // Arrange
        given(service.signin(any())).willReturn(new TokenResponse("abc.def.ghi", "Bearer", 3600));

        // Act
        var response = mvc.post().uri("/api/v1/auth/signin")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"a@pickrr.store\",\"password\":\"secretpassword\"}");

        // Assert
        assertThat(response).hasStatusOk().bodyJson().extractingPath("$.accessToken").isEqualTo("abc.def.ghi");
    }

    @Test
    void invalidEmailReturns401WithCode() {
        // Act
        var response = mvc.post().uri("/api/v1/auth/signin")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"pickrr\",\"password\":\"secretpassword\"}");

        // Assert
        assertThat(response).hasStatus(HttpStatus.BAD_REQUEST).bodyJson().extractingPath("$.code").isEqualTo("VALIDATION_FAILED");
    }

    @Test
    void badCredentialsReturns401WithCode() {
        // Arrange
        given(service.signin(any())).willThrow(new BadCredentialsException("invalid credentials"));

        // Act
        var response = mvc.post().uri("/api/v1/auth/signin")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"a@pickrr.store\",\"password\":\"secret\"}");

        // Assert
        assertThat(response).hasStatus(HttpStatus.UNAUTHORIZED).bodyJson().extractingPath("$.code").isEqualTo("UNAUTHORIZED");
    }

    @Test
    void signupReturns201() {
        // Act
        var response = mvc.post().uri("/api/v1/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"a@pickrr.store\",\"password\":\"secretpassword\",\"confirmPassword\":\"secretpassword\",\"firstName\":\"Nguyen Van\",\"lastName\":\"A\"}");

        // Assert
        assertThat(response).hasStatus(HttpStatus.CREATED);
    }

    @Test
    void emailAlreadyTakenReturns409WithCode() {
        // Arrage
        willThrow(new ConflictException("USER_EMAIL_TAKEN", "email already exists")).given(service).signup(any());

        // Act
        var response = mvc.post().uri("/api/v1/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"a@pickrr.store\",\"password\":\"secretpassword\",\"confirmPassword\":\"secretpassword\",\"firstName\":\"Nguyen Van\",\"lastName\":\"A\"}");

        // Assert
        assertThat(response).hasStatus(HttpStatus.CONFLICT).bodyJson().extractingPath("$.code").isEqualTo("USER_EMAIL_TAKEN");
    }
}
