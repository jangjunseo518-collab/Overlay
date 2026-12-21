package com.overlay.overlay.game.core.weather;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 계절 바꿔 보기 규칙을 DB 한 칸에 담는 문자열로 바꾸고 되돌린다. 예: "WINTER:SUMMER"
 * 여러 개면 쉼표로 잇는다. 비어 있으면 바꿔 보기 없음.
 */
public final class SeasonRemapCodec {

  private SeasonRemapCodec() {
  }

  public static String format(Map<Season, Season> remap) {
    return remap.entrySet().stream()
        .sorted(Map.Entry.comparingByKey(Comparator.naturalOrder()))
        .map(e -> e.getKey() + ":" + e.getValue())
        .collect(Collectors.joining(","));
  }

  public static Map<Season, Season> parse(String text) {
    Map<Season, Season> remap = new EnumMap<>(Season.class);
    if (text == null || text.isBlank()) {
      return remap;
    }
    for (String pair : text.split(",")) {
      String[] parts = pair.split(":");
      if (parts.length != 2) {
        throw new IllegalArgumentException("계절 바꿔 보기 형식이 잘못됨: " + text);
      }
      remap.put(Season.valueOf(parts[0].strip()), Season.valueOf(parts[1].strip()));
    }
    return remap;
  }
}