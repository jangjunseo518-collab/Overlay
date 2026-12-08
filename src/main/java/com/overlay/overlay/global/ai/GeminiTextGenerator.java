package com.overlay.overlay.global.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

@Slf4j
@RequiredArgsConstructor
public class GeminiTextGenerator implements AiTextGenerator {

  private static final String MODEL = "gemini-3.5-flash-lite";
  private static final String URL_TEMPLATE =
      "https://generativelanguage.googleapis.com/v1beta/models/%s:generateContent";

  private final String apiKey;
  private final ObjectMapper objectMapper = new ObjectMapper();

  private final RestTemplate restTemplate = createRestTemplate();

  private static RestTemplate createRestTemplate() {
    SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
    factory.setConnectTimeout(10_000);
    factory.setReadTimeout(30_000);
    return new RestTemplate(factory);
  }

  @Override
  public String generate(String prompt) {
    try {
      String url = String.format(URL_TEMPLATE, MODEL);

      HttpHeaders headers = new HttpHeaders();
      headers.setContentType(MediaType.APPLICATION_JSON);
      headers.set("x-goog-api-key", apiKey);

      String requestBody = """
                    {
                      "contents": [
                        { "parts": [{ "text": %s }] }
                      ]
                    }
                    """.formatted(objectMapper.writeValueAsString(prompt));

      HttpEntity<String> request = new HttpEntity<>(requestBody, headers);

      String response = restTemplate.postForObject(url, request, String.class);

      log.info("[Gemini] 호출 성공: model={}", MODEL);  // ← 추가

      return extractText(response);
    } catch (Exception e) {
      log.error("Gemini 텍스트 생성 실패: model={}", MODEL, e);  // ← 모델명도 추가
      throw new IllegalStateException("Gemini API 호출 중 오류가 발생했습니다.", e);
    }
  }

  // 응답 JSON에서 본문 텍스트를 뽑는다 (테스트에서 호출할 수 있게 package-private)
  String extractText(String responseJson) throws Exception {
    JsonNode root = objectMapper.readTree(responseJson);

    JsonNode candidate = root.path("candidates").path(0);
    if (candidate.isMissingNode()) {
      // 프롬프트가 차단되었거나 후보가 없는 경우
      throw new IllegalStateException(
          "Gemini 응답에 후보가 없습니다: " + root.path("promptFeedback"));
    }

    String finishReason = candidate.path("finishReason").asText("");
    if (!finishReason.isEmpty() && !"STOP".equals(finishReason)) {
      // 도중에 끊긴 응답은 저장하지 않는다. 원인 파악용으로 사용량 정보도 남긴다
      log.warn("[Gemini] 정상 종료가 아니라 버립니다: finishReason={}, usage={}",
          finishReason, root.path("usageMetadata"));
      throw new IllegalStateException(
          "Gemini 응답이 끝까지 생성되지 않았습니다: finishReason=" + finishReason);
    }

    // 텍스트가 여러 파트로 나뉘어 올 수 있으므로 모두 이어 붙인다
    StringBuilder text = new StringBuilder();
    for (JsonNode part : candidate.path("content").path("parts")) {
      if (part.path("thought").asBoolean(false)) {
        continue;   // 생각 요약 파트는 본문이 아니다
      }
      text.append(part.path("text").asText(""));
    }

    String result = text.toString().strip();
    if (result.isEmpty()) {
      throw new IllegalStateException(
          "Gemini 응답에 텍스트가 없습니다: finishReason=" + finishReason);
    }
    return result;
  }
}