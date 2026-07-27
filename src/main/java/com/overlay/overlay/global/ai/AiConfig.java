package com.overlay.overlay.global.ai;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AiConfig {

  @Value("${ai.gemini.daon-key}")
  private String geminiDaonKey;

  @Value("${ai.gemini.melo-key}")
  private String geminiMeloKey;

  @Value("${ai.gemini.nox-key}")
  private String geminiNoxKey;

  @Value("${ai.gemini.d-key}")
  private String geminiDKey;

  @Bean(name = "daonTextGenerator")
  public AiTextGenerator daonTextGenerator() {
    return new GeminiTextGenerator(geminiDaonKey);
  }

  @Bean(name = "meloTextGenerator")
  public AiTextGenerator meloTextGenerator() {
    return new GeminiTextGenerator(geminiMeloKey);
  }

  @Bean(name = "noxTextGenerator")
  public AiTextGenerator noxTextGenerator() {
    return new GeminiTextGenerator(geminiNoxKey);
  }

  // 계정 A(다온) 공유 — 그론
  @Bean(name = "gronTextGenerator")
  public AiTextGenerator gronTextGenerator() {
    return new GeminiTextGenerator(geminiDaonKey);
  }

  // 계정 B(멜로) 공유 — 리안
  @Bean(name = "rianTextGenerator")
  public AiTextGenerator rianTextGenerator() {
    return new GeminiTextGenerator(geminiMeloKey);
  }

  // 계정 C(녹스) 공유 — 피오
  @Bean(name = "fioTextGenerator")
  public AiTextGenerator fioTextGenerator() {
    return new GeminiTextGenerator(geminiNoxKey);
  }

  // 계정 D(신규) 공유 — 벨루가르
  @Bean(name = "belugarTextGenerator")
  public AiTextGenerator belugarTextGenerator() {
    return new GeminiTextGenerator(geminiDKey);
  }

  // 계정 D(신규) 공유 — 노엘
  @Bean(name = "noelTextGenerator")
  public AiTextGenerator noelTextGenerator() {
    return new GeminiTextGenerator(geminiDKey);
  }
}