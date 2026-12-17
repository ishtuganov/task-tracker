package ru.ulstu.tracker.reports;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import ru.ulstu.tracker.AbstractApiIT;

/** Задачи 19, 20, 22: отчёты проекта через HTTP. */
class ReportsIT extends AbstractApiIT {

    private void setEstimate(MockHttpSession session, long taskId, String title, String estimate) throws Exception {
        patchJson(session, "/api/tasks/" + taskId,
                "{\"title\":\"" + title + "\",\"priority\":\"MEDIUM\",\"estimateHours\":" + estimate + "}")
                .andExpect(status().isOk());
    }

    @Test
    void reports_showStatusBurndownAndPlanFact() throws Exception {
        MockHttpSession admin = registerAndLogin();
        long projectId = createProject(admin, "Проект с отчётами");
        long open = createTask(admin, projectId, "Открытая");
        long finished = createTask(admin, projectId, "Завершённая");
        setEstimate(admin, open, "Открытая", "8");
        setEstimate(admin, finished, "Завершённая", "4");
        for (String next : new String[] {"TODO", "IN_PROGRESS", "IN_REVIEW", "DONE"}) {
            changeStatus(admin, finished, next).andExpect(status().isOk());
        }
        postJson(admin, "/api/tasks/" + finished + "/time", "{\"hours\":5}").andExpect(status().isCreated());
        String base = "/api/projects/" + projectId + "/reports";

        getRequest(admin, base + "/status")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.counts.BACKLOG").value(1))
                .andExpect(jsonPath("$.counts.DONE").value(1))
                .andExpect(jsonPath("$.donePercent").value(50.0));

        LocalDate today = LocalDate.now();
        getRequest(admin, base + "/burndown?from=" + today.minusDays(2) + "&to=" + today)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.points", hasSize(3)))
                .andExpect(jsonPath("$.points[2].actual").value(8.0));

        getRequest(admin, base + "/plan-fact")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rows", hasSize(2)))
                .andExpect(jsonPath("$.rows[1].overrun").value(true))
                .andExpect(jsonPath("$.totalEstimate").value(12.0))
                .andExpect(jsonPath("$.totalSpent").value(5.0));
    }

    @Test
    void burndown_withWrongPeriod_returns400() throws Exception {
        MockHttpSession admin = registerAndLogin();
        long projectId = createProject(admin, "Проект");
        LocalDate today = LocalDate.now();

        getRequest(admin, "/api/projects/" + projectId + "/reports/burndown?from=" + today + "&to="
                + today.minusDays(1)).andExpect(status().isBadRequest());
    }

    @Test
    void reports_areNotAvailableToForeignUsers() throws Exception {
        MockHttpSession owner = registerAndLogin();
        MockHttpSession stranger = registerAndLogin();
        long projectId = createProject(owner, "Закрытый проект");

        getRequest(stranger, "/api/projects/" + projectId + "/reports/status").andExpect(status().isForbidden());
        getRequest(stranger, "/api/projects/" + projectId + "/reports/plan-fact").andExpect(status().isForbidden());
    }
}
