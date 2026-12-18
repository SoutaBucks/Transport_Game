package com.sotabucks.transport_game.game.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

class GameConfigTest {

  private static final int SAMPLE_SIZE = 100;

  private final GameConfig gameConfig = new GameConfig();

  @Test
  @DisplayName("같은 마스터 시드로 만든 난수 생성기는 같은 난수열을 낸다")
  void sameSeedProducesSameSequence() {
    final Random first = gameConfig.gameRandom(GamePropertiesFixture.withMasterSeed(SAMPLE_SIZE));
    final Random second = gameConfig.gameRandom(GamePropertiesFixture.withMasterSeed(SAMPLE_SIZE));
    assertThat(first.ints(SAMPLE_SIZE).toArray()).isEqualTo(second.ints(SAMPLE_SIZE).toArray());
  }

  @Test
  @DisplayName("다른 마스터 시드는 다른 난수열을 낸다")
  void differentSeedProducesDifferentSequence() {
    final Random first = gameConfig.gameRandom(GamePropertiesFixture.withMasterSeed(10L));
    final Random second = gameConfig.gameRandom(GamePropertiesFixture.withMasterSeed(50L));
    assertThat(first.ints(SAMPLE_SIZE).toArray()).isNotEqualTo(second.ints(SAMPLE_SIZE).toArray());
  }
}