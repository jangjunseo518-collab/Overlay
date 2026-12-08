package com.overlay.overlay.avatar.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BotNoteRequest(
    @NotBlank(message = "소개를 입력해주세요.")
    @Size(max = 200, message = "소개는 200자 이하여야 합니다.")
    String note,
    boolean publicAllowed
) {}