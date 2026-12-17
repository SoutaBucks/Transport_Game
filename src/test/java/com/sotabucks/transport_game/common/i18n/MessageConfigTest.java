package com.sotabucks.transport_game.common.i18n;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.context.MessageSource;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

class MessageConfigTest {

  private final MessageSource messageSource = new MessageConfig().messageSource();

  @Test
  @DisplayName("지원 언어는 해당 언어 문구를 인자와 함께 돌려준다")
  void supportedLocaleReturnsTranslatedMessage() {
    assertThat(messageSource.getMessage("stop.defaultName", new Object[]{3}, Locale.KOREAN)).isEqualTo("정류장 3");
    assertThat(messageSource.getMessage("stop.defaultName", new Object[]{3}, Locale.JAPANESE)).isEqualTo("停留所 3");
  }

  @Test
  @DisplayName("지원하지 않는 언어는 영어로 대체한다")
  void unsupportedLocaleFallsBackToEnglish() {
    assertThat(messageSource.getMessage("stop.defaultName", new Object[]{3}, Locale.FRENCH)).isEqualTo("Stop 3");
  }
}
