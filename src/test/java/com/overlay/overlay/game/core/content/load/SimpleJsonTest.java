package com.overlay.overlay.game.core.content.load;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SimpleJsonTest {

  @Test
  void 숫자와_문자열과_목록을_JSON으로_만든다() {
    Map<String, Object> m = new LinkedHashMap<>();
    m.put("hp", 12);
    m.put("drops", List.of("A", "B"));
    m.put("note", "따옴표 \" 포함");
    m.put("none", null);
    m.put("flag", true);

    assertThat(SimpleJson.write(m))
        .isEqualTo("{\"hp\":12,\"drops\":[\"A\",\"B\"],\"note\":\"따옴표 \\\" 포함\","
            + "\"none\":null,\"flag\":true}");
  }

  @Test
  void 줄바꿈과_역슬래시는_이스케이프한다() {
    assertThat(SimpleJson.write(Map.of("a", "x\ny\\z"))).isEqualTo("{\"a\":\"x\\ny\\\\z\"}");
  }
}