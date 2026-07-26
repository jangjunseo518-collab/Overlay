package com.overlay.overlay.world.dto.response;

import java.util.List;

public record WorldListResponse(
    List<WorldResponse> worlds,
    long totalCount,
    int page
) {
}
