package com.sotabucks.transport_game.game.domain;

import com.sotabucks.transport_game.game.config.GameProperties;
import com.sotabucks.transport_game.game.config.GameProperties.DemandFactor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Set;

/**
 * 국가별 공휴일 달력으로 요일 유형과 요일 계수를 판정한다
 *
 */
@Component
@RequiredArgsConstructor
public class GameCalendar {

  /**
   * 공휴일 표와 요일 계수
   */
  private final GameProperties gameProperties;

  /**
   * date가 country의 공휴일인지 판정한다
   */
  public boolean isHoliday(Country country, LocalDate date) {
    final Set<LocalDate> holidays = gameProperties.holidays().getOrDefault(country, Set.of());
    return holidays.contains(date);
  }

  /**
   * 토요일 일요일이나 공휴일인지 판정한다
   */
  private boolean isDayOff(Country country, LocalDate date) {
    final DayOfWeek dayOfWeek = date.getDayOfWeek();
    final boolean isWeekend = (dayOfWeek == DayOfWeek.SATURDAY) || (dayOfWeek == DayOfWeek.SUNDAY);
    return isWeekend || isHoliday(country, date);
  }

  /**
   * 쉬는 날이면 WEEKEND, 나머지는 WEEKDAY
   */
  public DayType getDayType(Country country, LocalDate date) {
    return isDayOff(country, date) ? DayType.WEEKEND : DayType.WEEKDAY;
  }

  /**
   * 요일 계수: 쉬는 날이면 holiday, 아니면 weekday
   */
  public double getDemandFactor(Country country, LocalDate date) {
    final DemandFactor demandFactor = gameProperties.demandFactor();
    return isDayOff(country, date) ? demandFactor.holiday() : demandFactor.weekday();
  }
}
