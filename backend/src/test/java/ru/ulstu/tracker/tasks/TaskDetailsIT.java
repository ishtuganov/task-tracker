package ru.ulstu.tracker.tasks;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import ru.ulstu.tracker.AbstractApiIT;

/** Задачи 9, 11, 12, 13, 14, 15, 16: сквозные сценарии работы с задачей. */
class TaskDetailsIT extends AbstractApiIT {

    private static String updateBody(String title, String priority, String assigneeId, String estimate,
            String dueDate, String labels) {
        return "{\"title\":\"" + title + "\",\"priority\":\"" + priority + "\",\"assigneeId\":" + assigneeId
                + ",\"estimateHours\":" + estimate + ",\"dueDate\":" + dueDate + ",\"labels\":" + labels + "}";
    }

    @Test
    void member_editsTask_andChangesAreVisible() throws Exception {
        MockHttpSession admin = registerAndLogin();
        long adminId = userId(admin);
        long projectId = createProject(admin, "Проект");
        long taskId = createTask(admin, projectId, "Черновик");

        patchJson(admin, "/api/tasks/" + taskId,
                updateBody("Готовая задача", "HIGH", String.valueOf(adminId), "5.5", "\"2030-01-15\"",
                        "[\"Backend\",\"ui\"]"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Готовая задача"))
                .andExpect(jsonPath("$.priority").value("HIGH"))
                .andExpect(jsonPath("$.assigneeId").value(adminId))
                .andExpect(jsonPath("$.estimateHours").value(5.5))
                .andExpect(jsonPath("$.labels[0]").value("backend"))
                .andExpect(jsonPath("$.overdue").value(false));

        getRequest(admin, "/api/tasks/" + taskId)
                .andExpect(jsonPath("$.title").value("Готовая задача"))
                .andExpect(jsonPath("$.labels", hasSize(2)));
    }

    @Test
    void update_assigneeOutsideProject_returns400() throws Exception {
        MockHttpSession admin = registerAndLogin();
        MockHttpSession stranger = registerAndLogin();
        long projectId = createProject(admin, "Проект");
        long taskId = createTask(admin, projectId, "Задача");

        patchJson(admin, "/api/tasks/" + taskId,
                updateBody("Задача", "LOW", String.valueOf(userId(stranger)), "null", "null", "[]"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void update_blankTitle_orNegativeEstimate_returns400() throws Exception {
        MockHttpSession admin = registerAndLogin();
        long projectId = createProject(admin, "Проект");
        long taskId = createTask(admin, projectId, "Задача");

        patchJson(admin, "/api/tasks/" + taskId, updateBody(" ", "LOW", "null", "null", "null", "[]"))
                .andExpect(status().isBadRequest());
        patchJson(admin, "/api/tasks/" + taskId, updateBody("Задача", "LOW", "null", "-1", "null", "[]"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void task_withPastDueDate_isMarkedOverdue_untilItIsDone() throws Exception {
        MockHttpSession admin = registerAndLogin();
        long projectId = createProject(admin, "Проект");
        long taskId = createTask(admin, projectId, "Срочная");
        String past = "\"" + LocalDate.now().minusDays(3) + "\"";

        patchJson(admin, "/api/tasks/" + taskId, updateBody("Срочная", "HIGHEST", "null", "null", past, "[]"))
                .andExpect(jsonPath("$.overdue").value(true));
        for (String next : new String[] {"TODO", "IN_PROGRESS", "IN_REVIEW", "DONE"}) {
            changeStatus(admin, taskId, next).andExpect(status().isOk());
        }

        getRequest(admin, "/api/tasks/" + taskId).andExpect(jsonPath("$.overdue").value(false));
    }

    @Test
    void list_isFilteredByStatusPriorityLabelAndText() throws Exception {
        MockHttpSession admin = registerAndLogin();
        long projectId = createProject(admin, "Проект");
        long first = createTask(admin, projectId, "Сделать вход");
        long second = createTask(admin, projectId, "Нарисовать отчёт");
        patchJson(admin, "/api/tasks/" + first,
                updateBody("Сделать вход", "HIGH", "null", "null", "null", "[\"auth\"]")).andExpect(status().isOk());
        patchJson(admin, "/api/tasks/" + second,
                updateBody("Нарисовать отчёт", "LOW", "null", "null", "null", "[\"reports\"]"))
                .andExpect(status().isOk());
        changeStatus(admin, second, "TODO").andExpect(status().isOk());
        String url = "/api/projects/" + projectId + "/tasks";

        getRequest(admin, url).andExpect(jsonPath("$", hasSize(2)));
        getRequest(admin, url + "?status=TODO").andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Нарисовать отчёт"));
        getRequest(admin, url + "?priority=HIGH").andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Сделать вход"));
        getRequest(admin, url + "?label=AUTH").andExpect(jsonPath("$", hasSize(1)));
        getRequest(admin, url + "?q=отчёт").andExpect(jsonPath("$", hasSize(1)));
        getRequest(admin, url + "?q=отчёт&status=BACKLOG").andExpect(jsonPath("$", hasSize(0)));
        getRequest(admin, url + "?status=UNKNOWN").andExpect(status().isBadRequest());
    }

    @Test
    void onlyAdmin_deletesTasks() throws Exception {
        MockHttpSession admin = registerAndLogin();
        String memberEmail = uniqueEmail();
        MockHttpSession member = registerAndLogin(memberEmail);
        long projectId = createProject(admin, "Проект");
        postJson(admin, "/api/projects/" + projectId + "/members", json("email", memberEmail, "role", "MEMBER"))
                .andExpect(status().isCreated());
        long taskId = createTask(member, projectId, "Лишняя задача");

        deleteRequest(member, "/api/tasks/" + taskId).andExpect(status().isForbidden());
        deleteRequest(admin, "/api/tasks/" + taskId).andExpect(status().isNoContent());
        getRequest(admin, "/api/tasks/" + taskId).andExpect(status().isNotFound());
    }

    @Test
    void timeTracking_sumsHours_andAuthorCanDeleteEntry() throws Exception {
        MockHttpSession admin = registerAndLogin();
        long projectId = createProject(admin, "Проект");
        long taskId = createTask(admin, projectId, "Задача");
        String url = "/api/tasks/" + taskId + "/time";

        postJson(admin, url, "{\"hours\":2.5,\"note\":\"форма\"}").andExpect(status().isCreated());
        postJson(admin, url, "{\"hours\":1.5}").andExpect(status().isCreated());
        postJson(admin, url, "{\"hours\":0}").andExpect(status().isBadRequest());
        postJson(admin, url, "{\"hours\":25}").andExpect(status().isBadRequest());

        getRequest(admin, url)
                .andExpect(jsonPath("$.entries", hasSize(2)))
                .andExpect(jsonPath("$.totalHours").value(4.0));
        long entryId = ((Number) com.jayway.jsonpath.JsonPath.read(
                getRequest(admin, url).andReturn().getResponse().getContentAsString(), "$.entries[0].id")).longValue();
        deleteRequest(admin, "/api/time/" + entryId).andExpect(status().isNoContent());
        getRequest(admin, url).andExpect(jsonPath("$.entries", hasSize(1)));
    }

    @Test
    void comments_areAddedListedAndDeletedByAuthorOrAdmin() throws Exception {
        MockHttpSession admin = registerAndLogin();
        String memberEmail = uniqueEmail();
        MockHttpSession member = registerAndLogin(memberEmail);
        long projectId = createProject(admin, "Проект");
        postJson(admin, "/api/projects/" + projectId + "/members", json("email", memberEmail, "role", "MEMBER"))
                .andExpect(status().isCreated());
        long taskId = createTask(admin, projectId, "Обсуждаемая задача");
        String url = "/api/tasks/" + taskId + "/comments";

        postJson(admin, url, json("body", "Первый комментарий")).andExpect(status().isCreated());
        postJson(member, url, json("body", "Ответ участника")).andExpect(status().isCreated());
        postJson(member, url, json("body", " ")).andExpect(status().isBadRequest());

        getRequest(admin, url).andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[1].authorName").value("Тестовый пользователь"));
        String body = getRequest(admin, url).andReturn().getResponse().getContentAsString();
        long adminComment = ((Number) com.jayway.jsonpath.JsonPath.read(body, "$[0].id")).longValue();
        long memberComment = ((Number) com.jayway.jsonpath.JsonPath.read(body, "$[1].id")).longValue();

        deleteRequest(member, "/api/comments/" + adminComment).andExpect(status().isForbidden());
        deleteRequest(admin, "/api/comments/" + memberComment).andExpect(status().isNoContent());
        deleteRequest(admin, "/api/comments/" + adminComment).andExpect(status().isNoContent());
        getRequest(admin, url).andExpect(jsonPath("$", hasSize(0)));
    }
}
