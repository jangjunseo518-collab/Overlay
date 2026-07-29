package com.overlay.overlay.post.dto;

import jakarta.validation.constraints.Size;

public record PostUpdateRequest(
    @Size(max = 1000, message = "게시글은 1000자 이내로 작성해주세요.")
    String content
) {

}
