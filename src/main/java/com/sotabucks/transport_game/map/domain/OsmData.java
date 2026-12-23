package com.sotabucks.transport_game.map.domain;

public record OsmData(Map<Long, GeoPoint> nodes, List<OsmWay> ways, List<OsmNode> taggesNodes) {

  /** 두 데이터를 합친다. 지구 경게를 걸친 way.노드는 양쪽에 다 들어 있으므로 ID로 중복을 없앤다. */
}
