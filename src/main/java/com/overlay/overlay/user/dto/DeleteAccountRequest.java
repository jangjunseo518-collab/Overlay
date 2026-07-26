package com.overlay.overlay.user.dto;

import jakarta.validation.constraints.NotBlank;

public record DeleteAccountRequest(
    @NotBlank
    String password
) {}