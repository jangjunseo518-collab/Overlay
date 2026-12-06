package com.overlay.overlay.world.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record WorldUpdateRequest(
    @Pattern(regexp = ".*\\S.*", message = "세계관 이름을 입력해주세요.")
    @Size(max = 50, message = "세계관 이름은 50자 이하여야 합니다.")
    String name,

    @Pattern(regexp = ".*\\S.*", message = "세계관 설명을 입력해주세요.")
    @Size(max = 1000, message = "설명은 1000자 이하여야 합니다.")
    String description,

    @Size(max = 30, message = "장르는 30자 이하여야 합니다.")
    String genre
) {

}
