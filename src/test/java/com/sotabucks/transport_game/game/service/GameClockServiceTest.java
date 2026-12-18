package com.sotabucks.transport_game.game.service;

import com.sotabucks.transport_game.game.config.GameProperties;
import com.sotabucks.transport_game.game.config.GamePropertiesFixture;
import com.sotabucks.transport_game.game.domain.GameCalendar;
import com.sotabucks.transport_game.game.domain.GameClock;
import com.sotabucks.transport_game.game.event.DateChangedEvent;
import com.sotabucks.transport_game.game.event.HourPassedEvent;
import com.sotabucks.transport_game.game.event.TickEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class GameClockServiceTest {
  /** 하루의 틱 수 = 86,400초 / 10초 */
  private static final int TICKS_PER_DAY = 8_640;

  private final GameProperties gameProperties = GamePropertiesFixture.load();
  private final List<Object> publishedEvents = new ArrayList<>();
  private final GameClockService gameClockService = new GameClockService(
      new GameClock(gameProperties.startDate(), gameProperties.defaultCountry()), gameProperties,
      new GameCalendar(gameProperties), publishedEvents::add);

  @Test
  @DisplayName("한 Tick의 게임 시간 10초를 진행하고 Tick 이벤트만 발행한다")
  void oneTickAdvanceTenSeconds() {
    gameClockService.advanceTick();

    assertThat(gameClockService.getCurrentDateTime()).isEqualTo(LocalDateTime.of(2026, Month.MARCH, 2, 0, 0,10));
    assertThat(publishedEvents).containsExactly(new TickEvent(LocalDateTime.of(2026, Month.MARCH, 2, 0, 0,10)));
  }

  @Test
  @DisplayName("하루를 진행하면 정시 이벤트 24번, 날짜 변경 이벤트 1번이 발행된다")
  void oneDayPublishesHourlyAndDateEvents() {
    advanceTicks(TICKS_PER_DAY);

    assertThat(gameClockService.getCurrentDateTime()).isEqualTo(LocalDateTime.of(2026, Month.MARCH, 3, 0, 0, 0));
    assertThat(publishedEvents).filteredOn(HourPassedEvent.class::isInstance).hasSize(24);
    assertThat(publishedEvents)
        .filteredOn(DateChangedEvent.class::isInstance)
        .containsExactly(LocalDate.of(2026, Month.MARCH, 3));
  }

  @Test
  @DisplayName("자정 Tick에서는 Tick -> 정시 -> 날짜 변경 순으로 발행된다 ")
  void midnightTickEventOrder() {
    advanceTicks(TICKS_PER_DAY);

    final List<Object> lastTickEvent = publishedEvents.subList(publishedEvents.size() - 3, publishedEvents.size());
    final LocalDateTime midnight = LocalDateTime.of(2026, Month.MARCH, 3, 0, 0);
    assertThat(lastTickEvent)
        .containsExactly(new TickEvent(midnight), new HourPassedEvent(midnight), new DateChangedEvent(midnight.toLocalDate()));
  }

  /** count번 Tick을 진행한다 */
  private void advanceTicks(int count) {
    for (int tick = 0; tick < count; tick++)
      gameClockService.advanceTick();
  }
}