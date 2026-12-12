package store.pickrr.identity.internal.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import store.pickrr.identity.internal.entity.User;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);
}
