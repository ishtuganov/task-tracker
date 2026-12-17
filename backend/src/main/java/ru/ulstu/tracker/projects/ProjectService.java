package ru.ulstu.tracker.projects;

import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.ulstu.tracker.auth.AppUser;
import ru.ulstu.tracker.auth.UserRepository;
import ru.ulstu.tracker.common.ConflictException;
import ru.ulstu.tracker.common.ForbiddenException;
import ru.ulstu.tracker.common.NotFoundException;

/** Проекты, участники и проверка прав пользователя в проекте. */
@Service
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository memberRepository;
    private final UserRepository userRepository;

    public ProjectService(ProjectRepository projectRepository, ProjectMemberRepository memberRepository,
            UserRepository userRepository) {
        this.projectRepository = projectRepository;
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ProjectResponse create(String email, ProjectRequest request) {
        AppUser user = requireUser(email);
        Project project = projectRepository.save(
                new Project(request.name().trim(), cleanDescription(request.description()), user));
        memberRepository.save(new ProjectMember(project, user, ProjectRole.ADMIN));
        return ProjectResponse.from(project, ProjectRole.ADMIN);
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> list(String email) {
        AppUser user = requireUser(email);
        return memberRepository.findByUserIdOrderByProjectIdDesc(user.getId()).stream()
                .map(member -> ProjectResponse.from(member.getProject(), member.getRole()))
                .toList();
    }

    @Transactional(readOnly = true)
    public ProjectResponse get(String email, Long projectId) {
        AppUser user = requireUser(email);
        ProjectMember member = requireMembership(projectId, user.getId());
        return ProjectResponse.from(member.getProject(), member.getRole());
    }

    @Transactional
    public ProjectResponse update(String email, Long projectId, ProjectRequest request) {
        AppUser user = requireUser(email);
        ProjectMember admin = requireAdmin(projectId, user.getId());
        Project project = admin.getProject();
        project.update(request.name().trim(), cleanDescription(request.description()));
        projectRepository.save(project);
        return ProjectResponse.from(project, admin.getRole());
    }

    @Transactional
    public void delete(String email, Long projectId) {
        AppUser user = requireUser(email);
        requireAdmin(projectId, user.getId());
        projectRepository.deleteById(projectId);
    }

    @Transactional(readOnly = true)
    public List<MemberResponse> listMembers(String email, Long projectId) {
        AppUser user = requireUser(email);
        requireMembership(projectId, user.getId());
        return memberRepository.findByProjectIdOrderByIdAsc(projectId).stream()
                .map(MemberResponse::from)
                .toList();
    }

    @Transactional
    public MemberResponse addMember(String email, Long projectId, AddMemberRequest request) {
        AppUser user = requireUser(email);
        ProjectMember admin = requireAdmin(projectId, user.getId());
        AppUser target = userRepository.findByEmail(request.email().trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new NotFoundException("Пользователь с таким email не найден"));
        if (memberRepository.findByProjectIdAndUserId(projectId, target.getId()).isPresent()) {
            throw new ConflictException("Пользователь уже участвует в проекте");
        }
        ProjectMember saved = memberRepository.save(new ProjectMember(admin.getProject(), target, request.role()));
        return MemberResponse.from(saved);
    }

    @Transactional
    public MemberResponse changeRole(String email, Long projectId, Long userId, ProjectRole role) {
        AppUser user = requireUser(email);
        requireAdmin(projectId, user.getId());
        ProjectMember target = requireTarget(projectId, userId);
        if (target.getRole() == ProjectRole.ADMIN && role != ProjectRole.ADMIN) {
            ensureAnotherAdminExists(projectId);
        }
        target.changeRole(role);
        memberRepository.save(target);
        return MemberResponse.from(target);
    }

    @Transactional
    public void removeMember(String email, Long projectId, Long userId) {
        AppUser user = requireUser(email);
        requireAdmin(projectId, user.getId());
        ProjectMember target = requireTarget(projectId, userId);
        if (target.getRole() == ProjectRole.ADMIN) {
            ensureAnotherAdminExists(projectId);
        }
        memberRepository.delete(target);
    }

    /** Возвращает участие пользователя в проекте или бросает 404 (нет проекта) / 403 (не участник). */
    @Transactional(readOnly = true)
    public ProjectMember requireMembership(Long projectId, Long userId) {
        if (!projectRepository.existsById(projectId)) {
            throw new NotFoundException("Проект не найден");
        }
        return memberRepository.findByProjectIdAndUserId(projectId, userId)
                .orElseThrow(() -> new ForbiddenException("Нет доступа к проекту"));
    }

    /** То же, что requireMembership, но дополнительно требует роль администратора проекта. */
    @Transactional(readOnly = true)
    public ProjectMember requireAdmin(Long projectId, Long userId) {
        ProjectMember member = requireMembership(projectId, userId);
        if (member.getRole() != ProjectRole.ADMIN) {
            throw new ForbiddenException("Действие доступно только администратору проекта");
        }
        return member;
    }

    @Transactional(readOnly = true)
    public boolean isMember(Long projectId, Long userId) {
        return memberRepository.findByProjectIdAndUserId(projectId, userId).isPresent();
    }

    private ProjectMember requireTarget(Long projectId, Long userId) {
        return memberRepository.findByProjectIdAndUserId(projectId, userId)
                .orElseThrow(() -> new NotFoundException("Участник не найден"));
    }

    private void ensureAnotherAdminExists(Long projectId) {
        if (memberRepository.countByProjectIdAndRole(projectId, ProjectRole.ADMIN) <= 1) {
            throw new ConflictException("В проекте должен остаться хотя бы один администратор");
        }
    }

    private String cleanDescription(String description) {
        return description == null || description.isBlank() ? null : description.trim();
    }

    private AppUser requireUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
    }
}
