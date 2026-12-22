package com.sotabucks.transport_game.map.domain;

/**
 * 위경도 좌표(WGS84, 도 단위)
 *
 * @param latitude  위도
 * @param longitude 위도
 */
public record GeoPoint(double latitude, double longitude) {

  /**
   * 지구 평균 반지름(m). 하버사인 거리 계산에 쓴다.
   */
  private static final double EARTH_RADIUS_METERS = 6_371_008.8;

  /**
   * other까지의 대권 거리(m). 지구 반지름 × 두 점이 이루는 중심각.
   */
  public double getDistanceMeters(GeoPoint other) {
    final double haversine = getHaversine(other);
    final double centralAngleRadians = 2 * Math.asin(Math.sqrt(haversine));
    final double distanceMeters = EARTH_RADIUS_METERS * centralAngleRadians;
    return distanceMeters;
  }

  /**
   * 하버사인 공식의 중간값 hav(θ). θ는 이 점과 other가 이루는 중심각이다.
   */
  private double getHaversine(GeoPoint other) {
    final double latitudeRadians = Math.toRadians(latitude);
    final double otherLatitudeRadians = Math.toRadians(other.latitude);
    final double latitudeDelta = Math.toRadians(other.latitude - latitude);
    final double longitudeDelta = Math.toRadians(other.longitude - longitude);
    final double latitudeTerm = Math.pow(Math.sin(latitudeDelta / 2), 2);
    final double longitudeTerm =
        Math.cos(latitudeRadians) * Math.cos(otherLatitudeRadians) * Math.pow(Math.sin(longitudeDelta / 2), 2);
    return latitudeTerm + longitudeTerm;
  }

  /**
   * 선분 start-end 위에서 이 점에 가장 가까운 점. 짧은 거리라 이 점의 위도에서 평면(등장방형)으로 근사한다.
   */
  public GeoPoint getClosestPointOnSegment(GeoPoint start, GeoPoint end) {
    final double longitudeScale = Math.cos(Math.toRadians(latitude));
    final double segmentX = (end.longitude - start.longitude) * longitudeScale;
    final double segmentY = end.latitude - start.latitude;
    final double segmentLengthSquared = Math.pow(segmentX, 2) + Math.pow(segmentY, 2);
    if (segmentLengthSquared == 0)
      return start;
    final double projection = ((longitude - start.longitude) * longitudeScale * segmentX + (latitude - start.latitude) * segmentY) / segmentLengthSquared;
    final double ratio = Math.clamp(projection, 0.0, 1.0);
    final double closestLatitude = start.latitude + ratio * (end.latitude - start.latitude);
    final double closestLongitude = start.longitude + ratio * (end.longitude - start.longitude);
    return new GeoPoint(closestLatitude, closestLongitude);
  }
}
