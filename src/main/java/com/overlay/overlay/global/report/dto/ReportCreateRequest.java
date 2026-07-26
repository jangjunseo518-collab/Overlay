package com.overlay.overlay.global.report.dto;

import com.overlay.overlay.global.report.entity.ReportTargetType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReportCreateRequest(
    @NotNull
    ReportTargetType targetType,

    @NotNull
    Long targetId,

    @NotBlank
    @Size(max = 500, message = "신고 사유는 500자 이하여야 합니다.")
    String reason
) {}