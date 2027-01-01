package com.sotabucks.transport_game.map.service;

import com.sotabucks.transport_game.map.domain.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.Assert;

import java.util.*;
import java.util.function.Function;

/**
 * OSM 데이터로 버스 도로 그래프와 보행 그래프를 만든다
 */
@Component
@RequiredArgsConstructor
public class RoadGraphBuilder {
  /**
   * 도로 종류 필터: 쓰는 highway 값. 각각의 *_link도 쓴다. busway는 BRT 등 버스 전용 도로
   */
  private static final Set<String> ROAD_TYPES = Set.of("motorway", "trunk", "primary", "secondary", "tertiary",
      "unclassified", "residential", "living_street", "service", "busway");

  /**
   * 선 하나(way 또는 구간)를 이루는데 필요한 최소 좌표 개수
   */
  private static final int MIN_LINE_POINT_COUNT = 2;

  /**
   * 연결로 highway 값의 접미사
   */
  private static final String LINK_SUFFIX_REGEX = "_link";

  /**
   * 값이 no면 버스 통행 금지인 태그
   */
  private static final List<String> ACCESS_DENY_KEYS = List.of("bus", "psv", "motor_vehicle", "access");

  /**
   * 금지 태그보다 우선해 버스를 허용하는 태그
   */
  private static final List<String> BUS_ALLOW_KEYS = List.of("bus", "psv");

  /**
   * 버스 허용으로 보는 값. designated는 버스 전용 도로
   */
  private static final Set<String> BUS_ALLOW_VALUES = Set.of("yes", "designated");

  /**
   * way 순서 방향 일방통행으로 보는 oneway 값
   */
  private static final Set<String> ONEWAY_FORWARD_VALUES = Set.of("yes", "true", "1");

  /**
   * maxspeed 태그 해석
   */
  private final MaxSpeedParser maxSpeedParser;

  /**
   * 버스 도로 그래프를 만든다
   * 도로 종류 필터와 버스 접근 필터를 적용하고, 일방통행과 방향별 제한속도를 반영한다
   *
   * @param osmData   지구의 OSM 데이터
   * @return          버스 도로 그래프
   */
  public RoadGraph buildBusGraph(OsmData osmData) {
    final List<OsmWay> busRoads =
        osmData.ways().stream()
            .filter(RoadGraphBuilder::isRoad)
            .filter(RoadGraphBuilder::isBusAllowed)
            .toList();
    return buildGraph(osmData.nodes(), busRoads, RoadGraphBuilder::getTravelDirection);
  }

  /**
   * 보행 그래프를 만든다
   * 도로 종류 필터는 버스 도로 그래프와 같다
   * 접근 필터와 일방ㅌ오행은 적용하지 않으므로 모든 간선이 양방향이다
   *
   * @param osmData 지구의 OSM 데이터
   * @return        보행 그래프
   */
  public RoadGraph buildWalkGraph(OsmData osmData) {
    final List<OsmWay> roads =
        osmData.ways().stream()
            .filter(RoadGraphBuilder::isRoad)
            .toList();
    return buildGraph(osmData.nodes(), roads, way -> TravelDirection.BOTH);
  }

  /**
   * way를 정점마다 잘라서, 통행 방향에 맞는 간선을 가진 그래프를 만든다
   *
   * @param nodes         노드 ID를 키로 하는 노드 좌표
   * @param ways          그래프에 넣을 way 목록
   * @param directionOf   way의 통행 방향을 판정하는 함수
   * @return              만든 그래프
   */
  private RoadGraph buildGraph(Map<Long, GeoPoint> nodes, List<OsmWay> ways,
                               Function<OsmWay, TravelDirection> directionOf) {
    final Set<Long> vertexIds = findVertexIds(ways);
    final RoadGraph graph = new RoadGraph();
    for (OsmWay way : ways)
      addWayEdges(graph, way, splitAtVertices(way, nodes, vertexIds), directionOf.apply(way));
    return graph;
  }

  /**
   * way 하나에서 나온 구간마다 통행 방향에 맞는 간선을 추가한다.
   *
   * @param graph     간선을 추가할 그래프
   * @param way       구간의 원본 way
   * @param segments  way를 정점에서 자른 구간 목록
   * @param direction way의 통행 방향
   */
  private void addWayEdges(RoadGraph graph, OsmWay way, List<RoadSegment> segments, TravelDirection direction) {
    final Double forwardMaxSpeedKmh = getMaxSpeedKmh(way, "maxspeed:forward");
    final Double backwardMaxSpeedKmh = getMaxSpeedKmh(way, "maxspeed:backward");

    for (RoadSegment segment : segments) {
      if (direction != TravelDirection.BACKWARD)
        graph.addEdge(segment.toEdge(forwardMaxSpeedKmh));
      if (direction != TravelDirection.FORWARD)
        graph.addEdge(segment.reverse().toEdge(backwardMaxSpeedKmh));
    }
  }

