package com.sotabucks.transport_game.map.domain;

import java.util.List;
import java.util.Map;

/**
 * OSM way 하나
 *
 * @param id        OSM way ID
 * @param nodeIds   노트 ID 목록 (way 방향 순서)
 * @param tags      태그
 */
public record OsmWay(long id, List<Long> nodeIds, Map<String, String> tags) {

  /** 태그 값, 없으면 null */
  public String getTag(String key) {
    return tags.get(key);
  }

  /** tags에서 key에 해당하는 값이 value와 같은지 (ex: highway <- key = primary <- value) */
  public boolean hasTag(String key, String value) {
    return value.equals(getTag(key));
  }
}
