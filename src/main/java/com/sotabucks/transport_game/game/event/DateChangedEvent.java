package com.sotabucks.transport_game.game.event;

import java.time.LocalDate;

/**
 * 00시에 날짜가 바뀔 때 발행한다. Listener는 @Order에 아래 상수를 붙여 상환 -> 자동 저장 순서를 지킨다
 *
 * @Param newDate 새 날짜
 */
public record DateChangedEvent(LocalDate newDate) {

  /** 대출 상환 Listener 순서 (먼저) */
  public static final int LOAN_REPAYMENT_ORDER = 100;

  /** 자동 저장 Listener 순서 (마지막) */
  public static final int AUTO_SAVE_ORDER = 1000;
}
