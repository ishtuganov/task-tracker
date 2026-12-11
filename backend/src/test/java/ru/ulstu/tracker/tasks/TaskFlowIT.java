package ru.ulstu.tracker.tasks;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import ru.ulstu.tracker.AbstractApiIT;

/** Сквозной сценарий пользователя: задачи 2, 6, 8, 10, 17 (проект, задача, колонки доски, смена статусов). */
@Disabled
class TaskFlowIT extends AbstractApiIT {

    @Test
    void user_createsProjectAndTask_andMovesItAcrossBoard() throws Exception {
        MockHttpSession session = registerAndLogin();

        long projectId = createProject(session, "Курсовой проект");
        mockMvc.perform(get("/api/projects").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Курсовой проект"))
                .andExpect(jsonPath("$[0].role").value("ADMIN"));

        long taskId = createTask(session, projectId, "Спроектировать БД");
        mockMvc.perform(get("/api/projects/" + projectId + "/tasks").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].status").value("BACKLOG"));

        for (String next : new String[] {"TODO", "IN_PROGRESS", "IN_REVIEW", "DONE"}) {
            changeStatus(session, taskId, next)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value(next));
        }

        mockMvc.perform(get("/api/tasks/" + taskId).session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"));
    }

    @Test
    void changeStatus_skippingColumn_returns409AndKeepsStatus() throws Exception {
        MockHttpSession session = registerAndLogin();
        long projectId = createProject(session, "Проект");
        long taskId = createTask(session, projectId, "Задача");

        changeStatus(session, taskId, "DONE")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value(containsString("Недопустимый переход")));

        mockMvc.perform(get("/api/tasks/" + taskId).session(session))
                .andExpect(jsonPath("$.status").value("BACKLOG"));
    }

    @Test
    void changeStatus_unknownStatusValue_returns400() throws Exception {
        MockHttpSession session = registerAndLogin();
        long projectId = createProject(session, "Проект");
        long taskId = createTask(session, projectId, "Задача");

        changeStatus(session, taskId, "UNKNOWN").andExpect(status().isBadRequest());
    }

    @Test
    void createTask_blankTitle_returns400() throws Exception {
        MockHttpSession session = registerAndLogin();
        long projectId = createProject(session, "Проект");

        postJson(session, "/api/projects/" + projectId + "/tasks", json("title", " "))
                .andExpect(status().isBadRequest());
    }
}
