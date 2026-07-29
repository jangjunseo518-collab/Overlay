package com.overlay.overlay.global.exception;

import java.time.LocalDateTime;

public record ErrorResponse(
    LocalDateTime timestamp,
    int status,
    String error,
    String code,
    String message
) {
  public static ErrorResponse from(ErrorCode errorCode) {
    return new ErrorResponse(
        LocalDateTime.now(),
        errorCode.getStatus().value(),
        errorCode.getStatus().name(),
        errorCode.name(),
        errorCode.getMessage()
    );
  }
}