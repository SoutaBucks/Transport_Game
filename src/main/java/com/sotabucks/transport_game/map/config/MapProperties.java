package com.sotabucks.transport_game.map.config;

import com.sotabucks.transport_game.map.domain.GeoPoint;
import jakarta.validation.Path;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * application.yml의 map.* 설정값
 *
 * @param overpassUrl     지구 데이터를 받을 Overpass API 주소
 * @param cacheDirectory  받은 지구 데이터를 저장할 폴더
 * @param startLocation   시작 지구를 정할 위치 (임시)
 */

@Validated
@ConfigurationProperties("map")
public record MapProperties(@NotBlank String overpassUrl, @NotNull Path cacheDirectory, @NotNull GeoPoint startLocation) {
}
