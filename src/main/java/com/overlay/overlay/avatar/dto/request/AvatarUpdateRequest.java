package com.overlay.overlay.avatar.dto.request;

import jakarta.validation.constraints.Size;

public record AvatarUpdateRequest(
    @Size(min = 1, max = 30, message = "아바타의 이름은 1자 이상 30자 이하여야 합니다.")
    String name,
    @Size(max = 300, message = "아바타 소개글은 300자 이하여야 합니다.")
    String bio
) {

}
