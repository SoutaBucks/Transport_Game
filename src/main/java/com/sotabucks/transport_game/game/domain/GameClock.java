package com.sotabucks.transport_game.game.domain;

import lombok.Getter;
import org.springframework.util.Assert;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 게임 시각.
 * 시작 연도의 달력을 반복하므로 12/31 다음날은 같은 연도의 1/1이다
 * */
@Getter
public class GameClock {

  /** 공휴일 달력을 고를 국가 */
  private final Country country;

  /** 반복하는 달력 연도 (2026) */
  private final int calendarYear;

  /** 현재 게임 시각 */
  private LocalDateTime currentDateTime;

  /** StratDate 00:00에서 시작하는 시계를 만든다 */
  public GameClock (LocalDate startDate, Country country) {
    Assert.isTrue(!startDate.isLeapYear(), "반복 달력은 윤년이 아니어야 한다 (2/29가 없는 해)");
    this.country = country;
    this.calendarYear = startDate.getYear();
    this.currentDateTime = startDate.atStartOfDay();
  }

  /** elapsed만큼 시계를 진행한다. 연도를 넘으면 같은 달력 연도로 되돌린다. */
  public void advance(Duration elapsed) {
    currentDateTime = currentDateTime.plus(elapsed).withYear(calendarYear);
  }
}

