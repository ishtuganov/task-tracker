package ru.ulstu.tracker.comments;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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

/** Задача 14: комментарии к задачам. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CommentServiceTest {

    @Mock
    private CommentRepository commentRepository;

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private ProjectService projectService;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CommentService commentService;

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
        when(commentRepository.save(any(Comment.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void add_savesTrimmedCommentWithAuthor() {
        CommentResponse response = commentService.add("ivan@example.com", 7L, new CommentRequest("  Готово  "));

        assertEquals("Готово", response.body());
        assertEquals("Иван", response.authorName());
    }

    @Test
    void list_returnsCommentsOfTask() {
        when(commentRepository.findByTaskIdOrderByIdAsc(7L))
                .thenReturn(List.of(new Comment(task, ivan, "Первый"), new Comment(task, anna, "Второй")));

        List<CommentResponse> result = commentService.list("ivan@example.com", 7L);

        assertEquals(2, result.size());
        assertEquals("Второй", result.get(1).body());
    }

    @Test
    void delete_byAuthor_removesComment() {
        Comment comment = new Comment(task, ivan, "Мой");
        when(commentRepository.findById(3L)).thenReturn(Optional.of(comment));
        when(projectService.requireMembership(10L, 1L)).thenReturn(new ProjectMember(project, ivan, ProjectRole.MEMBER));

        commentService.delete("ivan@example.com", 3L);

        verify(commentRepository).delete(comment);
    }

    @Test
    void delete_byOtherRegularMember_isForbidden() {
        Comment comment = new Comment(task, ivan, "Чужой");
        when(commentRepository.findById(3L)).thenReturn(Optional.of(comment));
        when(projectService.requireMembership(10L, 2L)).thenReturn(new ProjectMember(project, anna, ProjectRole.MEMBER));

        assertThrows(ForbiddenException.class, () -> commentService.delete("anna@example.com", 3L));

        verify(commentRepository, never()).delete(any(Comment.class));
    }

    @Test
    void delete_byProjectAdmin_removesForeignComment() {
        Comment comment = new Comment(task, anna, "Лишнее");
        when(commentRepository.findById(3L)).thenReturn(Optional.of(comment));
        when(projectService.requireMembership(10L, 1L)).thenReturn(new ProjectMember(project, ivan, ProjectRole.ADMIN));

        commentService.delete("ivan@example.com", 3L);

        verify(commentRepository).delete(comment);
    }
}
