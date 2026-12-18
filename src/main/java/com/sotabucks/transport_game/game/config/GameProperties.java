package com.sotabucks.transport_game.game.config;

import com.sotabucks.transport_game.game.domain.Country;
import com.sotabucks.transport_game.game.domain.GameSpeed;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;

/**
 * application.yml의 game.* 설정값.
 *
 * @param startDate               새 게임의 시작 날짜
 * @param tickLength              틱 하나가 나타내는 게임 시간
 * @param defaultCountry          새 게임 흐릉미 생기기 전까지 쓰는 국가
 * @param masterSeed              마스터 시드. null이면 서버 시작 때 무작위로 생성
 * @param realTimePerGameMinute   속도별 게임 1분에 걸리는 현실 시간
 * @param demandFactor            요일 계수
 * @param holidays                국가별 2026 공휴일
 */

@Validated
@ConfigurationProperties("game")
public record GameProperties (
  @NotNull LocalDate startDate,
  @NotNull Duration tickLength,
  @NotNull Country defaultCountry,
  Long masterSeed,
  @NotEmpty Map<GameSpeed, Duration> realTimePerGameMinute,
  @NotNull @Valid DemandFactor demandFactor,
  @NotEmpty Map<Country, Set<LocalDate>> holidays) {

  /**
   * 요일 계수, 지구의 하루 승객에 곱한다
   *
   * @param weekday     평일
   * @param holiday     쉬는 날
   */
  public record DemandFactor(double weekday, double holiday) {

  }
}