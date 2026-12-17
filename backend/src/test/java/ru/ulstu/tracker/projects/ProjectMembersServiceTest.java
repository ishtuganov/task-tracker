package ru.ulstu.tracker.projects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import ru.ulstu.tracker.common.ConflictException;
import ru.ulstu.tracker.common.ForbiddenException;
import ru.ulstu.tracker.common.NotFoundException;

/** Задачи 6 и 7: редактирование и удаление проекта, участники и роли. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ProjectMembersServiceTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private ProjectMemberRepository memberRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ProjectService projectService;

    private AppUser ivan;
    private AppUser anna;
    private Project project;
    private ProjectMember ivanMember;
    private ProjectMember annaMember;

    @BeforeEach
    void setUp() {
        ivan = new AppUser("ivan@example.com", "Иван", "HASH");
        ReflectionTestUtils.setField(ivan, "id", 1L);
        anna = new AppUser("anna@example.com", "Анна", "HASH");
        ReflectionTestUtils.setField(anna, "id", 2L);
        project = new Project("Курсовой", null, ivan);
        ReflectionTestUtils.setField(project, "id", 10L);
        ivanMember = new ProjectMember(project, ivan, ProjectRole.ADMIN);
        annaMember = new ProjectMember(project, anna, ProjectRole.MEMBER);
        when(userRepository.findByEmail("ivan@example.com")).thenReturn(Optional.of(ivan));
        when(userRepository.findByEmail("anna@example.com")).thenReturn(Optional.of(anna));
        when(projectRepository.existsById(10L)).thenReturn(true);
        when(memberRepository.findByProjectIdAndUserId(10L, 1L)).thenReturn(Optional.of(ivanMember));
        when(memberRepository.save(any(ProjectMember.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void addMember_byAdmin_addsUserWithGivenRole() {
        when(memberRepository.findByProjectIdAndUserId(10L, 2L)).thenReturn(Optional.empty());

        MemberResponse response = projectService.addMember("ivan@example.com", 10L,
                new AddMemberRequest(" Anna@Example.com ", ProjectRole.MEMBER));

        assertEquals(ProjectRole.MEMBER, response.role());
        assertEquals("Анна", response.name());
    }

    @Test
    void addMember_unknownEmail_throwsNotFound() {
        when(userRepository.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> projectService.addMember("ivan@example.com", 10L,
                new AddMemberRequest("nobody@example.com", ProjectRole.MEMBER)));
    }

    @Test
    void addMember_alreadyInProject_throwsConflict() {
        when(memberRepository.findByProjectIdAndUserId(10L, 2L)).thenReturn(Optional.of(annaMember));

        assertThrows(ConflictException.class, () -> projectService.addMember("ivan@example.com", 10L,
                new AddMemberRequest("anna@example.com", ProjectRole.MEMBER)));
    }

    @Test
    void addMember_byRegularMember_isForbidden() {
        when(memberRepository.findByProjectIdAndUserId(10L, 2L)).thenReturn(Optional.of(annaMember));

        assertThrows(ForbiddenException.class, () -> projectService.addMember("anna@example.com", 10L,
                new AddMemberRequest("ivan@example.com", ProjectRole.MEMBER)));
    }

    @Test
    void changeRole_lastAdminCannotBeDemoted() {
        when(memberRepository.countByProjectIdAndRole(10L, ProjectRole.ADMIN)).thenReturn(1L);

        assertThrows(ConflictException.class,
                () -> projectService.changeRole("ivan@example.com", 10L, 1L, ProjectRole.MEMBER));
    }

    @Test
    void changeRole_promotesMemberToAdmin() {
        when(memberRepository.findByProjectIdAndUserId(10L, 2L)).thenReturn(Optional.of(annaMember));

        MemberResponse response = projectService.changeRole("ivan@example.com", 10L, 2L, ProjectRole.ADMIN);

        assertEquals(ProjectRole.ADMIN, response.role());
    }

    @Test
    void removeMember_regularMember_isRemoved() {
        when(memberRepository.findByProjectIdAndUserId(10L, 2L)).thenReturn(Optional.of(annaMember));

        projectService.removeMember("ivan@example.com", 10L, 2L);

        verify(memberRepository).delete(annaMember);
    }

    @Test
    void removeMember_lastAdmin_throwsConflict() {
        when(memberRepository.countByProjectIdAndRole(10L, ProjectRole.ADMIN)).thenReturn(1L);

        assertThrows(ConflictException.class, () -> projectService.removeMember("ivan@example.com", 10L, 1L));

        verify(memberRepository, never()).delete(any(ProjectMember.class));
    }

    @Test
    void update_byAdmin_changesNameAndDescription() {
        ProjectResponse response = projectService.update("ivan@example.com", 10L,
                new ProjectRequest(" Новое имя ", " "));

        assertEquals("Новое имя", response.name());
        assertEquals(null, response.description());
    }

    @Test
    void update_byRegularMember_isForbidden() {
        when(memberRepository.findByProjectIdAndUserId(10L, 2L)).thenReturn(Optional.of(annaMember));

        assertThrows(ForbiddenException.class,
                () -> projectService.update("anna@example.com", 10L, new ProjectRequest("Имя", null)));
    }

    @Test
    void delete_byAdmin_deletesProject() {
        projectService.delete("ivan@example.com", 10L);

        verify(projectRepository).deleteById(10L);
    }

    @Test
    void delete_byRegularMember_isForbidden() {
        when(memberRepository.findByProjectIdAndUserId(10L, 2L)).thenReturn(Optional.of(annaMember));

        assertThrows(ForbiddenException.class, () -> projectService.delete("anna@example.com", 10L));

        verify(projectRepository, never()).deleteById(10L);
    }
}
