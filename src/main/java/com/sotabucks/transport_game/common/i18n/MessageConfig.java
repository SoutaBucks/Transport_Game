package com.sotabucks.transport_game.common.i18n;

import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

/**
 * 다국어 설정
 * 지원 언어는 en/ko/ja, 기본 대체 언어는 en
 */
@Configuration
public class MessageConfig {

  /** 지원 언어, 순서대로 en, ko, ja*/
  public static final List<Locale> SUPPORTED_LOCALES = List.of(Locale.ENGLISH, Locale.KOREAN, Locale.JAPANESE);

  /** 메시지 파일 이름 앞부분 (messages_en.properties 등) */
  private static final String MESSAGE_BASENAME = "messages";

  /** messages_{언어}.properties를 UTF-8로 읽고, 지원하지 않는 언어는 연어로 대체한다. */
  @Bean
  public MessageSource messageSource() {
    final ResourceBundleMessageSource messageSource = new ResourceBundleMessageSource();
    messageSource.setBasename(MESSAGE_BASENAME);
    messageSource.setDefaultEncoding(StandardCharsets.UTF_8.name());
    messageSource.setFallbackToSystemLocale(false);
    messageSource.setDefaultLocale(Locale.ENGLISH);
    return messageSource;
  }

  /**
   * 요청의 Accept-Language로 언어를 정한다.
   */
  @Bean
  public LocaleResolver localeResolver() {
    final AcceptHeaderLocaleResolver localeResolver = new AcceptHeaderLocaleResolver();
    localeResolver.setSupportedLocales(SUPPORTED_LOCALES);
    localeResolver.setDefaultLocale(Locale.ENGLISH);
    return localeResolver;
  }
}
