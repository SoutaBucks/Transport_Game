package com.sotabucks.transport_game.map.service;

import com.sotabucks.transport_game.map.config.MapProperties;
import com.sotabucks.transport_game.map.domain.GeoPoint;
import com.sotabucks.transport_game.map.domain.OsmData;
import com.sotabucks.transport_game.map.domain.TileId;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

@Slf4j
@Component
@RequiredArgsConstructor
public class OverpassClient {

  /** 지구 범위(남, 서, 북, 동)의 모든 highway way와 그 노드 */
  private static final String ROAD_QUERY = "[out:json][timeout:90];way[\"highway\"]({{bbox}});(._;>;);out body;";

  /** 지구 범위의 건물·landuse way와 장소(노드·way). 수요 추정(2장)에 쓴다. shortcut: 멀티폴리곤 relation은 받지 않는다. 큰 건물이 빠지면 relation 외곽을 넣는다 */
  private static final String PLACE_QUERY = "[out:json][timeout:120];(way[\"building\"]({{bbox}});way[\"landuse\"]({{bbox}});"
      + "nw[~\"^(amenity|shop|tourism|leisure|office|historic|healthcare)$\"~\".\"]({{bbox}});nw[\"railway\"=\"station\"]({{bbox}});"
      + "nw[\"aeroway\"=\"aerodrome\"]({{bbox}});nw[\"aerialway\"=\"station\"]({{bbox}});nw[\"man_made\"=\"tower\"]({{bbox}}););(._;>;);out body;";

  /** 질의문에서 지구 경계 상자로 바꿀 자리 */
  private static final String BBOX_PLACEHOLDER = "{{bbox}}";

  /** 지구 폴더 안의 도로 데이터 파일 이름 */
  private static final String ROAD_FILE_NAME = "roads.json";

  /** 지구 폴더 안의 건물·장소 데이터 파일 이름 */
  private static final String PLACE_FILE_NAME = "places.json";

  /** Overpass 주소와 캐시 폴더 */
  private final MapProperties mapProperties;

  /** 응답 JSON 해석 */
  private final JsonMapper jsonMapper;

  /** Overpass 요청 */
  private final RestClient restClient = RestClient.builder()
      .defaultHeader(HttpHeaders.USER_AGENT, "transport-game").build();

  /** 지구의 도로 데이터. 캐시 파일이 없을 때만 받는다 */
  public OsmData getRoadData(TileId tileId) {
    return getData(tileId, ROAD_QUERY, getCacheFile(tileId));
  }

  /** 지구의 건물,landuse,장소 데이터. 캐시 파일이 없을 때만 받는다 */
  public OsmData getPlaceData(TileId tileId) {
    return getData(tileId, PLACE_QUERY, getPlaceCacheFile(tileId));
  }

  /** 도로 캐시 파일 경로: {캐시 폴더}/{x}_{y}/roads.json */
  public Path getCacheFile(TileId tileId) {
    return getDistrictDirectory(tileId).resolve(ROAD_FILE_NAME);
  }

  /** 건물, 장소 캐시 파일 경로: {캐시 폴더}/{x}_{y}/places.json */
  public Path getPlaceCacheFile(TileId tileId) {
    return mapProperties.cacheDirectory().resolve(tileId.x() + "_" + tileId.y());
  }

  /** 캐시 파일이 없으면 query로 받아 저장하고, 파일을 읽어 OSM 데이터로 바꾼다. */
  private OsmData getData(TileId tileId, String query, Path cacheFile) {
    if (Files.notExists(cacheFile))
      download(tileId, query, cacheFile);
    return jsonMapper.readValue(cacheFile.toFile(), OverpassResponse.class).toOsmData();
  }

  /** Overpass에서 받아 임시 파일에 쓴 뒤 옮긴다. 받다가 실패해도 반쪽짜리 캐시가 남지 않는다. */
  private void download(TileId tileId, String query, Path cacheFile) {
    log.info("Downloading {} of district {}", cacheFile.getFileName(), tileId);
    final MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
    form.add("Data", query.replace(BBOX_PLACEHOLDER, buildBoundingBox(tileId)));
    final String json = restClient
        .post().uri(mapProperties.overpassUrl()).contentType(MediaType.APPLICATION_FORM_URLENCODED)
        .body(form).retrieve().body(String.class);
    try {
      Files.createDirectories(cacheFile.getParent());
      final Path temporaryFile = Files.createTempFile(cacheFile.getParent(),
          cacheFile.getFileName().toString(), ".part");
      Files.writeString(temporaryFile, json);
      Files.move(temporaryFile, cacheFile, StandardCopyOption.ATOMIC_MOVE);
    } catch (IOException exception) {
      throw new UncheckedIOException(exception);
    }
  }

  /** Overpass 경계 상자 "남,서,북,동" */
  private static String buildBoundingBox(TileId tileId) {
    final GeoPoint northWest = tileId.getNorthWest();
    final GeoPoint southEast = tileId.getSouthEast();
    return "%s,%s,%s,%s".formatted(southEast.latitude(), northWest.longitude(),
        northWest.latitude(), southEast.latitude());
  }
}
