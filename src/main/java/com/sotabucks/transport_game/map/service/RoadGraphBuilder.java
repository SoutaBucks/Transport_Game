package com.sotabucks.transport_game.map.service;

import com.sotabucks.transport_game.map.domain.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.function.Function;

/**
 * OSM 데이터로 버스 도로 그래프와 보행 그래프를 만든다
 */
@Component
@RequiredArgsConstructor
public class RoadGraphBuilder {
  /** 도로 종류 필터: 쓰는 highway 값. 각각의 *_link도 쓴다. busway는 BRT 등 버스 전용 도로 */
  private static final Set<String> ROAD_TYPES = Set.of("motorway", "trunk", "primary", "secondary", "tertiary",
      "unclassified", "residential", "living_street", "service", "busway");

  /** 연결로 highway 값의 접미사 */
  private static final String LINK_SUFFIX = "_link";

  /** 값이 no면 버스 통행 금지인 태그 */
  private static final List<String> ACCESS_DENY_KEYS = List.of("bus", "psv", "motor_vehicle", "access");

  /** 금지 태그보다 우선해 버스를 허용하는 태그 */
  private static final List<String> BUS_ALLOW_KEYS = List.of("bus", "psv");

  /** 버스 허용으로 보는 값. designated는 버스 전용 도로 */
  private static final Set<String> BUS_ALLOW_VALUES = Set.of("yes", "designated");

  /** way 순서 방향 일방통행으로 보는 oneway 값 */
  private static final Set<String> ONEWAY_FORWARD_VALUES = Set.of("yes", "true", "1");

  /** maxspeed 태그 해석 */
  private final MaxSpeedParser maxSpeedParser;

  /** 버스 도로 그래프: 도로 종류, 접근 필터, 일방통행, 방향별 제한속도 전용 */
  public RoadGraph buildBusGraph(OsmData osmData) {
    final List<OsmWay>
  }

  /** 정점에서 way를 잘라 방향에 맞는 간선을 만든다 */
  private RoadGraph buildGraph(Map<Long, GeoPoint> nodes, List<OsmWay> ways,
                               Function<OsmWay, TravelDirection> directionOf) {
    final Set<Long> vertexIds = findVertexIds(ways);
  }

  /** 정점: 둘 이상의 way가 공유하는 (또는 한 way에 두 번 나오는) 노드와 way 끝점 */
  private static Set<Long> findVertexIds(List<OsmWay> ways) {
    final Map<Long, Integer> useCounts = new HashMap<>();
    for (OsmWay way : ways) {
      for (long nodeId : way.nodeIds())
        useCounts.merge(nodeId, 1, Integer::sum);
    }

    final Set<Long> vertexIds = new HashSet<>();
    useCounts.forEach((nodeId, count) -> {
      if (count >= 2)
        vertexIds.add(nodeId);
    });

    for (OsmWay way : ways)
      vertexIds.addAll(List.of(way.nodeIds().getFirst()))
  }
}

