package com.overlay.overlay.global.ai;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

public class BotWorldLoreTest {
  @Test
  void 봇_8마리_모두_DM용_설정이_있다() {
    for (long id = 1000; id <= 1007; id++) {
      assertThat(BotWorldLore.forDm(id)).as("botId=%d", id).isNotBlank();
    }
  }

  @Test
  void 봇이_아니면_설정이_없다() {
    assertThat(BotWorldLore.forDm(5L)).isNull();
    assertThat(BotWorldLore.forDm(null)).isNull();
  }

  @Test
  void 다온은_마을_장소와_주민을_안다() {
    assertThat(BotWorldLore.forDm(1000L)).contains("텃밭", "한스");
  }

  @Test
  void 벨루가르와_노엘은_같은_지역_설정을_쓴다() {
    String belugar = BotWorldLore.forDm(1006L);

    assertThat(belugar).isEqualTo(BotWorldLore.forDm(1007L));
    assertThat(belugar).contains("중앙 대삼림지", "서식 생물");
  }

  @Test
  void 그론의_장소는_중복_없이_나온다() {
    String lore = BotWorldLore.forDm(1003L);

    assertThat(lore.split("길드 홀", -1).length - 1).isEqualTo(1);
  }
}
