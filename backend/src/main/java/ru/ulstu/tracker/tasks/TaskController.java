package ru.ulstu.tracker.tasks;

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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @GetMapping("/projects/{projectId}/tasks")
    public List<TaskResponse> list(Authentication authentication, @PathVariable Long projectId,
            @RequestParam(required = false) TaskStatus status,
            @RequestParam(required = false) Long assigneeId,
            @RequestParam(required = false) TaskPriority priority,
            @RequestParam(required = false) String label,
            @RequestParam(name = "q", required = false) String query) {
        TaskFilter filter = new TaskFilter(status, assigneeId, priority, label, query);
        return taskService.listByProject(authentication.getName(), projectId, filter);
    }

    @PostMapping("/projects/{projectId}/tasks")
    @ResponseStatus(HttpStatus.CREATED)
    public TaskResponse create(Authentication authentication, @PathVariable Long projectId,
            @Valid @RequestBody TaskRequest request) {
        return taskService.create(authentication.getName(), projectId, request);
    }

    @GetMapping("/tasks/{taskId}")
    public TaskResponse get(Authentication authentication, @PathVariable Long taskId) {
        return taskService.get(authentication.getName(), taskId);
    }

    @PatchMapping("/tasks/{taskId}")
    public TaskResponse update(Authentication authentication, @PathVariable Long taskId,
            @Valid @RequestBody TaskUpdateRequest request) {
        return taskService.update(authentication.getName(), taskId, request);
    }

    @DeleteMapping("/tasks/{taskId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(Authentication authentication, @PathVariable Long taskId) {
        taskService.delete(authentication.getName(), taskId);
    }

    @PatchMapping("/tasks/{taskId}/status")
    public TaskResponse changeStatus(Authentication authentication, @PathVariable Long taskId,
            @Valid @RequestBody StatusRequest request) {
        return taskService.changeStatus(authentication.getName(), taskId, request.status());
    }
}
