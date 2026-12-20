package com.sotabucks.transport_game.game.controller;

import com.sotabucks.transport_game.game.dto.ClockResponse;
import com.sotabucks.transport_game.game.dto.SpeedRequest;
import com.sotabucks.transport_game.game.service.GameClockService;
import com.sotabucks.transport_game.game.service.GameLoopService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 게임 시계 조회와 속도 변경 API
 */
@RestController
@RequestMapping("/api/game")
@RequiredArgsConstructor
public class GameClockController {

  /** 시각, 요일 유형 조회*/
  private final GameClockService gameClockService;

  /** 속도 조회 및 변경*/
  private final GameLoopService gameLoopService;

  /** 현재 시계 상태 */
  @GetMapping("/clock")
  public ClockResponse getClock() {
    return new ClockResponse(gameClockService.getCurrentDateTime(), gameClockService.getDayType(), gameLoopService.getSpeed());
  }

  /** 속도를 바꾸고 바뀐 시계 상태를 돌려준다 */
  @PutMapping("/speed")
  public ClockResponse setSpeed(@Valid @RequestBody SpeedRequest request) {
    gameLoopService.setSpeed(request.speed());
    return getClock();
  }

}
