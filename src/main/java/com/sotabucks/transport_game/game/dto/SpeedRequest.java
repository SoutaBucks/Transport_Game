package com.sotabucks.transport_game.game.dto;

import com.sotabucks.transport_game.game.domain.GameSpeed;
import jakarta.validation.constraints.NotNull;

/**
 * 속도 변경 요청
 *
 * @param speed 바꿀 속도
 */
public record SpeedRequest(@NotNull GameSpeed speed) {
}
