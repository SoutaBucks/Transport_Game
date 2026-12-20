package com.sotabucks.transport_game.game.service;

import com.sotabucks.transport_game.game.config.GamePropertiesFixture;
import com.sotabucks.transport_game.game.domain.GameSpeed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.junit.jupiter.api.Assertions.*;

class GameLoopServiceTest {

  private final GameLoopService gameLoopService =
      new GameLoopService(null, null, GamePropertiesFixture.load());

  @Test
  @DisplayName("틱 주기는 게임 1분의 현실 시간을 6틱으로 나눈 값이다 (보통 3.5초, 빠름 0.8초)")
  void realTickInterval() {
    final Duration normalTickInterval = Duration.ofMillis(3500).dividedBy(6);
    final Duration fastTickInterval = Duration.ofMillis(800).dividedBy(6);
    assertThat(gameLoopService.getRealTickInterval(GameSpeed.NORMAL)).isEqualTo(normalTickInterval);
    assertThat(gameLoopService.getRealTickInterval(GameSpeed.FAST)).isEqualTo(fastTickInterval);
  }

  @Test
  @DisplayName("서버 시작 시 속도는 정지다")
  void startsPaused() {
    assertThat(gameLoopService.getSpeed()).isEqualTo(GameSpeed.PAUSED);
  }
}