package com.overlay.overlay.avatar.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

@AutoConfigureMockMvc
@Transactional
class BotNoteControllerTest extends IntegrationTestSupport {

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
        .email("bn" + n + "@test.com")
        .password("pw")
        .nickname("bn" + n)
        .build());
  }

  private RequestPostProcessor loginAs(User u) {
    return authentication(new UsernamePasswordAuthenticationToken(u.getId(), null, List.of()));
  }

  private String url() {
    return "/api/avatars/" + mine.getId() + "/bot-notes/" + BOT_ID;
  }

  @Test
  void 로그인_없이_호출하면_401을_돌려준다() throws Exception {
    mockMvc.perform(get(url())).andExpect(status().isUnauthorized());
  }

  @Test
  void 저장하고_다시_읽으면_같은_내용이_나온다() throws Exception {
    mockMvc.perform(put(url())
            .with(loginAs(user))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"note\":\"마법사예요\",\"publicAllowed\":true}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.note").value("마법사예요"))
        .andExpect(jsonPath("$.publicAllowed").value(true));

    mockMvc.perform(get(url()).with(loginAs(user)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.note").value("마법사예요"));
  }

  @Test
  void 빈_소개나_200자를_넘으면_400을_돌려준다() throws Exception {
    mockMvc.perform(put(url())
            .with(loginAs(user))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"note\":\"   \",\"publicAllowed\":false}"))
        .andExpect(status().isBadRequest());

    String tooLong = "가".repeat(201);
    mockMvc.perform(put(url())
            .with(loginAs(user))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"note\":\"" + tooLong + "\",\"publicAllowed\":false}"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void 남의_캐릭터로_호출하면_403을_돌려준다() throws Exception {
    User stranger = saveUser();

    mockMvc.perform(get(url()).with(loginAs(stranger)))
        .andExpect(status().isForbidden());
  }
}