package ru.ulstu.tracker.time;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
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
import ru.ulstu.tracker.common.ForbiddenException;
import ru.ulstu.tracker.projects.Project;
import ru.ulstu.tracker.projects.ProjectMember;
import ru.ulstu.tracker.projects.ProjectRole;
import ru.ulstu.tracker.projects.ProjectService;
import ru.ulstu.tracker.tasks.Task;
import ru.ulstu.tracker.tasks.TaskRepository;

/** Задача 13: учёт затраченного времени. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TimeEntryServiceTest {

    @Mock
    private TimeEntryRepository timeRepository;

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private ProjectService projectService;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private TimeEntryService timeService;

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
        task = new Task(project, "Задача", null, ivan);
        ReflectionTestUtils.setField(task, "id", 7L);
        when(userRepository.findByEmail("ivan@example.com")).thenReturn(Optional.of(ivan));
        when(userRepository.findByEmail("anna@example.com")).thenReturn(Optional.of(anna));
        when(taskRepository.findById(7L)).thenReturn(Optional.of(task));
        when(timeRepository.save(any(TimeEntry.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void add_withoutDate_usesToday() {
        TimeEntryResponse response = timeService.add("ivan@example.com", 7L,
                new TimeRequest(new BigDecimal("2.50"), null, " сделал форму "));

        assertEquals(LocalDate.now(), response.date());
        assertEquals(new BigDecimal("2.50"), response.hours());
        assertEquals("сделал форму", response.note());
    }

    @Test
    void list_returnsEntriesAndTotal() {
        when(timeRepository.findByTaskIdOrderByWorkDateDescIdDesc(7L)).thenReturn(List.of(
                new TimeEntry(task, ivan, new BigDecimal("2.50"), LocalDate.now(), null),
                new TimeEntry(task, ivan, new BigDecimal("1.25"), LocalDate.now(), null)));

        TimeSummaryResponse summary = timeService.list("ivan@example.com", 7L);

        assertEquals(2, summary.entries().size());
        assertEquals(new BigDecimal("3.75"), summary.totalHours());
    }

    @Test
    void delete_byAuthor_removesEntry() {
        TimeEntry entry = new TimeEntry(task, ivan, BigDecimal.ONE, LocalDate.now(), null);
        when(timeRepository.findById(5L)).thenReturn(Optional.of(entry));
        when(projectService.requireMembership(10L, 1L)).thenReturn(new ProjectMember(project, ivan, ProjectRole.MEMBER));

        timeService.delete("ivan@example.com", 5L);

        verify(timeRepository).delete(entry);
    }

    @Test
    void delete_byOtherRegularMember_isForbidden() {
        TimeEntry entry = new TimeEntry(task, ivan, BigDecimal.ONE, LocalDate.now(), null);
        when(timeRepository.findById(5L)).thenReturn(Optional.of(entry));
        when(projectService.requireMembership(10L, 2L)).thenReturn(new ProjectMember(project, anna, ProjectRole.MEMBER));

        assertThrows(ForbiddenException.class, () -> timeService.delete("anna@example.com", 5L));

        verify(timeRepository, never()).delete(any(TimeEntry.class));
    }
}
