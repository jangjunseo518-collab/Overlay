package com.overlay.overlay.global.ai;

import java.util.Map;
import org.springframework.beans.factory.annotation.Qualifier;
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

  @Bean
  public Map<Long, AiTextGenerator> botGeneratorMap(
      @Qualifier("daonTextGenerator") AiTextGenerator daonTextGenerator,
      @Qualifier("noxTextGenerator") AiTextGenerator noxTextGenerator,
      @Qualifier("meloTextGenerator") AiTextGenerator meloTextGenerator,
      @Qualifier("gronTextGenerator") AiTextGenerator gronTextGenerator,
      @Qualifier("rianTextGenerator") AiTextGenerator rianTextGenerator,
      @Qualifier("fioTextGenerator") AiTextGenerator fioTextGenerator,
      @Qualifier("belugarTextGenerator") AiTextGenerator belugarTextGenerator,
      @Qualifier("noelTextGenerator") AiTextGenerator noelTextGenerator
  ) {
    return Map.ofEntries(
        Map.entry(1000L, daonTextGenerator),
        Map.entry(1001L, noxTextGenerator),
        Map.entry(1002L, meloTextGenerator),
        Map.entry(1003L, gronTextGenerator),
        Map.entry(1004L, rianTextGenerator),
        Map.entry(1005L, fioTextGenerator),
        Map.entry(1006L, belugarTextGenerator),
        Map.entry(1007L, noelTextGenerator)
    );
  }
}