package com.sotabucks.transport_game.game.dto;

import com.sotabucks.transport_game.game.domain.DayType;
import com.sotabucks.transport_game.game.domain.GameSpeed;

import java.time.LocalDateTime;

/**
 * 상단 표시용 시계 상태
 *
 * @param gameTime 현재 게임 시각
 * @param dayType  오늘의 요일 유형
 * @param speed    현재 속도
 */

public record ClockResponse(LocalDateTime gameTime, DayType dayType, GameSpeed speed) {
}
