package com.overlay.overlay.post.dto;

import jakarta.validation.constraints.Size;

public record PostUpdateRequest(
    @Size(max = 1000)
    String content
) {

}
