package com.overlay.overlay.avatar.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.overlay.overlay.IntegrationTestSupport;
import com.overlay.overlay.avatar.entity.Avatar;
import com.overlay.overlay.avatar.repository.AvatarRepository;
import com.overlay.overlay.user.entity.User;
import com.overlay.overlay.user.repository.UserRepository;
import com.overlay.overlay.world.entity.World;
import com.overlay.overlay.world.repository.WorldRepository;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

@AutoConfigureMockMvc
@Transactional
class AffinityControllerTest extends IntegrationTestSupport {

  private static final AtomicInteger COUNTER = new AtomicInteger();
  private static final Long BOT_ID = 1000L;

  @Autowired MockMvc mockMvc;
  @Autowired UserRepository userRepository;
  @Autowired WorldRepository worldRepository;
  @Autowired AvatarRepository avatarRepository;

  User user;
  Avatar mine;

  @BeforeEach
  void setUp() {
    World world = worldRepository.save(World.builder()
        .name("테스트 세계")
        .description("테스트용 세계관입니다.")
        .creator(saveUser())
        .build());
    user = saveUser();
    mine = avatarRepository.save(Avatar.builder()
        .user(user).world(world).name("여행자").bio("소개").build());
  }

  private User saveUser() {
    int n = COUNTER.incrementAndGet();
    return userRepository.save(User.builder()
        .email("af" + n + "@test.com")
        .password("pw")
        .nickname("af" + n)
        .build());
  }

  private RequestPostProcessor loginAs(User u) {
    return authentication(new UsernamePasswordAuthenticationToken(u.getId(), null, List.of()));
  }

  private String url(Long avatarId, Long botId) {
    return "/api/avatars/" + avatarId + "/affinity/" + botId;
  }

  @Test
  void 로그인_없이_호출하면_401을_돌려준다() throws Exception {
    mockMvc.perform(get(url(mine.getId(), BOT_ID))).andExpect(status().isUnauthorized());
  }

  @Test
  void 기록이_없으면_낯선_사이_0을_돌려준다() throws Exception {
    mockMvc.perform(get(url(mine.getId(), BOT_ID)).with(loginAs(user)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.level").value("STRANGER"))
        .andExpect(jsonPath("$.progress").value(0.0));
  }

  @Test
  void 남의_캐릭터로_호출하면_403_봇이_아니면_400을_돌려준다() throws Exception {
    User stranger = saveUser();
    mockMvc.perform(get(url(mine.getId(), BOT_ID)).with(loginAs(stranger)))
        .andExpect(status().isForbidden());

    mockMvc.perform(get(url(mine.getId(), mine.getId())).with(loginAs(user)))
        .andExpect(status().isBadRequest());
  }
}