package com.sotabucks.transport_game.map.domain;

import java.util.*;

/**
 * 방향 도로 그래프. 정점은 교차로, 도로 끝점이고 간선은 그 사이 도로 구간이다
 * - 정점 ID: OSM 노드 ID. 정류장을 도로 중간에 설치하면서 새로 만든 정점은 OSM ID와 겹치지 않게 음수를 쓴다
 * - 간선 가중치: 구간 길이 (m). 최단 경로 탐색의 비용으로 쓴다
 * - Thread 안전: 정류장 설치(HTTP 요청 Thread)는 그래프를 수정하고 경로 탐색은 읽는데,
 *                둘이 동시에 접근하면 깨질 수 잇어 공개 메서드는 모두 synchronized로 한 번에 하나만 실행한다.
 */
public class RoadGraph {

  /** 출발 정점에서 도착 정점까지 이어지는 도로가 없을 때 GameException에 담는 메시지 키 */
  public static final String UNREACHABLE_MESSAGE_KEY = "route.unreachable";

  /**
   * 그래프 본체(인접 리스트). key는 정점 ID, value는 그 정점에서 출발하는 간선 목록.
   * 나가는 간선이 없는 정점도 빈 목록으로 key에 등록된다
   */
  private final Map<Long, List<RoadEdge>> outgoingEdges = new HashMap<>();

  /**
   * 정류장 위치가 간선의 출발, 도착 정점에서 이 거리(m)보다 가까우면 같은 지점으로 보고
   * 새 정점을 만들지 않고 기존 정점을 재 사용한다
   */
  private static final double SAME_POINT_METERS = 1.0;

  /**
   * 간선을 출발 정점의 나가는 간선 목록에 추가한다
   * 출발, 도착 정점이 아직 그래프에 없으면 함께 등록한다
   * 도착 정점은 나가는 간선이 없는 빈 목록으로 등록한다
   */
  public synchronized void addEdge(RoadEdge edge) {
    outgoingEdges.computeIfAbsent(edge.fromVertexId(), id -> new ArrayList<>()).add(edge);
    outgoingEdges.computeIfAbsent(edge.toVertexId(), id -> new ArrayList<>());
  }

  /**
   * 그래프에 등록된 모든 정점 ID
   * 복사본을 돌려주므로 반환값을 바꿔둬 그래프에는 영향이 없다
   */
  public synchronized Set<Long> getVertexIds() {
    return Set.copyOf(outgoingEdges.keySet());
  }

  /**
   * 그래프에 등록된 정점의 개수
   */
  public synchronized int getVertexCount() {
    return outgoingEdges.size();
  }

  /**
   * 그래프에 등록된 방향 간선의 개수
   * 양방향 도로는 방향마다 하나씩이라 2개씩 센다
   */
  public synchronized int getEdgeCount() {
    return outgoingEdges.values().stream().mapToInt(List::size).sum();
  }
}