  /**
   * way의 제한속도(km/h)를 구한다(4.4절).
   * 먼저 방향별 태그의 값을 해석하고, 그 값이 없거나 숫자로 해석되지 않으면 양방향 공통 태그 "maxspeed"의 값을 해석한다.
   * 두 태그 모두 값이 없거나 해석되지 않으면 제한속도 정보가 없다는 뜻으로 null을 반환한다.
   *
   * @param way            제한속도 태그를 읽을 OSM way
   * @param directionalKey 방향별 제한속도 태그의 키.
   *                       정방향 속도를 구할 때는 "maxspeed:forward", 역방향 속도를 구할 때는 "maxspeed:backward"를 넘긴다.
   * @return km/h 단위 제한속도. 두 태그 모두 값이 없거나 해석되지 않으면 null
   */
  private Double getMaxSpeedKmh(OsmWay way, String directionalKey) {
    return maxSpeedParser
        .parseKmh(way.getTag(directionalKey))
        .or(() -> maxSpeedParser.parseKmh(way.getTag("maxspeed")))
        .orElse(null);
  }

  /**
   * 그래프의 정점이 될 노드를 고른다.
   * 둘 이상의 way가 공유하는 노드, 한 way에 두 번 이상 나오는 노드, way의 양 끝 노드가 정점이다.
   *
   * @param ways 대상 way 목록
   * @return 정점이 되는 노드 ID 집합
   */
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
      vertexIds.addAll(List.of(way.nodeIds().getFirst(), way.nodeIds().getLast()));

    return vertexIds;
  }

  /**
   * way를 정점 위치에서 잘라 구간 목록으로 만든다
   *
   * @param way       자를 way
   * @param nodes     노드 ID를 키로 하는 노드 좌표
   * @param vertexIds 정점 노드 ID 집합
   * @return way 진행 순서대로 나열한 구간 목록
   * @throws IllegalArgumentException way가 참조하는 노드의 좌표가 데이터에 없는 경우
   */
  private static List<RoadSegment> splitAtVertices(OsmWay way, Map<Long, GeoPoint> nodes, Set<Long> vertexIds) {
    final List<RoadSegment> segments = new ArrayList<>();
    long segmentStartId = way.nodeIds().getFirst();
    List<GeoPoint> geometry = new ArrayList<>();

    for (long nodeId : way.nodeIds()) {
      final GeoPoint point = nodes.get(nodeId);
      Assert.notNull(point, () -> "way " + way.id() + " references missing node " + nodeId);
      geometry.add(point);

      final boolean isVertex = vertexIds.contains(nodeId);
      final boolean hasLinePoints = geometry.size() >= MIN_LINE_POINT_COUNT;
      final boolean closesSegment = isVertex && hasLinePoints;
      if (!closesSegment) continue;

      segments.add(new RoadSegment(segmentStartId, nodeId, List.copyOf(geometry)));
      segmentStartId = nodeId;
      geometry = new ArrayList<>(List.of(point));
    }
    return segments;
  }

  /**
   * 그래프에 넣을 도로인지 확인한다
   * highway 값이 허용 목록(또는 그 *.link)에 있고 노드가 2개 이상이어야 한다
   *
   * @param way   확인할 way
   * @return      도로면 true
   */
  private static boolean isRoad(OsmWay way) {
    final String highway = way.getTag("highway");
    final boolean hasHighwayTag = highway != null;
    final boolean hasLinePoints = way.nodeIds().size() >= MIN_LINE_POINT_COUNT;
    if (!hasHighwayTag || !hasLinePoints) return false;

    final String baseType = highway.replaceFirst(LINK_SUFFIX_REGEX, "");
    return ROAD_TYPES.contains(baseType);
  }

  /**
   * 버스가 지나갈 수 있는 도로인지 확인한다
   * bus 또는 psv 태그의 허용 값이 다른 금지 태그보다 우선한다
   *
   * @param way 확인할 way
   * @return    통행할 수 있으면 true
   */
  private static boolean isBusAllowed(OsmWay way) {
    final boolean isExplicitlyAllowed = BUS_ALLOW_KEYS.stream()
        .anyMatch(key -> BUS_ALLOW_VALUES.contains(way.tags().getOrDefault(key, "")));
  if (isExplicitlyAllowed)  return true;
  return ACCESS_DENY_KEYS.stream().noneMatch(key -> way.hasTag(key, "no"));
  }

  /**
   * way의 통행 방향을 판정한다
   * oneway=-1이면 노드 순서와 반대 방향이다
   * onway=yes이거나 회전교차로(oneway=no가 아닌 경우_면 노드 순서 방향이다
   * 그 밖에는 양방향이다
   *
   * @param way   확인할 way
   * @return      통행 방향
   */
  private static TravelDirection getTravelDirection(OsmWay way) {
    if (way.hasTag("oneway", "-1"))
      return TravelDirection.BACKWARD;
    final boolean isOneway = ONEWAY_FORWARD_VALUES.contains(way.tags().getOrDefault("oneway", ""));
    final boolean isRoundabout = way.hasTag("junction", "roundabout") && !way.hasTag("oneway", "no");
    if (isOneway || isRoundabout)
      return TravelDirection.FORWARD;
    return TravelDirection.BOTH;
  }

  /**
   * 정점 사이의 way 구간 (방향 간선이 되기 전)
   *
   * @param fromVertexId 시작 정점
   * @param toVertexId   끝 정점
   * @param geometry     시작 -> 끝 좌표
   */
  private record RoadSegment(long fromVertexId, long toVertexId, List<GeoPoint> geometry) {

    /**
     * 반대 방향 구간
     */
    private RoadSegment reverse() {
      return new RoadSegment(toVertexId, fromVertexId, geometry.reversed());
    }

    /**
     * 이 방향의 간선
     */
    private RoadEdge toEdge(Double maxSpeedKmh) {
      return RoadEdge.of(fromVertexId, toVertexId, geometry, maxSpeedKmh);
    }
  }
}

