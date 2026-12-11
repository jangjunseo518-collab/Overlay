package com.overlay.overlay.dm.dto.response;

public record DmQuoteResponse(
    String authorName,
    String content,
    String kind
) {}