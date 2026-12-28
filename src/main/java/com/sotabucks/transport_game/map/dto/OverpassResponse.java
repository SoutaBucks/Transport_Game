package com.sotabucks.transport_game.map.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.sotabucks.transport_game.map.domain.GeoPoint;
import com.sotabucks.transport_game.map.domain.OsmData;
import com.sotabucks.transport_game.map.domain.OsmWay;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Overpass API의 JSON 응답
 *
 * @param elements  노드와 way
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OverpassResponse(List<Element> elements) {

  /** 노드 type 값 */
  private static final String NODE_TYPE = "node";

  /** way type 값 */
  private static final String WAY_TYPE = "way";

  /** 도메인 OSM 데이터로 바꾼다 */
  public OsmData toOsmData() {
    final Map<Long, GeoPoint> nodes = new HashMap<>();
    for (Element element : elements) {
      if (NODE_TYPE.equals(element.type))
        nodes.put(element.id, new GeoPoint(element.lat, element.lon));
    }

    final List<OsmWay> ways = elements
        .stream()
        .filter(element -> WAY_TYPE.equals(element.type))
        .map(Element::toOsmWay)
        .toList();

    final List<OsmNode> taggedNodes = elements
        .stream()
        .filter(Element::isTaggedNode)
        .map(Element::toOsmNode)
        .toList();

    return new OsmData(nodes, ways, taggedNodes);
  }
  /**
   * 응답 요소 하나. 노드면 lat,lon, way면 nodes,tags가 있다
   *
   * @param type    node 또는 way
   * @param id      OSM ID
   * @param lat     노드 위도
   * @param lon     노드 경도
   * @param nodes   way의 노드 ID 목록
   * @param tags    태그 (없으면 NULL)
   */
  @JsonIgnoreProperties(ignoreUnknown = true)
  public record Element(String type, long id, Double lat, Double lon, List<Long> nodes, Map<String, String> tags) {

    /** way 요소를 도메인 way로 바꾼다 */
    private OsmWay toOsmWay() {
      return new OsmWay(id, List.copyOf(nodes), tags == null ? Map.of() : Map.copyOf(tags));
    }

    /** 태그가 하나라도 있는 노드인지 */
    private boolean isTaggedNode() {
      return NODE_TYPE.equals(type) && (tags != null) && !tags.isEmpty();
    }

    /** 태그 달린 노드 요소를 도메인 장소 점으로 바꾼다 */
    private OsmNode toOsmNode() {
      return new OsmNode(id, new GeoPoint(lat, lon), Map.copyOf(tags));
    }
  }
}
