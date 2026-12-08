package com.overlay.overlay.global.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class GeminiTextGeneratorTest {

  private final GeminiTextGenerator generator = new GeminiTextGenerator("test-key");

  @Test
  void 파트가_하나면_그_텍스트를_돌려준다() throws Exception {
    String json = """
        {"candidates":[{"content":{"parts":[{"text":"안녕하세요"}]},"finishReason":"STOP"}]}
        """;

    assertThat(generator.extractText(json)).isEqualTo("안녕하세요");
  }

  @Test
  void 파트가_여러_개면_모두_이어_붙인다() throws Exception {
    String json = """
        {"candidates":[{"content":{"parts":[{"text":"안녕"},{"text":"하세요"}]},"finishReason":"STOP"}]}
        """;

    assertThat(generator.extractText(json)).isEqualTo("안녕하세요");
  }

  @Test
  void 생각_요약_파트는_본문에서_제외한다() throws Exception {
    String json = """
        {"candidates":[{"content":{"parts":[
          {"text":"이건 생각","thought":true},
          {"text":"이게 본문"}
        ]},"finishReason":"STOP"}]}
        """;

    assertThat(generator.extractText(json)).isEqualTo("이게 본문");
  }

  @Test
  void 후보가_없으면_예외를_던진다() {
    String json = """
        {"promptFeedback":{"blockReason":"SAFETY"}}
        """;

    assertThatThrownBy(() -> generator.extractText(json))
        .isInstanceOf(IllegalStateException.class);
  }

  @Test
  void 텍스트가_비어_있으면_예외를_던진다() {
    String json = """
        {"candidates":[{"content":{"parts":[]},"finishReason":"MAX_TOKENS"}]}
        """;

    assertThatThrownBy(() -> generator.extractText(json))
        .isInstanceOf(IllegalStateException.class);
  }
}