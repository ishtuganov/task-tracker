package ru.ulstu.tracker.reports;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.ulstu.tracker.auth.AppUser;
import ru.ulstu.tracker.auth.UserRepository;
import ru.ulstu.tracker.common.BadRequestException;
import ru.ulstu.tracker.common.NotFoundException;
import ru.ulstu.tracker.projects.ProjectService;
import ru.ulstu.tracker.tasks.StatusChange;
import ru.ulstu.tracker.tasks.StatusChangeRepository;
import ru.ulstu.tracker.tasks.Task;
import ru.ulstu.tracker.tasks.TaskRepository;
import ru.ulstu.tracker.tasks.TaskStatus;
import ru.ulstu.tracker.time.TimeEntry;
import ru.ulstu.tracker.time.TimeEntryRepository;

/** Отчёты по проекту: состояние задач, диаграмма сгорания, план/факт. */
@Service
public class ReportService {

    private static final int MAX_DAYS = 366;

    private final TaskRepository taskRepository;
    private final StatusChangeRepository historyRepository;
    private final TimeEntryRepository timeRepository;
    private final ProjectService projectService;
    private final UserRepository userRepository;

    public ReportService(TaskRepository taskRepository, StatusChangeRepository historyRepository,
            TimeEntryRepository timeRepository, ProjectService projectService, UserRepository userRepository) {
        this.taskRepository = taskRepository;
        this.historyRepository = historyRepository;
        this.timeRepository = timeRepository;
        this.projectService = projectService;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public StatusReport status(String email, Long projectId) {
        checkAccess(email, projectId);
        List<Task> tasks = taskRepository.findByProjectIdOrderByIdAsc(projectId);
        Map<TaskStatus, Long> counts = new LinkedHashMap<>();
        for (TaskStatus status : TaskStatus.values()) {
            counts.put(status, 0L);
        }
        LocalDate today = LocalDate.now();
        long overdue = 0;
        for (Task task : tasks) {
            counts.merge(task.getStatus(), 1L, Long::sum);
            if (task.isOverdue(today)) {
                overdue++;
            }
        }
        long total = tasks.size();
        double donePercent = total == 0 ? 0.0 : Math.round(counts.get(TaskStatus.DONE) * 1000.0 / total) / 10.0;
        return new StatusReport(counts, total, donePercent, overdue);
    }

    @Transactional(readOnly = true)
    public BurndownReport burndown(String email, Long projectId, LocalDate fromParam, LocalDate toParam) {
        checkAccess(email, projectId);
        LocalDate to = toParam == null ? LocalDate.now() : toParam;
        LocalDate from = fromParam == null ? to.minusDays(13) : fromParam;
        if (from.isAfter(to)) {
            throw new BadRequestException("Дата начала позже даты окончания");
        }
        if (to.toEpochDay() - from.toEpochDay() + 1 > MAX_DAYS) {
            throw new BadRequestException("Период не может быть больше " + MAX_DAYS + " дней");
        }

        Map<Long, List<BurndownCalculator.DoneEvent>> eventsByTask = new HashMap<>();
        for (StatusChange change : historyRepository.findByTaskProjectIdOrderByChangedAtAscIdAsc(projectId)) {
            eventsByTask.computeIfAbsent(change.getTask().getId(), key -> new ArrayList<>())
                    .add(new BurndownCalculator.DoneEvent(change.getChangedAt().toLocalDate(),
                            change.getToStatus() == TaskStatus.DONE));
        }
        List<BurndownCalculator.TaskSnapshot> snapshots = new ArrayList<>();
        for (Task task : taskRepository.findByProjectIdOrderByIdAsc(projectId)) {
            snapshots.add(new BurndownCalculator.TaskSnapshot(task.getEstimateHours(),
                    task.getCreatedAt().toLocalDate(), eventsByTask.getOrDefault(task.getId(), List.of())));
        }
        return new BurndownReport(from, to, BurndownCalculator.calculate(snapshots, from, to));
    }

    @Transactional(readOnly = true)
    public PlanFactReport planFact(String email, Long projectId) {
        checkAccess(email, projectId);
        Map<Long, BigDecimal> spentByTask = new HashMap<>();
        for (TimeEntry entry : timeRepository.findByTaskProjectId(projectId)) {
            spentByTask.merge(entry.getTask().getId(), entry.getHours(), BigDecimal::add);
        }
        List<PlanFactRow> rows = new ArrayList<>();
        BigDecimal totalEstimate = BigDecimal.ZERO;
        BigDecimal totalSpent = BigDecimal.ZERO;
        for (Task task : taskRepository.findByProjectIdOrderByIdAsc(projectId)) {
            BigDecimal estimate = task.getEstimateHours() == null ? BigDecimal.ZERO : task.getEstimateHours();
            BigDecimal spent = spentByTask.getOrDefault(task.getId(), BigDecimal.ZERO);
            BigDecimal difference = spent.subtract(estimate);
            boolean overrun = task.getEstimateHours() != null && difference.signum() > 0;
            rows.add(new PlanFactRow(task.getId(), task.getTitle(), task.getStatus(), estimate, spent, difference,
                    overrun));
            totalEstimate = totalEstimate.add(estimate);
            totalSpent = totalSpent.add(spent);
        }
        return new PlanFactReport(rows, totalEstimate, totalSpent);
    }

    private void checkAccess(String email, Long projectId) {
        AppUser user = userRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
        projectService.requireMembership(projectId, user.getId());
    }
}
