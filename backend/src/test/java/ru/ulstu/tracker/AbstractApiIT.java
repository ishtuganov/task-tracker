package ru.ulstu.tracker;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * Основа интеграционных тестов: поднимает приложение целиком (контроллеры, Spring Security,
 * сервисы, JPA, Flyway, H2) и даёт методы, имитирующие действия пользователя через HTTP.
 */
@SpringBootTest
public abstract class AbstractApiIT {

    protected static final String PASSWORD = "password123";

    @Autowired
    private WebApplicationContext context;

    protected MockMvc mockMvc;

    @BeforeEach
    void setUpMockMvc() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    protected String uniqueEmail() {
        return "user-" + UUID.randomUUID() + "@example.com";
    }

    protected static String json(String... keysAndValues) {
        StringBuilder builder = new StringBuilder("{");
        for (int i = 0; i < keysAndValues.length; i += 2) {
            if (i > 0) {
                builder.append(",");
            }
            builder.append("\"").append(keysAndValues[i]).append("\":\"").append(keysAndValues[i + 1]).append("\"");
        }
        return builder.append("}").toString();
    }

    protected void register(String email, String password) throws Exception {
        mockMvc.perform(post("/api/auth/register").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("email", email, "name", "Тестовый пользователь", "password", password)))
                .andExpect(status().isCreated());
    }

    protected MockHttpSession login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login").with(csrf())
                        .param("username", email)
                        .param("password", password))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    protected MockHttpSession registerAndLogin() throws Exception {
        return registerAndLogin(uniqueEmail());
    }

    protected MockHttpSession registerAndLogin(String email) throws Exception {
        register(email, PASSWORD);
        return login(email, PASSWORD);
    }

    protected long userId(MockHttpSession session) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andReturn();
        return idFrom(result);
    }

    protected long createProject(MockHttpSession session, String name) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/projects").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("name", name)))
                .andExpect(status().isCreated())
                .andReturn();
        return idFrom(result);
    }

    protected long createTask(MockHttpSession session, long projectId, String title) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/projects/" + projectId + "/tasks").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("title", title)))
                .andExpect(status().isCreated())
                .andReturn();
        return idFrom(result);
    }

    protected ResultActions changeStatus(MockHttpSession session, long taskId, String newStatus) throws Exception {
        return mockMvc.perform(patch("/api/tasks/" + taskId + "/status").session(session).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json("status", newStatus)));
    }

    protected ResultActions postJson(MockHttpSession session, String url, String body) throws Exception {
        return mockMvc.perform(post(url).session(session).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    protected ResultActions patchJson(MockHttpSession session, String url, String body) throws Exception {
        return mockMvc.perform(patch(url).session(session).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    protected ResultActions deleteRequest(MockHttpSession session, String url) throws Exception {
        return mockMvc.perform(delete(url).session(session).with(csrf()));
    }

    protected ResultActions getRequest(MockHttpSession session, String url) throws Exception {
        return mockMvc.perform(get(url).session(session));
    }

    protected static long idFrom(MvcResult result) throws Exception {
        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }
}
