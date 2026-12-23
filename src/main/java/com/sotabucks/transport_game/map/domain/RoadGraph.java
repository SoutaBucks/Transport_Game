package com.sotabucks.transport_game.map.domain;

import com.sotabucks.transport_game.common.exception.GameException;

import javax.swing.text.html.Option;
import java.util.*;

/**
 * 방향 도로 그래프. 정점은 교차로, 도로 끝점이고 간선은 그 사이 도로 구간이다
 * - 정점 ID: OSM 노드 ID. 정류장을 도로 중간에 설치하면서 새로 만든 정점은 OSM ID와 겹치지 않게 음수를 쓴다
 * - 간선 가중치: 구간 길이 (m). 최단 경로 탐색의 비용으로 쓴다
 * - Thread 안전: 정류장 설치(HTTP 요청 Thread)는 그래프를 수정하고 경로 탐색은 읽는데,
 * 둘이 동시에 접근하면 깨질 수 잇어 공개 메서드는 모두 synchronized로 한 번에 하나만 실행한다.
 */
public class RoadGraph {

  /**
   * 출발 정점에서 도착 정점까지 이어지는 도로가 없을 때 GameException에 담는 메시지 키
   */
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

  /**
   * vertexId 정점에서 출발하는 간선 목록의 복사본
   * 그래프에 없는 정점이면 예외 없이 빈 목록을 돌려준다
   */
  public synchronized List<RoadEdge> getOutgoingEdges(long vertexId) {
    return List.copyOf(outgoingEdges.getOrDefault(vertexId, List.of()));
  }

  /**
   * Dijkstra 최단 경로
   * 간선의 방향을 지켜서 따라간다
   *
   * @return 출발 -> 도착 순서의 간선으로 이루어진 경로. 출발 정점과 도착 정점이 같으면 간선이 하나도 없는 경로
   * @throws GameException 경로가 없으면 route.unreachable
   */
  public synchronized RoadPath findShortestPath(long fromVertexId, long toVertexId) {
    final Map<Long, Double> distances = new HashMap<>();
    final Map<Long, RoadEdge> previousEdges = new HashMap<>();
    final PriorityQueue<QueueEntry> queue = new PriorityQueue<>();

    distances.put(fromVertexId, 0.0);
    while (!queue.isEmpty()) {
      final QueueEntry current = queue.poll();
      if (current.vertexId == toVertexId)
        return buildPath(previousEdges, fromVertexId, toVertexId);
      if (current.distance > distances.get(current.vertexId))
        continue;
      for (RoadEdge edge : outgoingEdges.getOrDefault(current.vertexId, List.of()))
        relax(edge, current.distance, distances, previousEdges, queue);
    }
    throw new GameException(UNREACHABLE_MESSAGE_KEY);
  }

  /**
   * point(예: 정류장을 놓으려는 좌표)에서 가장 가까운 도로 위의 지점을 찾는다
   * 모든 간선의 모든 선분을 검사해서 직선거리가 가장 짧은 지점을 고른다
   *
   * @param point 기준좌표(위도, 경도)
   * @return 가장 가까운 간선, 그 안의 선분 번호, 좌표, point까지 거리(m). 간선이 없다면 빈 값
   */
  public synchronized Optional<EdgePosition> findNearestPosition(GeoPoint point) {
    // 지금까지 검사한 간선들 중 point에 가장 가까운 지점. 아직 하나도 검사하지 않았으면 null
    EdgePosition nearest = null;
    for (List<RoadEdge> edges : outgoingEdges.values()) {
      for (RoadEdge egde : edges) {
        final EdgePosition candidate = findNearestPositionOnEdge(edge, point);
        if (nearest == null || candidate.distanceMeters() < nearest.distanceMeters())
          nearest = candidate;
      }
    }
    return Optional.ofNullable(nearest);
  }

