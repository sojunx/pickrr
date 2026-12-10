package store.pickrr;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/** Test cả app với Postgres thật (Testcontainers): Flyway chạy được, security và Swagger hoạt động. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class PickrrApplicationTests {

    @Autowired
    MockMvcTester mvc;

    @Test
    void healthIsPublic() {
        assertThat(mvc.get().uri("/actuator/health")).hasStatusOk();
    }

    @Test
    void servesOpenApiDocs() {
        assertThat(mvc.get().uri("/v3/api-docs")).hasStatusOk().bodyText().contains("Pickrr API");
    }

    @Test
    void protectedEndpointsRequireToken() {
        assertThat(mvc.get().uri("/anything")).hasStatus(HttpStatus.UNAUTHORIZED);
    }
}
