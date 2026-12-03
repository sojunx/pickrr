package dev.sojunx.api.pickrr.identity;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository repo;

    // TODO: Block sort from password
    @Transactional(readOnly = true)
    PagedModel<UserDto> findAll(Pageable pageable) {
        return new PagedModel<>(repo.findAll(pageable).map(u -> new UserDto(
                u.getId(),
                u.getEmail(),
                u.getRoles().stream().map(Role::getName).toList(),
                u.getCreatedAt()
        )));
    }
}
