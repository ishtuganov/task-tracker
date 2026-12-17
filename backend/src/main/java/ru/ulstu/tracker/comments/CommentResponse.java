package ru.ulstu.tracker.comments;

import java.time.LocalDateTime;

public record CommentResponse(Long id, Long authorId, String authorName, String body, LocalDateTime createdAt) {

    public static CommentResponse from(Comment comment) {
        return new CommentResponse(comment.getId(), comment.getAuthor().getId(), comment.getAuthor().getName(),
                comment.getBody(), comment.getCreatedAt());
    }
}
