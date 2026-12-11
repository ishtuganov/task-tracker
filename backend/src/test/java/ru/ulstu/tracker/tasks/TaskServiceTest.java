package ru.ulstu.tracker.tasks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import ru.ulstu.tracker.auth.AppUser;
import ru.ulstu.tracker.auth.UserRepository;
import ru.ulstu.tracker.common.ForbiddenException;
import ru.ulstu.tracker.common.NotFoundException;
import ru.ulstu.tracker.projects.Project;
import ru.ulstu.tracker.projects.ProjectMember;
import ru.ulstu.tracker.projects.ProjectRole;
import ru.ulstu.tracker.projects.ProjectService;

@ExtendWith(MockitoExtension.class)
@Disabled
class TaskServiceTest {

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

    private AppUser user;
    private Project project;

    @BeforeEach
    void setUp() {
        user = new AppUser("ivan@example.com", "Иван", "HASH");
        ReflectionTestUtils.setField(user, "id", 1L);
        project = new Project("Курсовой", null, user);
        ReflectionTestUtils.setField(project, "id", 10L);
        when(userRepository.findByEmail("ivan@example.com")).thenReturn(Optional.of(user));
    }

    private Task taskWithStatus(TaskStatus status) {
        Task task = new Task(project, "Сделать вход", null, user);
        ReflectionTestUtils.setField(task, "id", 7L);
        task.changeStatus(status);
        return task;
    }

    @Test
    void create_newTask_hasBacklogStatusAndWritesHistory() {
        when(projectService.requireMembership(10L, 1L)).thenReturn(new ProjectMember(project, user, ProjectRole.ADMIN));
        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TaskResponse response = taskService.create("ivan@example.com", 10L, new TaskRequest(" Сделать вход ", null));

        assertEquals(TaskStatus.BACKLOG, response.status());
        assertEquals("Сделать вход", response.title());
        ArgumentCaptor<StatusChange> captor = ArgumentCaptor.forClass(StatusChange.class);
        verify(historyRepository).save(captor.capture());
        assertEquals(TaskStatus.BACKLOG, captor.getValue().getToStatus());
    }

    @Test
    void changeStatus_validTransition_updatesTaskAndWritesHistory() {
        Task task = taskWithStatus(TaskStatus.IN_PROGRESS);
        when(taskRepository.findById(7L)).thenReturn(Optional.of(task));

        TaskResponse response = taskService.changeStatus("ivan@example.com", 7L, TaskStatus.IN_REVIEW);

        assertEquals(TaskStatus.IN_REVIEW, response.status());
        ArgumentCaptor<StatusChange> captor = ArgumentCaptor.forClass(StatusChange.class);
        verify(historyRepository).save(captor.capture());
        assertEquals(TaskStatus.IN_PROGRESS, captor.getValue().getFromStatus());
        assertEquals(TaskStatus.IN_REVIEW, captor.getValue().getToStatus());
    }

    @Test
    void changeStatus_invalidTransition_throwsAndWritesNothing() {
        Task task = taskWithStatus(TaskStatus.DONE);
        when(taskRepository.findById(7L)).thenReturn(Optional.of(task));

        assertThrows(InvalidStatusTransitionException.class,
                () -> taskService.changeStatus("ivan@example.com", 7L, TaskStatus.BACKLOG));

        assertEquals(TaskStatus.DONE, task.getStatus());
        verify(historyRepository, never()).save(any(StatusChange.class));
    }

    @Test
    void changeStatus_sameStatus_doesNothing() {
        Task task = taskWithStatus(TaskStatus.TODO);
        when(taskRepository.findById(7L)).thenReturn(Optional.of(task));

        TaskResponse response = taskService.changeStatus("ivan@example.com", 7L, TaskStatus.TODO);

        assertEquals(TaskStatus.TODO, response.status());
        verify(historyRepository, never()).save(any(StatusChange.class));
    }

    @Test
    void changeStatus_userIsNotProjectMember_throwsForbidden() {
        Task task = taskWithStatus(TaskStatus.TODO);
        when(taskRepository.findById(7L)).thenReturn(Optional.of(task));
        when(projectService.requireMembership(10L, 1L)).thenThrow(new ForbiddenException("Нет доступа к проекту"));

        assertThrows(ForbiddenException.class,
                () -> taskService.changeStatus("ivan@example.com", 7L, TaskStatus.IN_PROGRESS));

        verify(historyRepository, never()).save(any(StatusChange.class));
    }

    @Test
    void get_unknownTask_throwsNotFound() {
        when(taskRepository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> taskService.get("ivan@example.com", 404L));
    }
}
