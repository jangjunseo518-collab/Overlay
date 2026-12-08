package com.overlay.overlay.global.ai;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.overlay.overlay.IntegrationTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
@TestPropertySource(properties = "admin.api-key=test-admin-key")
class BotControllerAuthTest extends IntegrationTestSupport {

  @Autowired MockMvc mockMvc;

  @MockitoBean BotLikeService botLikeService;   // 실제 Gemini를 부르지 않게 대체

  @Test
  void 키_없이_호출하면_403이다() throws Exception {
    mockMvc.perform(post("/api/bots/1000/trigger-bot-like"))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("ADMIN_ONLY"));
  }

  @Test
  void 틀린_키로_호출하면_403이다() throws Exception {
    mockMvc.perform(post("/api/bots/1000/trigger-bot-like")
            .header("X-Admin-Key", "wrong-key"))
        .andExpect(status().isForbidden());
  }

  @Test
  void 올바른_키로_호출하면_통과한다() throws Exception {
    mockMvc.perform(post("/api/bots/1000/trigger-bot-like")
            .header("X-Admin-Key", "test-admin-key"))
        .andExpect(status().isOk());
  }
}