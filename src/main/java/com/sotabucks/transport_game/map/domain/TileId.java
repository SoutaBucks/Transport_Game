package com.sotabucks.transport_game.map.domain;

/**
 * 지구 ID. 웹 지도 표준 타일(슬리피 맵, 줌 14)의 타일 번호다
 */
public record TileId(int x, int y) {

  /** 지구 타일의 줌 레벨 */
  public static final int ZOOM = 14;

  /** 줌 14에서 한 축의 타일 수 (2^14) */
  private static final int TILES_PER_AXIS = 1 << ZOOM;

  /** point가 들어 있는 지구 */
  public static TileId contating(GeoPoint point) {
    final int x = (int) Math.floor(convertLongitudeToTileX(point.longitude()));
    final int y = (int) Math.floor(convertLatitudeToTileY(point.latitude()));
    return new TileId(x, y);
  }

  /** 북서쪽 꼭짓점 */
  public GeoPoint getNorthWest() {
    return new GeoPoint(convertLatitudeToTileY(y), convertTileXToLongitude(x));
  }

  /** 남동쪽 꼭짓점 */
  public GeoPoint getSouthEast() {
    return new GeoPoint(convertTileYToLatitude(y + 1), convertTileXToLongitude(x + 1));
  }

  /** 경도 -> 타일 x (소수 포함) */
  private static double convertLongitudeToTileX(double longitude) {
    return (longitude + 180) / 360 * TILES_PER_AXIS;
  }

  /** 위도 -> 타일 y (소수 포함) 웹 메르카토르 투영 */
  private static double convertLatitudeToTileY(double latitude) {
    final double mercatorY = Math.asinh(Math.tan(Math.toRadians(latitude)));
    return (1 - mercatorY / Math.PI) / 2 * TILES_PER_AXIS;
  }

  /** 타일 x 경계 -> 경도 */
  private static double convertTileXToLongitude(double tileX) {
    return (double) tileX / TILES_PER_AXIS * 360 - 180;
  }

  /** 타일 y 경계 -> 위도 */
  private static double convertTileYToLatitude(int tileY) {
    final double mercatorY = Math.PI * (1 - 2.0 * tileY / TILES_PER_AXIS);
    return Math.toDegrees(Math.atan(Math.sinh(mercatorY)));
  }
}
