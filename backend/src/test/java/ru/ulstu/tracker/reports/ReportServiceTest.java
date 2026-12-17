package ru.ulstu.tracker.reports;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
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
import ru.ulstu.tracker.projects.Project;
import ru.ulstu.tracker.projects.ProjectService;
import ru.ulstu.tracker.tasks.StatusChange;
import ru.ulstu.tracker.tasks.StatusChangeRepository;
import ru.ulstu.tracker.tasks.Task;
import ru.ulstu.tracker.tasks.TaskPriority;
import ru.ulstu.tracker.tasks.TaskRepository;
import ru.ulstu.tracker.tasks.TaskStatus;
import ru.ulstu.tracker.time.TimeEntry;
import ru.ulstu.tracker.time.TimeEntryRepository;

/** Задачи 19, 20, 22: отчёты проекта. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReportServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private StatusChangeRepository historyRepository;

    @Mock
    private TimeEntryRepository timeRepository;

    @Mock
    private ProjectService projectService;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ReportService reportService;

    private AppUser ivan;
    private Project project;

    @BeforeEach
    void setUp() {
        ivan = new AppUser("ivan@example.com", "Иван", "HASH");
        ReflectionTestUtils.setField(ivan, "id", 1L);
        project = new Project("Курсовой", null, ivan);
        ReflectionTestUtils.setField(project, "id", 10L);
        when(userRepository.findByEmail("ivan@example.com")).thenReturn(Optional.of(ivan));
    }

    private Task task(long id, String title, BigDecimal estimate, LocalDate due) {
        Task task = new Task(project, title, null, ivan);
        ReflectionTestUtils.setField(task, "id", id);
        task.update(title, null, TaskPriority.MEDIUM, null, estimate, due, Set.of());
        return task;
    }

    @Test
    void status_countsTasksByStatusAndOverdue() {
        Task backlog = task(1L, "A", null, LocalDate.now().minusDays(1));
        Task done1 = task(2L, "B", null, null);
        done1.changeStatus(TaskStatus.DONE);
        Task done2 = task(3L, "C", null, LocalDate.now().minusDays(5));
        done2.changeStatus(TaskStatus.DONE);
        when(taskRepository.findByProjectIdOrderByIdAsc(10L)).thenReturn(List.of(backlog, done1, done2));

        StatusReport report = reportService.status("ivan@example.com", 10L);

        assertEquals(3, report.total());
        assertEquals(1L, report.counts().get(TaskStatus.BACKLOG));
        assertEquals(2L, report.counts().get(TaskStatus.DONE));
        assertEquals(0L, report.counts().get(TaskStatus.TODO));
        assertEquals(66.7, report.donePercent());
        assertEquals(1, report.overdue());
    }

    @Test
    void status_emptyProject_hasZeroPercent() {
        when(taskRepository.findByProjectIdOrderByIdAsc(10L)).thenReturn(List.of());

        StatusReport report = reportService.status("ivan@example.com", 10L);

        assertEquals(0, report.total());
        assertEquals(0.0, report.donePercent());
    }

    @Test
    void planFact_marksTasksWhereSpentExceedsEstimate() {
        Task over = task(1L, "Превышена", new BigDecimal("4.00"), null);
        Task within = task(2L, "В плане", new BigDecimal("6.00"), null);
        when(taskRepository.findByProjectIdOrderByIdAsc(10L)).thenReturn(List.of(over, within));
        when(timeRepository.findByTaskProjectId(10L)).thenReturn(List.of(
                new TimeEntry(over, ivan, new BigDecimal("3.00"), LocalDate.now(), null),
                new TimeEntry(over, ivan, new BigDecimal("2.00"), LocalDate.now(), null),
                new TimeEntry(within, ivan, new BigDecimal("1.50"), LocalDate.now(), null)));

        PlanFactReport report = reportService.planFact("ivan@example.com", 10L);

        PlanFactRow first = report.rows().get(0);
        assertEquals(new BigDecimal("5.00"), first.spent());
        assertEquals(new BigDecimal("1.00"), first.difference());
        assertTrue(first.overrun());
        assertFalse(report.rows().get(1).overrun());
        assertEquals(new BigDecimal("10.00"), report.totalEstimate());
        assertEquals(new BigDecimal("6.50"), report.totalSpent());
    }

    @Test
    void burndown_usesStatusHistoryToFindCompletionDay() {
        LocalDate day0 = LocalDate.of(2026, 11, 2);
        Task task = task(1L, "Задача", new BigDecimal("6.00"), null);
        ReflectionTestUtils.setField(task, "createdAt", day0.atStartOfDay());
        StatusChange done = new StatusChange(task, TaskStatus.IN_REVIEW, TaskStatus.DONE, ivan);
        ReflectionTestUtils.setField(done, "changedAt", day0.plusDays(1).atTime(12, 0));
        when(taskRepository.findByProjectIdOrderByIdAsc(10L)).thenReturn(List.of(task));
        when(historyRepository.findByTaskProjectIdOrderByChangedAtAscIdAsc(10L)).thenReturn(List.of(done));

        BurndownReport report = reportService.burndown("ivan@example.com", 10L, day0, day0.plusDays(2));

        assertEquals(3, report.points().size());
        assertEquals(new BigDecimal("6.00"), report.points().get(0).actual());
        assertEquals(new BigDecimal("0.00"), report.points().get(1).actual());
        assertEquals(new BigDecimal("3.00"), report.points().get(1).ideal());
    }

    @Test
    void burndown_startAfterEnd_throwsBadRequest() {
        LocalDate today = LocalDate.now();

        assertThrows(BadRequestException.class,
                () -> reportService.burndown("ivan@example.com", 10L, today, today.minusDays(1)));
    }

    @Test
    void burndown_tooLongPeriod_throwsBadRequest() {
        LocalDate today = LocalDate.now();

        assertThrows(BadRequestException.class,
                () -> reportService.burndown("ivan@example.com", 10L, today.minusDays(400), today));
    }
}
