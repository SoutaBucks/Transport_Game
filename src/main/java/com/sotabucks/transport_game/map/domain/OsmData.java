package com.sotabucks.transport_game.map.domain;

import java.util.*;

/**
 * 지구 하나(또는 여러 지구를 합친)의 OSM 노드와 way
 * @param nodes       노드 ID -> 좌표
 * @param ways        way 목록
 * @param taggesNodes 태그가 달린 노드 (장소 점)
 */
public record OsmData(Map<Long, GeoPoint> nodes, List<OsmWay> ways, List<OsmNode> taggesNodes) {

  /** 두 데이터를 합친다. 지구 경게를 걸친 way.노드는 양쪽에 다 들어 있으므로 ID로 중복을 없앤다. */
  public OsmData merge(OsmData other) {
    final Map<Long, GeoPoint> mergedNodes = new HashMap<>(nodes);
    mergedNodes.putAll(other.nodes);

    final Map<Long, OsmWay> mergedWays = new LinkedHashMap<>();
    for (OsmWay way : ways)
      mergedWays.put(way.id(), way);
    for (OsmWay way : other.ways)
      mergedWays.putIfAbsent(way.id(), way);

    final Map<Long, OsmNode> mergedTaggedNodes = new LinkedHashMap<>();
    for (OsmNode node : taggesNodes)
      mergedTaggedNodes.put(node.id(), node);
    for (OsmNode node : other.taggesNodes)
      mergedTaggedNodes.putIfAbsent(node.id(), node);

    return new OsmData(mergedNodes, List.copyOf(mergedWays.values()), List.copyOf(mergedTaggedNodes.values()));
  }

  /** way의 노드 좌표 목록. 데이터에 없는 노드는 건너뛴다. */
  public List<GeoPoint> getCoordinates(OsmWay way) {
    return way.nodeIds().stream().map(nodes::get)
        .filter(Objects::nonNull).toList();
  }
}
