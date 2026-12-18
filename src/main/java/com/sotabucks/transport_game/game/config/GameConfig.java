package com.sotabucks.transport_game.game.config;

import com.sotabucks.transport_game.game.domain.GameClock;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.security.SecureRandom;
import java.util.Random;

/**
 * 게임 상태 객체(시계, 난수 생성기)를 Bean으로 등록한다
 */
@Slf4j
@Configuration
public class GameConfig {

  /**
   * 시작 날짜 00:00, 기본 국가 달력의 게임 시계
   */
  @Bean
  public GameClock gameClock(GameProperties gameProperties) {
    return new GameClock(gameProperties.startDate(), gameProperties.defaultCountry());
  }

  /**
   * 마스터 시드로 만든 난수 생성기.
   * 모든 확률은 이 Bean 하나에서만 뽑는다
   */
  @Bean
  public Random gameRandom(GameProperties gameProperties) {
    final long masterSeed =
        gameProperties.masterSeed() != null ? gameProperties.masterSeed() : new SecureRandom().nextLong();
    log.info("Master seed: {}", masterSeed);
    return new Random(masterSeed);
  }
}
