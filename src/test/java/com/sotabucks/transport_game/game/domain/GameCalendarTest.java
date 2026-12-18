package com.sotabucks.transport_game.game.domain;

import com.sotabucks.transport_game.game.config.GamePropertiesFixture;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;
import java.time.Month;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

class GameCalendarTest {

  private final GameCalendar gameCalendar = new GameCalendar(GamePropertiesFixture.load());

  @Test
  @DisplayName("2026년 공휴일 수는 한국 22일, 일본 18일이다")
  void holidayCounts() {
    assertThat(countHolidays(Country.KR)).isEqualTo(22);
    assertThat(countHolidays(Country.JP)).isEqualTo(18);
  }

  @ParameterizedTest(name = "{0} {1} 공휴일={2}")
  @CsvSource({
      "KR, 2026-03-02, true",   // 삼일절 대체공휴일 (게임 시작일)
      "KR, 2026-07-17, true",   // 제헌절
      "KR, 2026-09-28, false",  // 추석 토요일은 대체공휴일 없음
      "JP, 2026-03-02, false",
      "JP, 2026-05-06, true",   // 振替休日
      "JP, 2026-09-22, true"    // 国民の休日
  })
  @DisplayName("국가별 공휴일을 판정한다")
  void isHoliday(Country country, LocalDate date, boolean expected) {
    assertThat(gameCalendar.isHoliday(country, date)).isEqualTo(expected);
  }

  @ParameterizedTest(name = "{0} {1} -> {2}, 계수 {3}")
  @CsvSource({
      "KR, 2026-03-03, WEEKDAY, 1.0",   // 평일(화)
      "KR, 2026-03-07, WEEKEND, 0.7",   // 토요일
      "KR, 2026-03-08, WEEKEND, 0.7",   // 일요일
      "KR, 2026-03-02, WEEKEND, 0.7",   // 평일 공휴일
      "KR, 2026-06-06, WEEKEND, 0.7",   // 토요일 공휴일
      "JP, 2026-03-02, WEEKDAY, 1.0"    // 같은 날도 국가가 다르면 평일
  })
  @DisplayName("요일 유형과 요일 계수를 판정한다")
  void dayTypeAndDemandFactor(Country country, LocalDate date, DayType expectedDayType, double expectedFactor) {
    assertThat(gameCalendar.getDayType(country, date)).isEqualTo(expectedDayType);
    assertThat(gameCalendar.getDemandFactor(country, date)).isEqualTo(expectedFactor);
  }

  /** 2026년 1월 1일부터 하루씩 세어 공휴일 수를 구한다 */
  private long countHolidays(Country country) {
    final LocalDate firstDay = LocalDate.of(2026, Month.JANUARY, 1);
    return firstDay.datesUntil(firstDay.plusYears(1))
        .filter(date -> gameCalendar.isHoliday(country, date)).count();
  }
}