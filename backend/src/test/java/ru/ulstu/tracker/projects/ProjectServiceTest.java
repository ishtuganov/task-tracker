package ru.ulstu.tracker.projects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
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

@ExtendWith(MockitoExtension.class)
@Disabled
class ProjectServiceTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private ProjectMemberRepository memberRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ProjectService projectService;

    private AppUser user;

    @BeforeEach
    void setUp() {
        user = new AppUser("ivan@example.com", "Иван", "HASH");
        ReflectionTestUtils.setField(user, "id", 1L);
    }

    @Test
    void create_makesCreatorProjectAdmin() {
        when(userRepository.findByEmail("ivan@example.com")).thenReturn(Optional.of(user));
        when(projectRepository.save(any(Project.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProjectResponse response = projectService.create("ivan@example.com", new ProjectRequest(" Курсовой ", " "));

        ArgumentCaptor<ProjectMember> captor = ArgumentCaptor.forClass(ProjectMember.class);
        verify(memberRepository).save(captor.capture());
        assertEquals(ProjectRole.ADMIN, captor.getValue().getRole());
        assertEquals(user, captor.getValue().getUser());
        assertEquals("Курсовой", response.name());
        assertEquals(ProjectRole.ADMIN, response.role());
    }

    @Test
    void requireMembership_userIsNotMember_throwsForbidden() {
        when(projectRepository.existsById(10L)).thenReturn(true);
        when(memberRepository.findByProjectIdAndUserId(10L, 1L)).thenReturn(Optional.empty());

        assertThrows(ForbiddenException.class, () -> projectService.requireMembership(10L, 1L));
    }

    @Test
    void requireMembership_unknownProject_throwsNotFound() {
        when(projectRepository.existsById(99L)).thenReturn(false);

        assertThrows(NotFoundException.class, () -> projectService.requireMembership(99L, 1L));
    }

    @Test
    void list_returnsOnlyProjectsOfUser() {
        Project project = new Project("Курсовой", null, user);
        ReflectionTestUtils.setField(project, "id", 5L);
        when(userRepository.findByEmail("ivan@example.com")).thenReturn(Optional.of(user));
        when(memberRepository.findByUserIdOrderByProjectIdDesc(1L))
                .thenReturn(List.of(new ProjectMember(project, user, ProjectRole.MEMBER)));

        List<ProjectResponse> result = projectService.list("ivan@example.com");

        assertEquals(1, result.size());
        assertEquals(5L, result.get(0).id());
        assertEquals(ProjectRole.MEMBER, result.get(0).role());
    }
}
