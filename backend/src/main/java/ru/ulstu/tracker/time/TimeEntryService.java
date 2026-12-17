package ru.ulstu.tracker.time;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.ulstu.tracker.auth.AppUser;
import ru.ulstu.tracker.auth.UserRepository;
import ru.ulstu.tracker.common.ForbiddenException;
import ru.ulstu.tracker.common.NotFoundException;
import ru.ulstu.tracker.projects.ProjectMember;
import ru.ulstu.tracker.projects.ProjectRole;
import ru.ulstu.tracker.projects.ProjectService;
import ru.ulstu.tracker.tasks.Task;
import ru.ulstu.tracker.tasks.TaskRepository;

/** Учёт затраченного времени по задачам. */
@Service
public class TimeEntryService {

    private final TimeEntryRepository timeRepository;
    private final TaskRepository taskRepository;
    private final ProjectService projectService;
    private final UserRepository userRepository;

    public TimeEntryService(TimeEntryRepository timeRepository, TaskRepository taskRepository,
            ProjectService projectService, UserRepository userRepository) {
        this.timeRepository = timeRepository;
        this.taskRepository = taskRepository;
        this.projectService = projectService;
        this.userRepository = userRepository;
    }

    @Transactional
    public TimeEntryResponse add(String email, Long taskId, TimeRequest request) {
        AppUser user = requireUser(email);
        Task task = requireTask(taskId);
        projectService.requireMembership(task.getProject().getId(), user.getId());
        LocalDate date = request.date() == null ? LocalDate.now() : request.date();
        String note = request.note() == null || request.note().isBlank() ? null : request.note().trim();
        TimeEntry saved = timeRepository.save(new TimeEntry(task, user, request.hours(), date, note));
        return TimeEntryResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public TimeSummaryResponse list(String email, Long taskId) {
        AppUser user = requireUser(email);
        Task task = requireTask(taskId);
        projectService.requireMembership(task.getProject().getId(), user.getId());
        List<TimeEntry> entries = timeRepository.findByTaskIdOrderByWorkDateDescIdDesc(taskId);
        BigDecimal total = entries.stream().map(TimeEntry::getHours).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new TimeSummaryResponse(entries.stream().map(TimeEntryResponse::from).toList(), total);
    }

    /** Запись может удалить её автор или администратор проекта. */
    @Transactional
    public void delete(String email, Long entryId) {
        AppUser user = requireUser(email);
        TimeEntry entry = timeRepository.findById(entryId)
                .orElseThrow(() -> new NotFoundException("Запись о времени не найдена"));
        ProjectMember member = projectService.requireMembership(entry.getTask().getProject().getId(), user.getId());
        boolean author = entry.getUser().getId().equals(user.getId());
        if (!author && member.getRole() != ProjectRole.ADMIN) {
            throw new ForbiddenException("Удалить запись может автор или администратор проекта");
        }
        timeRepository.delete(entry);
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
