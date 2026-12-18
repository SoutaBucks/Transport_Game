package com.sotabucks.transport_game.game.event;

import java.time.LocalDateTime;

/**
 * 매 틱(게임 시간 10초)마다 발행한다. 차량이동, 승객발생 등 시뮬레이션 한 step을 처리한다
 *
 * @param gameTime Tick이 끝난 시간
 */
public record TickEvent(LocalDateTime gameTime) {
}
