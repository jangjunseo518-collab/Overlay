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

  @Value("${ai.gemini.nox-key}")   // grok-key → gemini nox-key로 변경
  private String geminiNoxKey;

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
    return new GeminiTextGenerator(geminiNoxKey);   // GrokTextGenerator → GeminiTextGenerator로 변경
  }
}