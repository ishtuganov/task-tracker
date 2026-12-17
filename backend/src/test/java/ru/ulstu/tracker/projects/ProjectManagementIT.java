package ru.ulstu.tracker.projects;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import ru.ulstu.tracker.AbstractApiIT;

/** Задачи 6 и 7: редактирование и удаление проектов, участники и роли. */
class ProjectManagementIT extends AbstractApiIT {

    @Test
    void admin_editsProject_butRegularMemberCannot() throws Exception {
        MockHttpSession admin = registerAndLogin();
        String memberEmail = uniqueEmail();
        MockHttpSession member = registerAndLogin(memberEmail);
        long projectId = createProject(admin, "Старое имя");
        postJson(admin, "/api/projects/" + projectId + "/members", json("email", memberEmail, "role", "MEMBER"))
                .andExpect(status().isCreated());

        patchJson(admin, "/api/projects/" + projectId, json("name", "Новое имя", "description", "Описание"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Новое имя"))
                .andExpect(jsonPath("$.description").value("Описание"));
        patchJson(member, "/api/projects/" + projectId, json("name", "Взлом"))
                .andExpect(status().isForbidden());
    }

    @Test
    void admin_addsMember_whoThenSeesProjectWithMemberRole() throws Exception {
        MockHttpSession admin = registerAndLogin();
        String memberEmail = uniqueEmail();
        MockHttpSession member = registerAndLogin(memberEmail);
        long projectId = createProject(admin, "Командный проект");

        postJson(admin, "/api/projects/" + projectId + "/members", json("email", memberEmail, "role", "MEMBER"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("MEMBER"));

        getRequest(member, "/api/projects")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].role").value("MEMBER"));
        getRequest(admin, "/api/projects/" + projectId + "/members")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void addMember_unknownEmail_returns404_andDuplicateReturns409() throws Exception {
        MockHttpSession admin = registerAndLogin();
        String memberEmail = uniqueEmail();
        registerAndLogin(memberEmail);
        long projectId = createProject(admin, "Проект");
        String url = "/api/projects/" + projectId + "/members";

        postJson(admin, url, json("email", "not-an-email", "role", "MEMBER")).andExpect(status().isBadRequest());
        postJson(admin, url, json("email", "nobody@example.com", "role", "MEMBER")).andExpect(status().isNotFound());
        postJson(admin, url, json("email", memberEmail, "role", "MEMBER")).andExpect(status().isCreated());
        postJson(admin, url, json("email", memberEmail, "role", "MEMBER")).andExpect(status().isConflict());
    }

    @Test
    void lastAdmin_cannotBeDemotedOrRemoved() throws Exception {
        MockHttpSession admin = registerAndLogin();
        long adminId = userId(admin);
        long projectId = createProject(admin, "Проект");
        String url = "/api/projects/" + projectId + "/members/" + adminId;

        patchJson(admin, url, json("role", "MEMBER")).andExpect(status().isConflict());
        deleteRequest(admin, url).andExpect(status().isConflict());
    }

    @Test
    void admin_canPromoteMember_thenDemoteOriginalAdmin() throws Exception {
        MockHttpSession admin = registerAndLogin();
        long adminId = userId(admin);
        String memberEmail = uniqueEmail();
        MockHttpSession member = registerAndLogin(memberEmail);
        long memberId = userId(member);
        long projectId = createProject(admin, "Проект");
        String base = "/api/projects/" + projectId + "/members/";
        postJson(admin, "/api/projects/" + projectId + "/members", json("email", memberEmail, "role", "MEMBER"))
                .andExpect(status().isCreated());

        patchJson(admin, base + memberId, json("role", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"));
        patchJson(member, base + adminId, json("role", "MEMBER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("MEMBER"));
    }

    @Test
    void admin_removesMember_whoLosesAccess() throws Exception {
        MockHttpSession admin = registerAndLogin();
        String memberEmail = uniqueEmail();
        MockHttpSession member = registerAndLogin(memberEmail);
        long memberId = userId(member);
        long projectId = createProject(admin, "Проект");
        postJson(admin, "/api/projects/" + projectId + "/members", json("email", memberEmail, "role", "MEMBER"))
                .andExpect(status().isCreated());

        deleteRequest(admin, "/api/projects/" + projectId + "/members/" + memberId)
                .andExpect(status().isNoContent());

        getRequest(member, "/api/projects/" + projectId).andExpect(status().isForbidden());
    }

    @Test
    void admin_deletesProject_butRegularMemberCannot() throws Exception {
        MockHttpSession admin = registerAndLogin();
        String memberEmail = uniqueEmail();
        MockHttpSession member = registerAndLogin(memberEmail);
        long projectId = createProject(admin, "Удаляемый проект");
        postJson(admin, "/api/projects/" + projectId + "/members", json("email", memberEmail, "role", "MEMBER"))
                .andExpect(status().isCreated());

        deleteRequest(member, "/api/projects/" + projectId).andExpect(status().isForbidden());
        deleteRequest(admin, "/api/projects/" + projectId).andExpect(status().isNoContent());
        getRequest(admin, "/api/projects/" + projectId).andExpect(status().isNotFound());
    }
}
