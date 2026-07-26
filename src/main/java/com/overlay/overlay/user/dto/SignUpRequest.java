package com.overlay.overlay.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SignUpRequest(
    @Email
    @NotBlank
    @Size(max = 100, message = "email은 100자 이하여야 합니다.")
    String email,

    @NotBlank
    @Pattern(
        regexp = "^(?=.*[A-Za-z])(?=.*\\d)(?=.*[@$!%*#?&])[A-Za-z\\d@$!%*#?&]{8,}$",
        message = "비밀번호는 영문, 숫자, 특수문자를 포함해 8자 이상이어야 합니다."
    )
    String password,

    @NotBlank
    @Size(min = 1, max = 30, message = "닉네임은 1~30자여야 합니다.")
    String nickname
) {}
