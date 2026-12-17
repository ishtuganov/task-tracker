package ru.ulstu.tracker.projects;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Участники проекта и их роли (управлять может только администратор проекта). */
@RestController
@RequestMapping("/api/projects/{projectId}/members")
public class ProjectMemberController {

    private final ProjectService projectService;

    public ProjectMemberController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @GetMapping
    public List<MemberResponse> list(Authentication authentication, @PathVariable Long projectId) {
        return projectService.listMembers(authentication.getName(), projectId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MemberResponse add(Authentication authentication, @PathVariable Long projectId,
            @Valid @RequestBody AddMemberRequest request) {
        return projectService.addMember(authentication.getName(), projectId, request);
    }

    @PatchMapping("/{userId}")
    public MemberResponse changeRole(Authentication authentication, @PathVariable Long projectId,
            @PathVariable Long userId, @Valid @RequestBody RoleRequest request) {
        return projectService.changeRole(authentication.getName(), projectId, userId, request.role());
    }

    @DeleteMapping("/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(Authentication authentication, @PathVariable Long projectId, @PathVariable Long userId) {
        projectService.removeMember(authentication.getName(), projectId, userId);
    }
}
