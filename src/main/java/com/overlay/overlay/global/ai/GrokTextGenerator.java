package com.overlay.overlay.global.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestTemplate;

@Slf4j
public class GrokTextGenerator implements AiTextGenerator {

  private static final String URL = "https://api.x.ai/v1/chat/completions";
  private static final String MODEL = "grok-4-0709";

  private final String apiKey;
  private final RestTemplate restTemplate = new RestTemplate();
  private final ObjectMapper objectMapper = new ObjectMapper();

  public GrokTextGenerator(String apiKey) {
    this.apiKey = apiKey;
  }

  @Override
  public String generate(String prompt) {
    try {
      HttpHeaders headers = new HttpHeaders();
      headers.setContentType(MediaType.APPLICATION_JSON);
      headers.setBearerAuth(apiKey);

      String requestBody = """
                    {
                      "model": "%s",
                      "messages": [
                        { "role": "user", "content": %s }
                      ]
                    }
                    """.formatted(MODEL, objectMapper.writeValueAsString(prompt));

      HttpEntity<String> request = new HttpEntity<>(requestBody, headers);

      String response = restTemplate.postForObject(URL, request, String.class);

      return extractText(response);
    } catch (Exception e) {
      log.error("Grok 텍스트 생성 실패", e);
      throw new IllegalStateException("Grok API 호출 중 오류가 발생했습니다.", e);
    }
  }

  private String extractText(String responseJson) throws Exception {
    JsonNode root = objectMapper.readTree(responseJson);
    return root
        .path("choices").get(0)
        .path("message")
        .path("content")
        .asText();
  }
}