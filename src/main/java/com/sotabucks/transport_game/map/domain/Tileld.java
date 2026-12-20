package com.sotabucks.transport_game.map.domain;

/**
 * 지구 ID. 웹 지도 표준 타일(슬리피 맵, 줌 14)의 타일 번호다
 */
public record Tileld(int x, int y) {

  /** 지구 타일의 줌 레벨 */
  public static final int ZOOM = 14;

  /** 줌 14에서 한 축의 타일 수 (2^14) */
}
