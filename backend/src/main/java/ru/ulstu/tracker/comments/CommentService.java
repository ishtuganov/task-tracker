package ru.ulstu.tracker.comments;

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

/** Комментарии к задачам. */
@Service
public class CommentService {

    private final CommentRepository commentRepository;
    private final TaskRepository taskRepository;
    private final ProjectService projectService;
    private final UserRepository userRepository;

    public CommentService(CommentRepository commentRepository, TaskRepository taskRepository,
            ProjectService projectService, UserRepository userRepository) {
        this.commentRepository = commentRepository;
        this.taskRepository = taskRepository;
        this.projectService = projectService;
        this.userRepository = userRepository;
    }

    @Transactional
    public CommentResponse add(String email, Long taskId, CommentRequest request) {
        AppUser user = requireUser(email);
        Task task = requireTask(taskId);
        projectService.requireMembership(task.getProject().getId(), user.getId());
        Comment saved = commentRepository.save(new Comment(task, user, request.body().trim()));
        return CommentResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<CommentResponse> list(String email, Long taskId) {
        AppUser user = requireUser(email);
        Task task = requireTask(taskId);
        projectService.requireMembership(task.getProject().getId(), user.getId());
        return commentRepository.findByTaskIdOrderByIdAsc(taskId).stream().map(CommentResponse::from).toList();
    }

    /** Комментарий может удалить его автор или администратор проекта. */
    @Transactional
    public void delete(String email, Long commentId) {
        AppUser user = requireUser(email);
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new NotFoundException("Комментарий не найден"));
        ProjectMember member = projectService.requireMembership(comment.getTask().getProject().getId(), user.getId());
        boolean author = comment.getAuthor().getId().equals(user.getId());
        if (!author && member.getRole() != ProjectRole.ADMIN) {
            throw new ForbiddenException("Удалить комментарий может автор или администратор проекта");
        }
        commentRepository.delete(comment);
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
