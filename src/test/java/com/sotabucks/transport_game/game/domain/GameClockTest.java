package com.sotabucks.transport_game.game.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

class GameClockTest {

  @Test
  @DisplayName("시작 날짜 00:00에서 시작한다")
  void startsAtMidnightOfStartDate() {
    final GameClock gameClock = new GameClock(LocalDate.of(2026, 3, 2), Country.KR);

    assertThat(gameClock.getCurrentDateTime()).isEqualTo(LocalDateTime.of(2026, 3, 2, 0, 0));
  }

  @Test
  @DisplayName("12/31 다음 날은 같은 연도의 1/1이다")
  void wrapsToJanuaryFirstOfSameYear() {
    final GameClock gameClock = new GameClock(LocalDate.of(2026, 12, 31), Country.KR);
    final Duration untilLastTick = Duration.ofDays(1).minusSeconds(10);
    gameClock.advance(untilLastTick);
    gameClock.advance(Duration.ofSeconds(10));

    assertThat(gameClock.getCurrentDateTime()).isEqualTo(LocalDateTime.of(2026, 1, 1, 0,0));
  }
}