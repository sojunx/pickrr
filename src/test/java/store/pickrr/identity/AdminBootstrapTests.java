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
import store.pickrr.TestcontainersConfiguration;
import store.pickrr.identity.internal.config.AdminBootstrap;
import store.pickrr.identity.internal.repository.UserRepository;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The admin is created on startup from the properties below (email deliberately not normalized).
 */
@SpringBootTest(properties = {"application.admin.email= Admin@pickrr.store", "application.admin.password=secretpassword"})
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AdminBootstrapTests {
    @Autowired
    MockMvcTester mvc;

    @Autowired
    AdminBootstrap bootstrap;

    @Autowired
    UserRepository repo;

    @Test
    void adminCanListUsers() throws Exception {
        var signin = mvc.post().uri("/api/v1/auth/signin")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"admin@pickrr.store\",\"password\":\"secretpassword\"}")
                .exchange();
        assertThat(signin).hasStatusOk();
        String token = JsonPath.read(signin.getResponse().getContentAsString(), "$.accessToken");

        assertThat(mvc.get().uri("/api/v1/users").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .hasStatus(HttpStatus.OK)
                .bodyJson()
                .extractingPath("$.content[0].roles")
                .asArray()
                .containsExactlyInAnyOrder("USER", "ADMIN");
    }

    @Test
    void runningAgainDoesNotCreateASecondAdmin() {
        bootstrap.run(null);
        bootstrap.run(null);

        assertThat(repo.findAll()).filteredOn(user -> user.getEmail().equals("admin@pickrr.store")).hasSize(1);
    }
}
