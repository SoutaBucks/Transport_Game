package com.sotabucks.transport_game.game.event;

import java.time.LocalDateTime;

/**
 * 게임 시각이 정시를 넘을 때 발생한다 (선로 유지비)
 *
 * @param gameTime 넘어간 정시 이후의 시각
 */
public record HourPassedEvent(LocalDateTime gameTime) {
}
