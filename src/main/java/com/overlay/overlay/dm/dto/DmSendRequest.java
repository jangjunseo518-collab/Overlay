package com.overlay.overlay.dm.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DmSendRequest(
    @NotBlank(message = "메시지 내용을 입력해주세요.")
    @Size(max = 1000, message = "메시지는 1000자 이하여야 합니다.")
    String content,

    Long quoteCommentId,   // 댓글에서 이어가기일 때만 (없으면 null)

    Long quotePostId       // 피드에서 이어가기일 때만 (없으면 null, 위와 동시에 보내지 않는다)
) {}