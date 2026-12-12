package store.pickrr.identity;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.transaction.annotation.Transactional;
import store.pickrr.TestcontainersConfiguration;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
public class AuthFlowTests {
    @Autowired
    MockMvcTester mvc;

    @Test
    void signupThenSigninThenCallProtectedEndpoint() throws Exception {
        String SIGN_UP_CONTENT = "{\"email\":\"a@pickrr.store\",\"password\":\"secretpassword\",\"confirmPassword\":\"secretpassword\",\"firstName\":\"Nguyen Van\",\"lastName\":\"A\"}";
        mvc.post().uri("/api/v1/auth/signup").contentType(MediaType.APPLICATION_JSON).content(SIGN_UP_CONTENT).exchange();

        String SIGN_IN_CONTENT = "{\"email\":\"a@pickrr.store\",\"password\":\"secretpassword\"}";
        var result = mvc.post().uri("/api/v1/auth/signin")
                .contentType(MediaType.APPLICATION_JSON)
                .content(SIGN_IN_CONTENT)
                .exchange();

        String token = JsonPath.read(result.getResponse().getContentAsString(), "$.accessToken");

        var response = mvc.get().uri("/api/v1/users");

        // Return 401 with code
        assertThat(response).hasStatus(HttpStatus.UNAUTHORIZED).bodyJson().extractingPath("$.code").isEqualTo("UNAUTHORIZED");

        // Return 403 with code
        assertThat(response.header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .hasStatus(HttpStatus.FORBIDDEN)
                .bodyJson()
                .extractingPath("$.code")
                .isEqualTo("FORBIDDEN");
    }

    @Test
    void signupThenSignupReturns409WithCode() {
        String SIGN_UP_CONTENT = "{\"email\":\"A@pickrr.store\",\"password\":\"secretpassword\",\"confirmPassword\":\"secretpassword\",\"firstName\":\"Nguyen Van\",\"lastName\":\"A\"}";
        mvc.post().uri("/api/v1/auth/signup").contentType(MediaType.APPLICATION_JSON).content(SIGN_UP_CONTENT).exchange();

        String SIGN_UP_CONTENT2 = "{\"email\":\"a@pickrr.store\",\"password\":\"secretpassword\",\"confirmPassword\":\"secretpassword\",\"firstName\":\"Nguyen Van\",\"lastName\":\"A\"}";
        var response = mvc.post().uri("/api/v1/auth/signup").contentType(MediaType.APPLICATION_JSON).content(SIGN_UP_CONTENT2);

        assertThat(response).hasStatus(HttpStatus.CONFLICT).bodyJson().extractingPath("$.code").isEqualTo("USER_EMAIL_TAKEN");
    }

    @Test
    void signupThenSigninReturns401WithDetailAndCode() {
        String SIGN_UP_CONTENT = "{\"email\":\"a@pickrr.store\",\"password\":\"secretpassword\",\"confirmPassword\":\"secretpassword\",\"firstName\":\"Nguyen Van\",\"lastName\":\"A\"}";
        mvc.post().uri("/api/v1/auth/signup").contentType(MediaType.APPLICATION_JSON).content(SIGN_UP_CONTENT).exchange();

        String SIGN_IN_CONTENT = "{\"email\":\"a@pickrr.store\",\"password\":\"secret\"}";
        var response = mvc.post().uri("/api/v1/auth/signin")
                .contentType(MediaType.APPLICATION_JSON)
                .content(SIGN_IN_CONTENT)
                .exchange();

        assertThat(response).hasStatus(HttpStatus.UNAUTHORIZED).bodyJson().extractingPath("$.code").isEqualTo("UNAUTHORIZED");
        assertThat(response).bodyJson().extractingPath("$.detail").isEqualTo("Invalid credentials");
    }

    @Test
    void unknownEmailReturnsSame401AsWrongPassword() {
        String SIGN_IN_CONTENT = "{\"email\":\"nobody@pickrr.store\",\"password\":\"secretpassword\"}";
        var response = mvc.post().uri("/api/v1/auth/signin")
                .contentType(MediaType.APPLICATION_JSON)
                .content(SIGN_IN_CONTENT)
                .exchange();

        assertThat(response).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(response).bodyJson().extractingPath("$.detail").isEqualTo("Invalid credentials");
    }

    @Test
    void passwordMismatchReturns400WithCode() {
        var response = mvc.post().uri("/api/v1/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"a@pickrr.store\",\"password\":\"secretpassword\",\"confirmPassword\":\"otherpassword\",\"firstName\":\"Nguyen Van\",\"lastName\":\"A\"}");

        assertThat(response).hasStatus(HttpStatus.BAD_REQUEST).bodyJson().extractingPath("$.code").isEqualTo("USER_PASSWORD_MISMATCH");
    }
}
