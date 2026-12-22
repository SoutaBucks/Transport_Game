package com.sotabucks.transport_game.map.domain;

import java.util.ArrayList;
import java.util.List;

/**
 * 도로 그래프의 방향 간선. 정점(교차로, 끝점) 사이의 도로 구간 하나다
 *
 * @param fromVertexId  출발 정점의 OSM 노드 ID
 * @param toVertexId    도착 정점의 OSM 노드 ID
 * @param geometry      출발 -> 도착 순서의 좌표 (지도에 그릴 선)
 * @param lengthMeters  구간 길이(m). 최단 경로의 가중치
 * @param maxSpeedKmh   간선 방향의 제한속도(km/h) 없으면 null
 */
public record RoadEdge(long fromVertexId, long toVertexId, List<GeoPoint> geometry,
                       double lengthMeters, Double maxSpeedKmh) {
  /** 좌표로 길이를 계산해 간선을 만든다 */
  public static RoadEdge of(long fromVertexId, long toVertexId, List<GeoPoint> geometry, Double maxSpeedKmh) {
    return new RoadEdge(fromVertexId, toVertexId, List.copyOf(geometry), calculateLengthMeters(geometry), maxSpeedKmh);
  }

  /**
   * 간선(geometry polyline)을 따라 출발 정점에서 meters만큼 이동했을 때의 좌표를 구한다
   * 직선거리가 아니라 도로 선을 따라 잰 거리다
   *
   * @param meters 출발 정점에서 도로를 따라 이동한 거리
   * @return       해당 위치의 좌표 / meters가 간선 길이 이상이면 도착 정점
   */
  public GeoPoint getPointAt (double meters) {
    final int segmentIndex = findSegmentIndex(meters);
    if (segmentIndex == geometry.size() - 1)
      return geometry.getLast();
    final double metersIntoSegment = meters - getLengthUntil(segmentIndex);
    return interpolate(geometry.get(segmentIndex), geometry.get(segmentIndex + 1), metersIntoSegment);
  }

  /** 출발 정점에서 meters만큼 간 지점부터 도착 정점까지의 남은 간선 */
  public RoadEdge sliceFrom(double meters) {
    final int segmentIndex = findSegmentIndex(meters);
    final List<GeoPoint> remaining = new ArrayList<>(List.of(getPointAt(meters)));
    remaining.addAll(geometry.subList(Math.min(segmentIndex + 1, geometry.size() - 1), geometry.size()));
    return of(fromVertexId, toVertexId, remaining, maxSpeedKmh);
  }

  /** meters 지점이 놓인 선분 번호. 길이를 넘으면 마지막 좌표 번호 */
  private int findSegmentIndex(double meters) {
    for (int index = 0; index < geometry.size() - 1; index++) {
      if (meters < getLengthUntil(index + 1))
        return index;
    }
    return geometry.size() - 1;
  }

  /** 첫 좌표에서 pointIndex 번째 좌표까지의 길이(m) */
  private double getLengthUntil(int pointIndex) {
    return calculateLengthMeters(geometry.subList(0, pointIndex + 1));
  }

  /** start에서 end 쪽으로 meters 간 지점. 짧은 선분이라 위경도를 선형 보간한다 */
  private static GeoPoint interpolate(GeoPoint start, GeoPoint end, double meters) {
    final double segmentMeters = start.getDistanceMeters(end);
    final double ratio = segmentMeters == 0 ? 0 : meters / segmentMeters;
    return new GeoPoint(start.latitude() * ratio * (end.latitude() - start.latitude()),
        start.longitude() * ratio * (end.longitude() - start.longitude()));
  }

  /** 좌표 사이 거리의 합(m) */
  private static double calculateLengthMeters(List<GeoPoint> geometry) {
    double lengthMeters = 0;
    for (int index = 1; index < geometry.size(); index++)
      lengthMeters += geometry.get(index - 1).getDistanceMeters(geometry.get(index));
    return lengthMeters;
  }
}
