package ru.ulstu.tracker.tasks;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.ulstu.tracker.auth.AppUser;
import ru.ulstu.tracker.auth.UserRepository;
import ru.ulstu.tracker.common.BadRequestException;
import ru.ulstu.tracker.common.NotFoundException;
import ru.ulstu.tracker.projects.ProjectMember;
import ru.ulstu.tracker.projects.ProjectService;

/** Задачи проекта: создание, просмотр, редактирование, удаление и смена статуса с записью истории. */
@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final StatusChangeRepository historyRepository;
    private final ProjectService projectService;
    private final UserRepository userRepository;

    public TaskService(TaskRepository taskRepository, StatusChangeRepository historyRepository,
            ProjectService projectService, UserRepository userRepository) {
        this.taskRepository = taskRepository;
        this.historyRepository = historyRepository;
        this.projectService = projectService;
        this.userRepository = userRepository;
    }

    @Transactional
    public TaskResponse create(String email, Long projectId, TaskRequest request) {
        AppUser user = requireUser(email);
        ProjectMember member = projectService.requireMembership(projectId, user.getId());
        String description = request.description() == null || request.description().isBlank()
                ? null : request.description().trim();
        Task task = taskRepository.save(new Task(member.getProject(), request.title().trim(), description, user));
        historyRepository.save(new StatusChange(task, null, TaskStatus.BACKLOG, user));
        return TaskResponse.from(task);
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> listByProject(String email, Long projectId) {
        return listByProject(email, projectId, TaskFilter.none());
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> listByProject(String email, Long projectId, TaskFilter filter) {
        AppUser user = requireUser(email);
        projectService.requireMembership(projectId, user.getId());
        return taskRepository.findByProjectIdOrderByIdAsc(projectId).stream()
                .filter(filter::matches)
                .map(TaskResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public TaskResponse get(String email, Long taskId) {
        AppUser user = requireUser(email);
        Task task = requireTask(taskId);
        projectService.requireMembership(task.getProject().getId(), user.getId());
        return TaskResponse.from(task);
    }

    @Transactional
    public TaskResponse update(String email, Long taskId, TaskUpdateRequest request) {
        AppUser user = requireUser(email);
        Task task = requireTask(taskId);
        Long projectId = task.getProject().getId();
        projectService.requireMembership(projectId, user.getId());

        AppUser assignee = null;
        if (request.assigneeId() != null) {
            if (!projectService.isMember(projectId, request.assigneeId())) {
                throw new BadRequestException("Исполнитель должен быть участником проекта");
            }
            assignee = userRepository.findById(request.assigneeId())
                    .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
        }
        String description = request.description() == null || request.description().isBlank()
                ? null : request.description().trim();
        task.update(request.title().trim(), description, request.priority(), assignee, request.estimateHours(),
                request.dueDate(), normalizeLabels(request.labels()));
        taskRepository.save(task);
        return TaskResponse.from(task);
    }

    /** Удалять задачи может только администратор проекта. */
    @Transactional
    public void delete(String email, Long taskId) {
        AppUser user = requireUser(email);
        Task task = requireTask(taskId);
        projectService.requireAdmin(task.getProject().getId(), user.getId());
        taskRepository.delete(task);
    }

    @Transactional
    public TaskResponse changeStatus(String email, Long taskId, TaskStatus target) {
        AppUser user = requireUser(email);
        Task task = requireTask(taskId);
        projectService.requireMembership(task.getProject().getId(), user.getId());
        TaskStatus current = task.getStatus();
        if (current == target) {
            return TaskResponse.from(task);
        }
        if (!current.canMoveTo(target)) {
            throw new InvalidStatusTransitionException(current, target);
        }
        task.changeStatus(target);
        taskRepository.save(task);
        historyRepository.save(new StatusChange(task, current, target, user));
        return TaskResponse.from(task);
    }

    private Set<String> normalizeLabels(List<String> labels) {
        Set<String> result = new LinkedHashSet<>();
        if (labels != null) {
            for (String label : labels) {
                String normalized = label == null ? "" : label.trim().toLowerCase(Locale.ROOT);
                if (!normalized.isEmpty()) {
                    result.add(normalized);
                }
            }
        }
        return result;
    }

    private Task requireTask(Long taskId) {
        return taskRepository.findById(taskId)
                .orElseThrow(() -> new NotFoundException("Задача не найдена"));
    }

    private AppUser requireUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
    }
}
