package store.pickrr.shared.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import store.pickrr.shared.security.SecurityConfig;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

@WebMvcTest(PageResponseTests.PageableController.class)
@Import({SecurityConfig.class, PageResponseTests.PageableController.class})
class PageResponseTests {
    @Autowired
    MockMvcTester mvc;

    @Test
    void mapsSpringDataPage() {
        // Arrange: page 0 | 2 items per page | 5 items in total
        Page<String> page = new PageImpl<>(List.of("a", "b"), PageRequest.of(0, 2), 5);

        // Act
        PageResponse<String> response = PageResponse.from(page);

        // Assert
        assertThat(response.content()).containsExactly("a", "b");
        assertThat(response.page()).isEqualTo(0);
        assertThat(response.size()).isEqualTo(2);
        assertThat(response.totalElements()).isEqualTo(5);
        assertThat(response.totalPages()).isEqualTo(3);
    }

    @Test
    void mapsEmptyPage() {
        // Arrange: page 0 | 20 items per page | 0 items in total
        Page<String> page = new PageImpl<>(List.of(), PageRequest.of(0, 20), 0);

        // Act
        PageResponse<String> response = PageResponse.from(page);

        // Assert
        assertThat(response.content()).isEmpty();
        assertThat(response.page()).isEqualTo(0);
        assertThat(response.size()).isEqualTo(20);
        assertThat(response.totalElements()).isEqualTo(0);
        assertThat(response.totalPages()).isEqualTo(0);
    }

    @Test
    void validMaxPageSize() {
        // Act
        var response = mvc.get().uri("/pageable?size=1000").with(jwt());

        // Assert
        assertThat(response).bodyText().isEqualTo("100");
    }

    @RestController
    @RequestMapping("/pageable")
    static class PageableController {
        @GetMapping
        int pageable(Pageable pageable) {
            return pageable.getPageSize();
        }
    }
}
