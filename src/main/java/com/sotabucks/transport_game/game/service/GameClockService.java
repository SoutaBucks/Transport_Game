package com.sotabucks.transport_game.game.service;

import com.sotabucks.transport_game.game.config.GameProperties;
import com.sotabucks.transport_game.game.domain.DayType;
import com.sotabucks.transport_game.game.domain.GameCalendar;
import com.sotabucks.transport_game.game.domain.GameClock;
import com.sotabucks.transport_game.game.event.DateChangedEvent;
import com.sotabucks.transport_game.game.event.HourPassedEvent;
import com.sotabucks.transport_game.game.event.TickEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.cglib.core.Local;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * 게임 시계를 한 틱씩 진행하고, 틱,정시,날짜 반경 이벤트를 이 순서대로 발행한다
 * Tick Thread와 Request Thread가 함께 접근하므로 시계관련 접근은 synchronized로 묶는다
 */
@Service
@RequiredArgsConstructor
public class GameClockService {

  /**
   * 게임 시계
   */
  private final GameClock gameClock;

  /**
   * Tick 길이
   */
  private final GameProperties gameProperties;

  /**
   * 요일 유형 판정
   */
  private final GameCalendar gameCalendar;

  /**
   * 이벤트 발행기
   */
  private final ApplicationEventPublisher eventPublisher;

  /**
   * 시계를 한 Tick 진행하고 경게를 넘었으면 정시, 날짜변경 이벤트도 발행한다
   */
  public synchronized void advanceTick() {
    final LocalDateTime previous = gameClock.getCurrentDateTime();
    gameClock.advance(gameProperties.tickLength());
    final LocalDateTime current = gameClock.getCurrentDateTime();

    eventPublisher.publishEvent(new TickEvent(current));
    if (isHourChanged(previous, current))
      eventPublisher.publishEvent(new HourPassedEvent(current));
    if (isDateChanged(previous, current))
      eventPublisher.publishEvent(new DateChangedEvent(current.toLocalDate()));
  }

  /** 현재 게임 시각*/
  public synchronized LocalDateTime getCurrentDateTime() {
    return gameClock.getCurrentDateTime();
  }

  /** 오늘의 요일 유형 */
  public synchronized DayType getDayType() {
    return gameCalendar.getDayType(gameClock.getCountry(),
        gameClock.getCurrentDateTime().toLocalDate());
  }

  /** 오늘의 요일 계수 */
  public synchronized double getDemandFactor() {
    return gameCalendar.getDemandFactor(gameClock.getCountry(),
        gameClock.getCurrentDateTime().toLocalDate());
  }
  /**
   * 두 시각의 정시(시 단위 절삭)가 다른지 판정한다
   */
  private boolean isHourChanged(LocalDateTime previous, LocalDateTime current) {
    return !previous.truncatedTo(ChronoUnit.HOURS).equals(current.truncatedTo(ChronoUnit.HOURS));
  }

  /**
   * 두 시각의 날짜가 다른지 판정한다
   */
  private boolean isDateChanged(LocalDateTime previous, LocalDateTime current) {
    return !previous.toLocalDate().equals(current.toLocalDate());
  }

}
