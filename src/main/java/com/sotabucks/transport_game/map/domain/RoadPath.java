package com.sotabucks.transport_game.map.domain;

import java.util.List;

/**
 * 최단 경로 탐색 결과
 *
 * @param edges 출발 -> 도착 순서의 간선. 출발 = 도착이면 비어 있다
 */
public record RoadPath(List<RoadEdge> edges) {

  public double getLengthMeters() {
    return edges.stream().mapToDouble(RoadEdge::lengthMeters).sum();
  }
}
