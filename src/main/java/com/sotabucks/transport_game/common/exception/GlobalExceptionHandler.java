package com.sotabucks.transport_game.common.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Controller에서 던진 예외를 메시지 키 + 인자 형태의 ErrorResponse로 바꾼다
 */
@RestControllerAdvice
public class GlobalExceptionHandler {
  /** @Valid 검증 실패 메시지 키, 인자 : 잘못된 필드 이름 */
  private static final String VALIDATION_ERROR_KEY = "error.validation";

  /** 게임 규칙 위반 -> 400 */
  @ExceptionHandler(GameException.class)
  @ResponseStatus(HttpStatus.BAD_REQUEST)
  public ErrorResponse handleGameException(GameException exception) {
    return ErrorResponse.of(exception.getMessage(), exception.getArgs());
  }

  /** 요청 본문 검증 실패 -> 400, 첫 번째로 잘못된 필드 이름을 인자로 담는다 */
  @ExceptionHandler(MethodArgumentNotValidException.class)
  @ResponseStatus(HttpStatus.BAD_REQUEST)
  public ErrorResponse handleValidationException(MethodArgumentNotValidException exception) {
    final String invalidField = exception.getBindingResult().getFieldErrors().getFirst().getField();
    return ErrorResponse.of(VALIDATION_ERROR_KEY, invalidField);
  }
}