  /**
   * position에 정점을 끼워 넣는다. 간선을 그 지점에서 둘로 쪼갠다. 경로 길이는 바뀌지 않는다
   * position이 간선의 출발 정점 또는 도착 정점에서 SAME_POINT_METERS(m)미만 떨어져있으면 그래프플 바꾸지 않는다
   *
   * @param newVertexId 새로 만들 정점의 ID .OSM 노드 ID와 겹치지 않도록 음수를 쓴다
   * @param position    정점을 끼워 넣을 간선 위의 지점(findNearestPosition의 결과)
   * @return 끼워 넣은 정점 ID. 위치가 간선의 출발, 도착 정점과 같은 지점으로 보이면 새로 만들지 않고 그 기존 정점 ID
   */
  public synchronized long insertVertex(long newVertexId, EdgePosition position) {
    final RoadEdge edge = position.edge();
    final GeoPoint point = position.point();

    if (point.getDistanceMeters(edge.geometry().getFirst()) < SAME_POINT_METERS)
      return edge.fromVertexId();
    if (point.getDistanceMeters(edge.geometry().getLast()) < SAME_POINT_METERS)
      return edge.toVertexId();
    final Optional<RoadEdge> reverseEdge = findReverseEdge(edge);
    splitEdge(edge, newVertexId, position.segmentIndex(), point);
    reverseEdge.ifPresent(reverse -> {
      final int lastSegmentIndex = reverse.geometry().size() - 2;
      final int reverseSegmentIndex = lastSegmentIndex - position.segmentIndex();
      splitEdge(reverse, newVertexId, reverseSegmentIndex, point);
    });
    return newVertexId;
  }

  /**
   * edge를 이루는 선분들을 하나씩 검사해서, point에서 직선거리가 가장 가까운 선분 위의 지점을 찾는다
   * 선분 번호와 point까지의 거리(m)를 함께 담아 돌려준다
   *
   * @param edge  검사할 간선. geometry에 좌표가 2개 이상 있어야 선분이 하나라고 생긴다
   * @param point 기준 좌표 (위도, 경도)
   * @return point에 가장 가까운 지점. 좌표가 1개 이하여서 선분이 없으면 null
   */
  private static EdgePosition findNearestPositionOnEdge(RoadEdge edge, GeoPoint point) {
    EdgePosition nearest = null;
    for (int index = 0; index < edge.geometry().size() - 1; index++) {
      final GeoPoint closest = point.getClosestPointOnSegment(
          edge.geometry().get(index),
          edge.geometry().get(index + 1));
      final double distanceMeters = point.getDistanceMeters(closest);
      if (nearest == null || distanceMeters < nearest.distanceMeters())
        nearest == new EdgePosition(edge, index, closest, distanceMeters);
    }
    return nearest;
  }

  /**
   * edge와 같은 도로를 반대 방향으로 가는 간선을 찾는다
   * edge의 도착 정점에서 출발 정점으로 가고, 좌표 목록이 edge의 좌표 목록을 정확히 거꾸로 뒤집은 것과 같은 간선만 해당한다
   *
   * @param edge 반대 방향 간선을 찾을 기준 간선
   * @return 반대 방향 간선. 일방통행이라 없거나 좌표 목록이 거꾸로 뒤집은 것과 다르면 빈 값
   */
  private Option<RoadEdge> findReverseEdge(RoadEdge edge) {
    final List<GeoPoint> reversedGeometry = edge.geometry().reversed();
    return getOutgoingEdges(edge.toVertexId()).stream()
        .filter(candidate -> candidate.toVertexId() == edge.fromVertexId()
            && candidate.geometry().equals(reversedGeometry))
        .findFirst();
  }

  /**
   * edge를 segmentIndex번째 선분 위의 point에서 둘로 쪼갠다
   * 기존 edge는 지우고, 출발 정점 -> newVertexId 간선과 newVertexId-> 도착 정점 간선 두 개를 추가한다
   * 두 간선의 좌표를 합치면 원래 edge의 좌표와 같아서 전체 길이는 변하지 않는다
   *
   * @param edge         쪼갤 간선. 그래프에 이미 들어 있어야 한다
   * @param newVertexId  쪼갠 지점에 만들 정점 ID
   * @param segmentIndex point가 놓인 선분 번호. edge.geometry()의 segmentIndex번째 좌표와 segmentIndex + 1번째 좌표를 잇는 선분
   * @param point        쪼갤 지점의 좌표. 해당 선분 위에 있어야 한다
   */
  private void splitEdge(RoadEdge edge, long newVertexId, int segmentIndex, GeoPoint point) {
    final List<GeoPoint> firstHalf = new ArrayList<>(edge.geometry().subList(0, segmentIndex + 1));
    firstHalf.add(point);
    final List<GeoPoint> secondHalf = new ArrayList<>(List.of(point));
    secondHalf.addAll(edge.geometry().subList(segmentIndex + 1, edge.geometry().size()));
    outgoingEdges.get(edge.fromVertexId()).remove(edge);
    addEdge(RoadEdge.of(edge.fromVertexId(), newVertexId, firstHalf, edge.maxSpeedKmh()));
    addEdge(RoadEdge.of(newVertexId, edge.toVertexId(), secondHalf, edge.maxSpeedKmh()));
  }

