package ru.ulstu.tracker.projects;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import ru.ulstu.tracker.AbstractApiIT;

/** Права доступа проверяются на сервере: пользователь видит только проекты, в которых участвует. */
@Disabled
class AccessControlIT extends AbstractApiIT {

    @Test
    void foreignProject_isForbiddenForOtherUser() throws Exception {
        MockHttpSession owner = registerAndLogin();
        MockHttpSession stranger = registerAndLogin();
        long projectId = createProject(owner, "Чужой проект");
        long taskId = createTask(owner, projectId, "Секретная задача");

        mockMvc.perform(get("/api/projects/" + projectId).session(stranger)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/projects/" + projectId + "/tasks").session(stranger))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/tasks/" + taskId).session(stranger)).andExpect(status().isForbidden());
        changeStatus(stranger, taskId, "TODO").andExpect(status().isForbidden());
    }

    @Test
    void projectList_containsOnlyOwnProjects() throws Exception {
        MockHttpSession owner = registerAndLogin();
        MockHttpSession stranger = registerAndLogin();
        createProject(owner, "Проект владельца");

        mockMvc.perform(get("/api/projects").session(stranger))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void unknownProjectAndTask_return404() throws Exception {
        MockHttpSession session = registerAndLogin();

        mockMvc.perform(get("/api/projects/999999").session(session)).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/tasks/999999").session(session)).andExpect(status().isNotFound());
    }
}
