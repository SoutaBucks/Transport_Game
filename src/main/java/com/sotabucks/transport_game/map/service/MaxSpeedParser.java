package com.sotabucks.transport_game.map.service;

import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class MaxSpeedParser {
  /**
   * 숫자 + 선택적 단위 (mph, km/h, kmh, kph). 단위가 없으면 km/h로 본다
   * 단위는 대소문자를 구분하지 않는다
   * none, walk, KR:urban, ";" 목록 등은 맞지 않는다
   * 그룹 2는 mph일 때만 값이 채워지고, km/h 계열 단위는 매칭만 되고 캡쳐하지 않는다.
   */
  private static final Pattern MAX_SPEED_PATTERN = Pattern.compile(
      "(\\d+(?:\\.\\d+)?)\\s*(?:(mph)|km/h|kmh|kph)?", Pattern.CASE_INSENSITIVE);

  /** 1마일 = 1.609 km */
  private static final double KILOMETERS_PER_MILE = 1.609;

  /** 태그 값을 km/h로 바꾼다. 없거나 숫자가 아니면 제한속도 없음 */
  public Optional<Double> parseKmh(String tagValue) {
      return Optional.ofNullable(tagValue)
          .map(String::trim)
          .map(MAX_SPEED_PATTERN::matcher)
          .filter(Matcher::matches)
          .map(this::toKmh);
  }

  /** 이미 matches()가 성공한 Matcher에서 속도 숫자와 mph 여부를 읽어 km/h로 바꾼다 */
  public double toKmh(Matcher matcher) {
    final double speed = Double.parseDouble(matcher.group(1));
    final boolean isMph = matcher.group(2) != null;
    return isMph ? convertMphToKmh(speed) : speed;
  }

  /** mph -> km/h */
  private static double convertMphToKmh(double speed) {
    return speed * KILOMETERS_PER_MILE;
  }
}
