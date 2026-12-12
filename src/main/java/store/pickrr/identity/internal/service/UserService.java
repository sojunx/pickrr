package store.pickrr.identity.internal.service;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import store.pickrr.identity.internal.dto.UserDto;
import store.pickrr.identity.internal.entity.User;
import store.pickrr.identity.internal.repository.UserRepository;
import store.pickrr.shared.error.ConflictException;
import store.pickrr.shared.error.NotFoundException;

import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository repo;

    @Transactional(readOnly = true)
    public Optional<User> findUserByEmail(String email) {
        return repo.findByEmail(email);
    }

    @Transactional(readOnly = true)
    public UserDto findByEmail(String email) {
        User user = findUserByEmail(email).orElseThrow(() -> new NotFoundException("USER_NOT_FOUND", "User not found"));
        return UserDto.from(user);
    }

    @Transactional(readOnly = true)
    public UserDto findById(UUID id) {
        User user = repo.findById(id).orElseThrow(() -> new NotFoundException("USER_NOT_FOUND", "User not found"));
        return UserDto.from(user);
    }

    @Transactional(readOnly = true)
    public Page<UserDto> findAll(Pageable pageable) {
        Page<User> users = repo.findAll(pageable);
        return users.map(UserDto::from);
    }

    @Transactional(readOnly = true)
    public boolean existsByEmail(String email) {
        return repo.existsByEmail(email);
    }

    @Transactional
    public UserDto insert(User user) {
        try {
            User saved = repo.saveAndFlush(user);
            return UserDto.from(saved);
        } catch (DataIntegrityViolationException e) {
            if (isEmailTaken(e))
                throw new ConflictException("USER_EMAIL_TAKEN", "Email already registered");

            throw e;
        }
    }

    private static boolean isEmailTaken(DataIntegrityViolationException e) {
        String message = e.getMostSpecificCause().getMessage();
        return message != null && message.contains("users_email_uk");
    }
}
