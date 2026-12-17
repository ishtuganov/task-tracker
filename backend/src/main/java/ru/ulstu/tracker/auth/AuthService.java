package ru.ulstu.tracker.auth;

import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.ulstu.tracker.common.ConflictException;
import ru.ulstu.tracker.common.NotFoundException;

/** Регистрация пользователей и получение текущего пользователя. */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("Пользователь с таким email уже зарегистрирован");
        }
        String hash = passwordEncoder.encode(request.password());
        AppUser saved = userRepository.save(new AppUser(email, request.name().trim(), hash));
        return UserResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public UserResponse currentUser(String email) {
        AppUser user = userRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
        return UserResponse.from(user);
    }
}
