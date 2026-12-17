package ru.ulstu.tracker.projects;

public record ProjectResponse(Long id, String name, String description, ProjectRole role) {

    public static ProjectResponse from(Project project, ProjectRole role) {
        return new ProjectResponse(project.getId(), project.getName(), project.getDescription(), role);
    }
}
