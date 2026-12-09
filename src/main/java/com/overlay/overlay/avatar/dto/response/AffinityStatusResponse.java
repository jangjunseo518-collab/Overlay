package com.overlay.overlay.avatar.dto.response;

import com.overlay.overlay.avatar.entity.AffinityLevel;

public record AffinityStatusResponse(
    AffinityLevel level,
    double progress)
{}
