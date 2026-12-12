package store.pickrr.identity.internal.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import store.pickrr.identity.internal.dto.UserDto;
import store.pickrr.identity.internal.service.UserService;
import store.pickrr.shared.web.PageResponse;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {
    private final UserService service;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    PageResponse<UserDto> listUsers(Pageable pageable) {
        Page<UserDto> users = service.findAll(pageable);
        return PageResponse.from(users);
    }
}
