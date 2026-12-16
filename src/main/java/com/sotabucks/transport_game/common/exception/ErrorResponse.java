package com.sotabucks.transport_game.common.exception;


import java.util.List;

/**
 * 오류 응답 본문
 * 서버는 문구가 아닌 키와 인자만 보낸다
 *
 * @param messageKey  메시지 키
 * @param args        메시지 인자
 */
public record ErrorResponse (String messageKey, List<Object> args) {

  /** 가변 인자로 응답을 만든다 */
  public static ErrorResponse of(String messageKey, Object... args) {
    return new ErrorResponse(messageKey, List.of(args));
  }
}
