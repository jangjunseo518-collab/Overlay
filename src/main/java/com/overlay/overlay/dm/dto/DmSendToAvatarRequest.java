package com.overlay.overlay.dm.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record DmSendToAvatarRequest(
    @NotNull(message = "메시지를 받을 캐릭터를 선택해주세요.")
    Long targetCharacterId,

    @NotBlank(message = "메시지 내용을 입력해주세요.")
    @Size(max = 1000, message = "메시지는 1000자 이하여야 합니다.")
    String content
) {}