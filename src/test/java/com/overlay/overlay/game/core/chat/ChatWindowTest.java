package com.overlay.overlay.game.core.chat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class ChatWindowTest {

  @Test
  void 같은_정각_안에서는_같은_구간이다() {
    ChatWindow w = ChatWindow.of(Instant.parse("2027-03-10T09:30:15Z"), 60);

    assertThat(w.start()).isEqualTo(Instant.parse("2027-03-10T09:00:00Z"));
    assertThat(w.end()).isEqualTo(Instant.parse("2027-03-10T10:00:00Z"));
    assertThat(ChatWindow.of(Instant.parse("2027-03-10T09:59:59Z"), 60).index())
        .isEqualTo(w.index());
  }

  @Test
  void 정각이_되면_다음_구간이다() {
    long before = ChatWindow.of(Instant.parse("2027-03-10T09:59:59Z"), 60).index();
    long after = ChatWindow.of(Instant.parse("2027-03-10T10:00:00Z"), 60).index();

    assertThat(after).isEqualTo(before + 1);
  }

  @Test
  void 구간_길이를_바꿀_수_있다() {
    ChatWindow w = ChatWindow.of(Instant.parse("2027-03-10T09:30:15Z"), 30);

    assertThat(w.start()).isEqualTo(Instant.parse("2027-03-10T09:30:00Z"));
    assertThat(w.end()).isEqualTo(Instant.parse("2027-03-10T10:00:00Z"));
  }

  @Test
  void 구간_길이가_1_미만이면_오류() {
    assertThatThrownBy(() -> ChatWindow.of(Instant.now(), 0))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void 정책_값이_잘못되면_오류() {
    assertThatThrownBy(() -> new ChatPolicy(0, 60, 200))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> new ChatPolicy(3, 0, 200))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> new ChatPolicy(3, 60, 0))
        .isInstanceOf(IllegalArgumentException.class);
  }
}