package com.overlay.overlay.user.dto;

import jakarta.validation.constraints.NotBlank;

public record VerifyEmailRequest(
    @NotBlank
    String email,

    @NotBlank
    String code
) {}