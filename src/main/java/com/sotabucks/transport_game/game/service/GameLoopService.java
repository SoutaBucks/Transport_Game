package com.sotabucks.transport_game.game.service;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Service;

import java.time.Duration;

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
}
