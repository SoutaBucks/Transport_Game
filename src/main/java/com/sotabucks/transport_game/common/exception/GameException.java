package com.sotabucks.transport_game.common.exception;

import lombok.Getter;

/**
 * 게임 규칙 위반을 알리는 예외.
 * 문구 대신 메시지 키와 인자를 담고, FrontEnd가 선택한 언어로 문구를 담는다
 * */
@Getter
public class GameException extends RuntimeException {

  /** messages_*.properties의 키 */
  private final String messageKey;

  /** 메시지의 {0}, {1} ... 자리에 들어갈 인자 */
  private final Object[] args;

  /** 메시지 키와 인자로 예외를 만든다. */
  public GameException(String messageKey, Object... args) {
    super(messageKey);
    this.messageKey = messageKey;
    this.args = args;
  }
}
