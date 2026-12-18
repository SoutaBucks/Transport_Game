package com.sotabucks.transport_game.game.domain;

/**
 * 게임 속도 (1장: 정지/보통/빠름). 속도별 현실 시간은 game.real-time-per-game-minute에 둔다
 * */
public enum GameSpeed {
  PAUSED, NORMAL, FAST
}
