package store.pickrr.identity.internal.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import store.pickrr.identity.internal.entity.Role;
import store.pickrr.identity.internal.repository.RoleRepository;

@Service
@RequiredArgsConstructor
public class RoleService {
    private final RoleRepository repo;

    @Transactional(readOnly = true)
    public Role findByName(String name) {
        return repo.findByName(name).orElseThrow(() -> new IllegalStateException("Role " + name + " is missing; check migration"));
    }
}
