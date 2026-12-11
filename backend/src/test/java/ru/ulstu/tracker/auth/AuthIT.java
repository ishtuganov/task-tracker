package ru.ulstu.tracker.auth;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import ru.ulstu.tracker.AbstractApiIT;

/** Задачи 4 и 5: регистрация, вход, выход, защита страниц. */
@Disabled
class AuthIT extends AbstractApiIT {

    @Test
    void user_registersLogsInAndSeesOwnProfile() throws Exception {
        String email = uniqueEmail();
        register(email, PASSWORD);

        MockHttpSession session = login(email, PASSWORD);

        mockMvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.name").value("Тестовый пользователь"));
    }

    @Test
    void register_duplicateEmail_returns409() throws Exception {
        String email = uniqueEmail();
        register(email, PASSWORD);

        mockMvc.perform(post("/api/auth/register").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("email", email, "name", "Другой", "password", PASSWORD)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value(containsString("уже зарегистрирован")));
    }

    @Test
    void register_shortPassword_returns400() throws Exception {
        mockMvc.perform(post("/api/auth/register").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("email", uniqueEmail(), "name", "Иван", "password", "short")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void register_invalidEmail_returns400() throws Exception {
        mockMvc.perform(post("/api/auth/register").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("email", "not-an-email", "name", "Иван", "password", PASSWORD)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void register_withoutCsrfToken_returns403() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("email", uniqueEmail(), "name", "Иван", "password", PASSWORD)))
                .andExpect(status().isForbidden());
    }

    @Test
    void login_wrongPassword_returns401() throws Exception {
        String email = uniqueEmail();
        register(email, PASSWORD);

        mockMvc.perform(post("/api/auth/login").with(csrf())
                        .param("username", email)
                        .param("password", "wrong-password"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpoint_withoutLogin_returns401() throws Exception {
        mockMvc.perform(get("/api/projects")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void logout_endsSession() throws Exception {
        MockHttpSession session = registerAndLogin();
        mockMvc.perform(get("/api/projects").session(session)).andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/logout").session(session).with(csrf()))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/projects").session(session)).andExpect(status().isUnauthorized());
    }
}
