package store.pickrr.shared.error;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.web.bind.annotation.*;

import store.pickrr.shared.security.SecurityConfig;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

@WebMvcTest(GlobalExceptionHandlerTests.ErrorTestController.class)
@Import({SecurityConfig.class, GlobalExceptionHandlerTests.ErrorTestController.class})
class GlobalExceptionHandlerTests {

    @Autowired
    MockMvcTester mvc;

    @Test
    void notFoundExceptionReturns404WithCode() {
        // Act
        var response = mvc.get().uri("/test/not-found").with(jwt());

        // Assert
        assertThat(response)
                .hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson()
                .extractingPath("$.code")
                .isEqualTo("THING_NOT_FOUND");
    }

    @Test
    void conflictExceptionReturns409WithCode() {
        // Act
        var response = mvc.get().uri("/test/conflict").with(jwt());

        // Assert
        assertThat(response)
                .hasStatus(HttpStatus.CONFLICT)
                .bodyJson()
                .extractingPath("$.code")
                .isEqualTo("THING_TAKEN");
    }

    @Test
    void illegalArgumentExceptionReturns400WithCode() {
        // Act
        var response = mvc.get().uri("/test/bad-request").with(jwt());

        // Assert
        assertThat(response)
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson()
                .extractingPath("$.code")
                .isEqualTo("BAD_REQUEST");
    }

    @Test
    void unexpectedExceptionReturns500WithCode() {
        // Act
        var response = mvc.get().uri("/test/boom").with(jwt());

        // Assert
        assertThat(response)
                .hasStatus(HttpStatus.INTERNAL_SERVER_ERROR)
                .bodyJson()
                .extractingPath("$.code")
                .isEqualTo("INTERNAL_ERROR");
    }

    @Test
    void invalidBodyReturns400WithCodeAndFieldErrors() {
        // Act
        var response = mvc
                .post()
                .uri("/test/validate")
                .with(jwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"\"}")
                .exchange();

        // Assert
        assertThat(response).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(response).bodyJson().extractingPath("$.code").isEqualTo("VALIDATION_FAILED");
        assertThat(response).bodyJson().extractingPath("$.errors.name").isNotNull();
    }

    @Test
    void missingTokenReturns401WithCode() {
        // Act
        var response = mvc.get().uri("/test/unauthorized");

        // Assert
        assertThat(response)
                .hasStatus(HttpStatus.UNAUTHORIZED)
                .bodyJson()
                .extractingPath("$.code")
                .isEqualTo("UNAUTHORIZED");
    }

    @Test
    void invalidTokenReturns401WithCode() {
        // Act
        var response = mvc.get().uri("/test/unauthorized").header(HttpHeaders.AUTHORIZATION, "Bearer invalid-jwt");

        // Assert
        assertThat(response)
                .hasStatus(HttpStatus.UNAUTHORIZED)
                .bodyJson()
                .extractingPath("$.code")
                .isEqualTo("UNAUTHORIZED");
    }

    @Test
    void missingRoleReturns403WithCode() {
        // Act
        var response = mvc.get().uri("/test/forbidden").with(jwt());

        // Assert
        assertThat(response).hasStatus(HttpStatus.FORBIDDEN).bodyJson().extractingPath("$.code").isEqualTo("FORBIDDEN");
    }

    @Test
    void doesNotExistReturns404WithCode() {
        // Act
        var response = mvc.get().uri("/test/does-not-exist").with(jwt());

        // Assert
        assertThat(response).hasStatus(HttpStatus.NOT_FOUND).bodyJson().extractingPath("$.code").isEqualTo("NOT_FOUND");
    }

    @Test
    void methodNotAllowedReturns405WithCode() {
        // Act
        var response = mvc.post().uri("/test/not-found").with(jwt());

        // Assert
        assertThat(response)
                .hasStatus(HttpStatus.METHOD_NOT_ALLOWED)
                .bodyJson()
                .extractingPath("$.code")
                .isEqualTo("METHOD_NOT_ALLOWED");
    }

    record NameRequest(@NotBlank String name) {}

    /**
     * Test-only controller: each endpoint throws one kind of error.
     */
    @RestController
    @RequestMapping("/test")
    static class ErrorTestController {
        @GetMapping("/not-found")
        void notFound() {throw new NotFoundException("THING_NOT_FOUND", "Thing not found");}

        @GetMapping("/conflict")
        void conflict() {throw new ConflictException("THING_TAKEN", "Thing taken");}

        @GetMapping("/bad-request")
        void badRequest() {throw new IllegalArgumentException("Bad request");}

        @GetMapping("/boom")
        void boom() {throw new RuntimeException("Boom");}

        @PostMapping("/validate")
        void validate(@Valid @RequestBody NameRequest body) {}

        @GetMapping("/unauthorized")
        void unauthorized() {}

        @GetMapping("/forbidden")
        @PreAuthorize("hasRole('ADMIN')")
        void forbidden() {}
    }
}
