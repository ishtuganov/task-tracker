package ru.ulstu.tracker.tasks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;
import ru.ulstu.tracker.auth.AppUser;
import ru.ulstu.tracker.auth.UserRepository;
import ru.ulstu.tracker.common.BadRequestException;
import ru.ulstu.tracker.common.ForbiddenException;
import ru.ulstu.tracker.projects.Project;
import ru.ulstu.tracker.projects.ProjectMember;
import ru.ulstu.tracker.projects.ProjectRole;
import ru.ulstu.tracker.projects.ProjectService;

/** Задачи 9, 11, 12, 15, 16: редактирование, удаление, исполнитель, оценка, фильтры. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TaskServiceUpdateTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private StatusChangeRepository historyRepository;

    @Mock
    private ProjectService projectService;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private TaskService taskService;

    private AppUser ivan;
    private AppUser anna;
    private Project project;
    private Task task;

    @BeforeEach
    void setUp() {
        ivan = new AppUser("ivan@example.com", "Иван", "HASH");
        ReflectionTestUtils.setField(ivan, "id", 1L);
        anna = new AppUser("anna@example.com", "Анна", "HASH");
        ReflectionTestUtils.setField(anna, "id", 2L);
        project = new Project("Курсовой", null, ivan);
        ReflectionTestUtils.setField(project, "id", 10L);
        task = new Task(project, "Сделать вход", null, ivan);
        ReflectionTestUtils.setField(task, "id", 7L);
        when(userRepository.findByEmail("ivan@example.com")).thenReturn(Optional.of(ivan));
        when(taskRepository.findById(7L)).thenReturn(Optional.of(task));
    }

    @Test
    void update_validRequest_changesAllFieldsAndNormalizesLabels() {
        when(projectService.isMember(10L, 2L)).thenReturn(true);
        when(userRepository.findById(2L)).thenReturn(Optional.of(anna));
        LocalDate due = LocalDate.of(2026, 12, 1);
        TaskUpdateRequest request = new TaskUpdateRequest(" Новое название ", " описание ", TaskPriority.HIGH, 2L,
                new BigDecimal("5.50"), due, List.of(" Backend ", "backend", "UI", " "));

        TaskResponse response = taskService.update("ivan@example.com", 7L, request);

        assertEquals("Новое название", response.title());
        assertEquals("описание", response.description());
        assertEquals(TaskPriority.HIGH, response.priority());
        assertEquals(2L, response.assigneeId());
        assertEquals("Анна", response.assigneeName());
        assertEquals(new BigDecimal("5.50"), response.estimateHours());
        assertEquals(due, response.dueDate());
        assertEquals(List.of("backend", "ui"), response.labels());
        verify(taskRepository).save(task);
    }

    @Test
    void update_assigneeNotInProject_throwsBadRequest() {
        when(projectService.isMember(10L, 2L)).thenReturn(false);
        TaskUpdateRequest request = new TaskUpdateRequest("Задача", null, TaskPriority.LOW, 2L, null, null, null);

        assertThrows(BadRequestException.class, () -> taskService.update("ivan@example.com", 7L, request));

        verify(taskRepository, never()).save(any(Task.class));
    }

    @Test
    void update_withoutAssigneeAndLabels_clearsThem() {
        task.update("Старое", null, TaskPriority.LOW, anna, null, null, Set.of("old"));
        TaskUpdateRequest request = new TaskUpdateRequest("Задача", null, TaskPriority.MEDIUM, null, null, null, null);

        TaskResponse response = taskService.update("ivan@example.com", 7L, request);

        assertEquals(null, response.assigneeId());
        assertTrue(response.labels().isEmpty());
    }

    @Test
    void delete_byAdmin_removesTask() {
        when(projectService.requireAdmin(10L, 1L)).thenReturn(new ProjectMember(project, ivan, ProjectRole.ADMIN));

        taskService.delete("ivan@example.com", 7L);

        verify(taskRepository).delete(task);
    }

    @Test
    void delete_byRegularMember_isForbidden() {
        when(projectService.requireAdmin(10L, 1L)).thenThrow(new ForbiddenException("Только администратор"));

        assertThrows(ForbiddenException.class, () -> taskService.delete("ivan@example.com", 7L));

        verify(taskRepository, never()).delete(any(Task.class));
    }

    @Test
    void listByProject_appliesFilter() {
        Task done = new Task(project, "Отчёт о состоянии", null, ivan);
        ReflectionTestUtils.setField(done, "id", 8L);
        done.changeStatus(TaskStatus.DONE);
        when(taskRepository.findByProjectIdOrderByIdAsc(10L)).thenReturn(List.of(task, done));

        List<TaskResponse> onlyDone = taskService.listByProject("ivan@example.com", 10L,
                new TaskFilter(TaskStatus.DONE, null, null, null, null));
        List<TaskResponse> byText = taskService.listByProject("ivan@example.com", 10L,
                new TaskFilter(null, null, null, null, "вход"));
        List<TaskResponse> all = taskService.listByProject("ivan@example.com", 10L);

        assertEquals(1, onlyDone.size());
        assertEquals("Отчёт о состоянии", onlyDone.get(0).title());
        assertEquals(1, byText.size());
        assertEquals(2, all.size());
    }
}
