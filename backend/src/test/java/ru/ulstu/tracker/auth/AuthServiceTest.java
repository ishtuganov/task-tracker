package ru.ulstu.tracker.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import ru.ulstu.tracker.common.ConflictException;
import ru.ulstu.tracker.common.NotFoundException;

@ExtendWith(MockitoExtension.class)
@Disabled
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthService authService;

    @Test
    void register_newUser_savesUserWithHashedPasswordAndLowerCaseEmail() {
        when(userRepository.existsByEmail("ivan@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("HASH");
        when(userRepository.save(any(AppUser.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RegisterRequest request = new RegisterRequest(" Ivan@Example.com ", " Иван ", "password123");
        UserResponse response = authService.register(request);

        ArgumentCaptor<AppUser> captor = ArgumentCaptor.forClass(AppUser.class);
        verify(userRepository).save(captor.capture());
        AppUser saved = captor.getValue();
        assertEquals("ivan@example.com", saved.getEmail());
        assertEquals("Иван", saved.getName());
        assertEquals("HASH", saved.getPasswordHash());
        assertNotEquals("password123", saved.getPasswordHash());
        assertEquals("ivan@example.com", response.email());
    }

    @Test
    void register_existingEmail_throwsConflictAndDoesNotSave() {
        when(userRepository.existsByEmail("ivan@example.com")).thenReturn(true);

        assertThrows(ConflictException.class,
                () -> authService.register(new RegisterRequest("ivan@example.com", "Иван", "password123")));

        verify(userRepository, never()).save(any(AppUser.class));
    }

    @Test
    void currentUser_unknownEmail_throwsNotFound() {
        when(userRepository.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> authService.currentUser("nobody@example.com"));
    }
}
