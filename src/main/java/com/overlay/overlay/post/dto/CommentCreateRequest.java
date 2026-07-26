package com.overlay.overlay.post.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CommentCreateRequest(
    Long parentCommentId,

    @NotBlank
    @Size(max = 500, message = "댓글은 500자 이하여야 합니다.")
    String content
) {}