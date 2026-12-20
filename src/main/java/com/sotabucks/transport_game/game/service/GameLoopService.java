package com.sotabucks.transport_game.game.service;

import com.sotabucks.transport_game.game.config.GameProperties;
import com.sotabucks.transport_game.game.domain.GameSpeed;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Service;
import org.springframework.util.Assert;

import java.time.Duration;
import java.util.concurrent.ScheduledFuture;

/**
 * 게임 속도에 맞춰 현실 시간 주기로 틱을 실행한다. 서버 시작 시에는 정지 상태다.
 * */
@Service
@RequiredArgsConstructor
public class GameLoopService {

  /** 게임 1분 */
  private static final Duration GAME_MINUTE = Duration.ofMinutes(1);

  /** 틱을 진행할 대상 */
  private final GameClockService gameClockService;

  /** 틱 반복 실행기 */
  private final TaskScheduler taskScheduler;

  /** 속도별 현실 시간과 틱 길이 */
  private final GameProperties gameProperties;

  /** 현재 속도 */
  @Getter
  private volatile GameSpeed speed = GameSpeed.PAUSED;

  /** 실행 중인 틱 반복 작업. 정지 상태면 null */
  private ScheduledFuture<?> tickTask;

  /** 속도를 바꾸고 새 주기로 틱 반복을 다시 건다. PAUSED면 틱을 멈춘다. */
  public synchronized void setSpeed(GameSpeed newSpeed) {
    stopTicking();
    speed = newSpeed;
    if (newSpeed == GameSpeed.PAUSED)
      return;
    tickTask = taskScheduler.scheduleAtFixedRate(gameClockService::advanceTick, getRealTickInterval(newSpeed));
  }

  /** 한 틱에 걸리는 현실 시간 = 게임 1분의 현실 시간 / 게임 1분의 틱 수 (보통: 3.5초 / 6 = 0.583초) */
  Duration getRealTickInterval(GameSpeed gameSpeed) {
    final Duration realTimePerGameMinute = gameProperties.realTimePerGameMinute().get(gameSpeed);
    Assert.notNull(realTimePerGameMinute, () -> "game.real-time-per-game-minute에 " + gameSpeed + " 값이 없다");
    final long ticksPerGameMinute = GAME_MINUTE.dividedBy(gameProperties.tickLength());
    return realTimePerGameMinute.dividedBy(ticksPerGameMinute);
  }

  /** 실행 중인 틱 반복을 취소한다. 진행 중인 틱은 끝까지 실행한다. */
  private void stopTicking() {
    if (tickTask != null)
      tickTask.cancel(false);
    tickTask = null;
  }
}
