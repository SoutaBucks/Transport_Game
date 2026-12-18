package com.sotabucks.transport_game.game.config;

import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.ConfigurationPropertySources;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

/**
 * 스프링 컨텍스트 없이 실제 application.yml의 game.* 값을 GameProperties로 바인딩한다
 */
public final class GamePropertiesFixture {

  private GamePropertiesFixture() {}

  /** application.yml 그대로의 설정 */
  public static GameProperties load() {
    try {
      final List<PropertySource<?>> sources
          = new YamlPropertySourceLoader().load("application", new ClassPathResource("application.yml"));
      return new Binder(ConfigurationPropertySources.from(sources)).bind("game", GameProperties.class).get();
    } catch (IOException exception) {
      throw new UncheckedIOException(exception);
    }
  }

  /** 마스터 시드만 바꾼 설정 */
  public static GameProperties withMasterSeed(long masterSeed) {
    final GameProperties loaded = load();
    return new GameProperties(loaded.startDate(), loaded.tickLength(), loaded.defaultCountry(), masterSeed,
        loaded.realTimePerGameMinute(), loaded.demandFactor(), loaded.holidays());
  }
}