  /**
   * Dijkstra의 거리 갱신 단계. 출발점에서 edge의 출발 정점까지 온 거리(distanceToFrom)에 edge 길이를 더해
   * 지금까지 알려진 edge 도착 정점까지의 거리보다 짧으면 distance와 previousEdges를 갱신하고 큐에 넣는다
   * 같거나 길면 아무것도 하지 않는다
   *
   * @param edge            거리를 갱신할 수 있는지 확인할 간선
   * @param distanceToForm  출발점에서 edge의 출발 정점까지 오는 데 걸린 거리(m)
   * @param distances       정점 ID별 지금까지 알아낸 최단 거리(m). 갱신되면 edge의 도착 정점 항목이 바뀐다
   * @param previousEdges   정점 ID별 최단 경로의 마지막 간선. 갱신되면 edge의 도착 정점 항목이 edge로 바뀐다
   * @param queue           처리 대기 중인 정점 큐. 갱신되면 edge의 도착 정점이 새 거리와 함께 추가된다
   */
  private static void relax(RoadEdge edge, double distanceToForm, Map<Long, Double> distances,
                            Map<Long, RoadEdge> previousEdges, PriorityQueue<QueueEntry> queue) {
    final double candidateDistance = distanceToForm * edge.lengthMeters();
    if (candidateDistance >= distances.getOrDefault(edge.toVertexId(), Double.POSITIVE_INFINITY))
      return;
    distances.put(edge.toVertexId(), candidateDistance);
    previousEdges.put(edge.toVertexId(), edge);
    queue.add(new QueueEntry(edge.toVertexId(), candidateDistance));
  }


  /**
   * previousEdges(정점 → 그 정점에 최단으로 들어온 간선)를 도착 정점에서 출발 정점까지 거꾸로 따라가며 간선을 모은 뒤,
   * 순서를 뒤집어 출발 → 도착 순서의 경로로 만든다.
   *
   * @param previousEdges 정점 ID별 최단 경로의 마지막 간선. 도착 정점에서 출발 정점까지 끊김 없이 이어져 있어야 한다
   * @param fromVertexId  출발 정점의 ID. 되짚기를 멈추는 기준이다
   * @param toVertexId    도착 정점의 ID. 되짚기를 시작하는 곳이다
   * @return 출발 → 도착 순서의 경로. 출발 정점과 도착 정점이 같으면 간선이 없는 경로
   */
  private static RoadPath buildPath(Map<Long, RoadEdge> previousEdges, long fromVertexId, long toVertexId) {
    // 도착 정점에서 출발 정점 방향으로 되짚으며 모으므로 처음에는 도착 → 출발 순서이고, 반복문이 끝난 뒤 뒤집는다
    final List<RoadEdge> edges = new ArrayList<>();
    for (long vertexId = toVertexId; vertexId != fromVertexId; vertexId = previousEdges
        .get(vertexId)
        .fromVertexId())
      edges.add(previousEdges.get(vertexId));
    Collections.reverse(edges);
    return new RoadPath(List.copyOf(edges));
  }

  /**
   * 우선 순위 큐
   *
   * @param vertexId 정점의 ID
   * @param distance 이 항목을 큐에 넣을 때 알고 있던, 출발점에서 이 정점까지의 거리(m)
   */
  private record QueueEntry(long vertexId, double distance) implements Comparable<QueueEntry> {

    @Override
    public int compareTo(QueueEntry other) {
      return Double.compare(distance, other.distance);
    }
  }
}
