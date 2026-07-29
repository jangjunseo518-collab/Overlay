package com.overlay.overlay.global.exception;

import java.time.LocalDateTime;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice// 모든 컨트롤러의 예외는 이곳에서 가로챈다.(예외 시 try-catch를 쓰지 않아도 이곳으로 옴)
@Slf4j
public class GlobalExceptionHandler {

  @ExceptionHandler(CustomException.class)//CustomException이 발생하면 이 메서드가 처리한다.
  public ResponseEntity<ErrorResponse> handleCustomException(CustomException e){
    ErrorCode errorCode = e.getErrorCode();

    log.warn("[{}] {}", errorCode.name(), errorCode.getMessage());

    return ResponseEntity
        .status(errorCode.getStatus())
        .body(ErrorResponse.from(errorCode));//Error 응답 본문 만들어서 반환
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ErrorResponse> handleValidationException(MethodArgumentNotValidException e) {
    String message = e.getBindingResult().getFieldErrors().stream()
        .findFirst()
        .map(error -> error.getDefaultMessage())
        .orElse("입력값이 올바르지 않습니다.");

    log.warn("[VALIDATION_ERROR] {}", message);

    ErrorResponse response = new ErrorResponse(
        LocalDateTime.now(),
        HttpStatus.BAD_REQUEST.value(),
        HttpStatus.BAD_REQUEST.name(),
        "VALIDATION_ERROR",
        message
    );

    return ResponseEntity
        .status(HttpStatus.BAD_REQUEST)
        .body(response);
  }
  @ExceptionHandler(Exception.class)
  public ResponseEntity<ErrorResponse> handleException(Exception e) {
    log.error("예상치 못한 예외 발생", e);  // 스택트레이스까지 전부 로그에 남김

    ErrorCode errorCode = ErrorCode.INTERNAL_SERVER_ERROR;
    return ResponseEntity
        .status(errorCode.getStatus())
        .body(ErrorResponse.from(errorCode));

  }

}